# Amazon Elastic Compute Cloud

## Wire protocol

- **Protocol:** `ec2Query`
- **SDK id:** `EC2`
- **sigv4 signing name:** `ec2`
- **Endpoint prefix:** `ec2`
- **ARN namespace:** `ec2`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `ec2`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeVpcs`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:ec2" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeVpcs&Version=2016-11-15' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Build a VPC with a subnet and a security group, launch an instance in it, then tear it all down. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateVpc

EC2 answers in XML (the `ec2Query` protocol); the VPC id is used by every later step.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.20.0.0%2F16
&TagSpecification.1.ResourceType=vpc
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 949
date: Thu, 31 Dec 2026 20:14:17 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-0000002cf32cba6a7</associationId>
        <cidrBlock>10.20.0.0/16</cidrBlock>
        <cidrBlockState>
          <state>associated</state>
        </cidrBlockState>
      </item>
    </cidrBlockAssociationSet>
    <isDefault>false</isDefault>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-demo</value>
      </item>
    </tagSet>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <vpcId>vpc-0000002cf32bd8812</vpcId>
    <state>pending</state>
    <cidrBlock>10.20.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>44534308-25a9-410b-8026-d6bf157e12e7</requestId>
</CreateVpcResponse>
```

### 2. CreateSubnet

The subnet's CIDR must sit inside the VPC's.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&AvailabilityZone=us-east-1a
&CidrBlock=10.20.1.0%2F24
&VpcId=vpc-0000002cf32bd8812
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1395
date: Thu, 31 Dec 2026 20:14:17 GMT

<CreateSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subnet xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <availabilityZoneId>use1-az1</availabilityZoneId>
    <mapCustomerOwnedIpOnLaunch>false</mapCustomerOwnedIpOnLaunch>
    <ownerId>000000000000</ownerId>
    <assignIpv6AddressOnCreation>false</assignIpv6AddressOnCreation>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-0000002cf333acb44</subnetArn>
    <enableDns64>false</enableDns64>
    <ipv6Native>false</ipv6Native>
    <privateDnsNameOptionsOnLaunch>
      <hostnameType>ip-name</hostnameType>
      <enableResourceNameDnsARecord>false</enableResourceNameDnsARecord>
      <enableResourceNameDnsAAAARecord>false</enableResourceNameDnsAAAARecord>
    </privateDnsNameOptionsOnLaunch>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <subnetId>subnet-0000002cf333acb44</subnetId>
    <state>available</state>
    <vpcId>vpc-0000002cf32bd8812</vpcId>
    <cidrBlock>10.20.1.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>fde860a5-ff45-4c2a-966a-3338996b6ced</requestId>
</CreateSubnetResponse>
```

### 3. CreateSecurityGroup

A security group belongs to one VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&GroupDescription=web%20traffic
&GroupName=docs-demo-web
&VpcId=vpc-0000002cf32bd8812
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Thu, 31 Dec 2026 20:14:17 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-0000002cf3359403e</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-0000002cf3359403e</securityGroupArn>
  <return>true</return>
  <requestId>52b13ba9-4389-48a7-bb12-635976c406f4</requestId>
</CreateSecurityGroupResponse>
```

### 4. AuthorizeSecurityGroupIngress

Each rule comes back with its own `securityGroupRuleId`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 262
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-0000002cf3359403e
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=443
&IpPermissions.1.ToPort=443
&IpPermissions.1.IpRanges.1.Description=https
&IpPermissions.1.IpRanges.1.CidrIp=0.0.0.0%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 755
date: Thu, 31 Dec 2026 20:14:17 GMT

<AuthorizeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-0000002cf337f339d</securityGroupRuleId>
      <groupId>sg-0000002cf3359403e</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>443</fromPort>
      <toPort>443</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
      <description>https</description>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-0000002cf337f339d</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>ec5cf8ac-e55e-4da1-89be-44e391c19810</requestId>
</AuthorizeSecurityGroupIngressResponse>
```

### 5. RunInstances

The instance starts in `pending` with a private IP from the subnet.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 234
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
&MaxCount=1
&MinCount=1
&SecurityGroupId.1=sg-0000002cf3359403e
&SubnetId=subnet-0000002cf333acb44
&ClientToken=bc482057-70e6-46d5-a32e-381f6a0cbca3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4290
date: Thu, 31 Dec 2026 20:14:17 GMT

<RunInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationId>r-0000009c41b9965f4</reservationId>
  <ownerId>000000000000</ownerId>
  <groupSet></groupSet>
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <architecture>x86_64</architecture>
      <blockDeviceMapping></blockDeviceMapping>
      <clientToken>bc482057-70e6-46d5-a32e-381f6a0cbca3</clientToken>
      <ebsOptimized>false</ebsOptimized>
      <enaSupport>true</enaSupport>
      <hypervisor>xen</hypervisor>
      <networkInterfaceSet>
        <item>
          <attachment>
            <attachTime>2026-12-31T20:14:17.233Z</attachTime>
            <attachmentId>eni-attach-0000002cf339ea880</attachmentId>
            <deleteOnTermination>true</deleteOnTermination>
            <deviceIndex>0</deviceIndex>
            <status>attaching</status>
            <networkCardIndex>0</networkCardIndex>
          </attachment>
          <description></description>
          <groupSet>
            <item>
              <groupId>sg-0000002cf3359403e</groupId>
              <groupName>docs-demo-web</groupName>
            </item>
          </groupSet>
          <ipv6AddressesSet></ipv6AddressesSet>
          <macAddress>02:00:00:00:01:93</macAddress>
          <networkInterfaceId>eni-0000002cf33a9f620</networkInterfaceId>
          <ownerId>000000000000</ownerId>
          <privateIpAddress>10.20.1.4</privateIpAddress>
          <privateIpAddressesSet>
            <item>
              <primary>true</primary>
              <privateIpAddress>10.20.1.4</privateIpAddress>
            </item>
          </privateIpAddressesSet>
          <sourceDestCheck>true</sourceDestCheck>
          <status>in-use</status>
          <subnetId>subnet-0000002cf333acb44</subnetId>
          <vpcId>vpc-0000002cf32bd8812</vpcId>
          <interfaceType>interface</interfaceType>
          <ipv4PrefixSet></ipv4PrefixSet>
          <ipv6PrefixSet></ipv6PrefixSet>
          <operator>
            <managed>false</managed>
            <hiddenByDefault>false</hiddenByDefault>
          </operator>
        </item>
      </networkInterfaceSet>
      <rootDeviceName>/dev/xvda</rootDeviceName>
      <rootDeviceType>ebs</rootDeviceType>
      <groupSet>
        <item>
          <groupId>sg-0000002cf3359403e</groupId>
          <groupName>docs-demo-web</groupName>
        </item>
… (80 more lines)
```

### 6. DescribeInstances

Poll until the instance reports `running`.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-01ee635d372a1250d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4346
date: Thu, 31 Dec 2026 20:14:17 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-0000009c41b9965f4</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping></blockDeviceMapping>
          <clientToken>bc482057-70e6-46d5-a32e-381f6a0cbca3</clientToken>
          <ebsOptimized>false</ebsOptimized>
          <enaSupport>true</enaSupport>
          <hypervisor>xen</hypervisor>
          <networkInterfaceSet>
            <item>
              <attachment>
                <attachTime>2026-12-31T20:14:17.233Z</attachTime>
                <attachmentId>eni-attach-0000002cf339ea880</attachmentId>
                <deleteOnTermination>true</deleteOnTermination>
                <deviceIndex>0</deviceIndex>
                <status>attaching</status>
                <networkCardIndex>0</networkCardIndex>
              </attachment>
              <description></description>
              <groupSet>
                <item>
                  <groupId>sg-0000002cf3359403e</groupId>
                  <groupName>docs-demo-web</groupName>
                </item>
              </groupSet>
              <ipv6AddressesSet></ipv6AddressesSet>
              <macAddress>02:00:00:00:01:93</macAddress>
              <networkInterfaceId>eni-0000002cf33a9f620</networkInterfaceId>
              <ownerId>000000000000</ownerId>
              <privateIpAddress>10.20.1.4</privateIpAddress>
              <privateIpAddressesSet>
                <item>
                  <primary>true</primary>
                  <privateIpAddress>10.20.1.4</privateIpAddress>
                </item>
              </privateIpAddressesSet>
              <sourceDestCheck>true</sourceDestCheck>
              <status>in-use</status>
              <subnetId>subnet-0000002cf333acb44</subnetId>
              <vpcId>vpc-0000002cf32bd8812</vpcId>
              <interfaceType>interface</interfaceType>
              <ipv4PrefixSet></ipv4PrefixSet>
              <ipv6PrefixSet></ipv6PrefixSet>
              <operator>
                <managed>false</managed>
                <hiddenByDefault>false</hiddenByDefault>
              </operator>
            </item>
          </networkInterfaceSet>
          <rootDeviceName>/dev/xvda</rootDeviceName>
          <rootDeviceType>ebs</rootDeviceType>
          <groupSet>
            <item>
              <groupId>sg-0000002cf3359403e</groupId>
… (84 more lines)
```

### 7. TerminateInstances

Termination reports the state change from `running` to `shutting-down`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstances
&Version=2016-11-15
&InstanceId.1=i-01ee635d372a1250d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 433
date: Thu, 31 Dec 2026 20:14:17 GMT

<TerminateInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-01ee635d372a1250d</instanceId>
      <currentState>
        <code>32</code>
        <name>shutting-down</name>
      </currentState>
      <previousState>
        <code>0</code>
        <name>pending</name>
      </previousState>
    </item>
  </instancesSet>
  <requestId>dced27e9-e864-4f98-a758-e498e9876950</requestId>
</TerminateInstancesResponse>
```

### 8. DescribeInstances

Poll until the instance is `terminated`, which frees the subnet.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-01ee635d372a1250d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4858
date: Thu, 31 Dec 2026 20:14:17 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-0000009c41b9965f4</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping>
            <item>
              <deviceName>/dev/xvda</deviceName>
              <ebs>
                <attachTime>2026-12-31T20:14:17.233Z</attachTime>
                <deleteOnTermination>true</deleteOnTermination>
                <status>attached</status>
                <volumeId>vol-0000002cf338d97d9</volumeId>
                <operator>
                  <managed>false</managed>
                  <hiddenByDefault>false</hiddenByDefault>
                </operator>
                <ebsCardIndex>0</ebsCardIndex>
                <trimState>disabled</trimState>
              </ebs>
            </item>
          </blockDeviceMapping>
          <clientToken>bc482057-70e6-46d5-a32e-381f6a0cbca3</clientToken>
          <ebsOptimized>false</ebsOptimized>
          <enaSupport>true</enaSupport>
          <hypervisor>xen</hypervisor>
          <networkInterfaceSet>
            <item>
              <attachment>
                <attachTime>2026-12-31T20:14:17.233Z</attachTime>
                <attachmentId>eni-attach-0000002cf339ea880</attachmentId>
                <deleteOnTermination>true</deleteOnTermination>
                <deviceIndex>0</deviceIndex>
                <status>attaching</status>
                <networkCardIndex>0</networkCardIndex>
              </attachment>
              <description></description>
              <groupSet>
                <item>
                  <groupId>sg-0000002cf3359403e</groupId>
                  <groupName>docs-demo-web</groupName>
                </item>
              </groupSet>
              <ipv6AddressesSet></ipv6AddressesSet>
              <macAddress>02:00:00:00:01:93</macAddress>
              <networkInterfaceId>eni-0000002cf33a9f620</networkInterfaceId>
              <ownerId>000000000000</ownerId>
              <privateIpAddress>10.20.1.4</privateIpAddress>
              <privateIpAddressesSet>
                <item>
                  <primary>true</primary>
                  <privateIpAddress>10.20.1.4</privateIpAddress>
                </item>
              </privateIpAddressesSet>
              <sourceDestCheck>true</sourceDestCheck>
              <status>in-use</status>
… (101 more lines)
```

### 9. DeleteSubnet

With the instance gone the subnet can be removed.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-0000002cf333acb44
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Thu, 31 Dec 2026 20:14:17 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>1ab0e3b4-cf5c-4fea-9220-d804c4fff309</requestId>
</DeleteSubnetResponse>
```

### 10. DeleteVpc

Deleting a VPC that still holds a security group other than the default fails with `DependencyViolation`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-0000002cf32bd8812
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>The vpc &apos;vpc-0000002cf32bd8812&apos; has dependencies and cannot be deleted.</Message>
    </Error>
  </Errors>
  <RequestID>8b84f425-a62f-4502-9c9a-6ade4b674826</RequestID>
</Response>
```

### 11. DeleteSecurityGroup

Remove the group ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-0000002cf3359403e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 226
date: Thu, 31 Dec 2026 20:14:17 GMT

<DeleteSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <groupId>sg-0000002cf3359403e</groupId>
  <requestId>23e142f8-a912-4728-83aa-3f7172dd9e81</requestId>
</DeleteSecurityGroupResponse>
```

### 12. DeleteVpc

... and the VPC deletes cleanly.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-0000002cf32bd8812
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Thu, 31 Dec 2026 20:14:17 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e42e567b-15cd-455c-9478-045df5084cb8</requestId>
</DeleteVpcResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 807 operations, 216 accepted the placeholder call, 47 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1528* answered `501` in 1.0.1285. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031. Operations marked *Implemented as of emulator 1.0.1031* answered `501` in 1.0.629. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AcceptAddressTransfer

Accepts an Elastic IP address transfer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptAddressTransfer
&Version=2016-11-15
&Address=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for address. It must be an IPv4 address</Message>
    </Error>
  </Errors>
  <RequestID>e60b4ce1-92de-4d8f-bf07-199c45e98c19</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AcceptCapacityReservationBillingOwnership

Accepts a request to assign billing of the available capacity of a shared Capacity Reservation to your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptCapacityReservationBillingOwnership
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6e9a2663-a215-46e1-ba35-eb3108c94589</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### AcceptReservedInstancesExchangeQuote

Accepts the Convertible Reserved Instance exchange quote described in the GetReservedInstancesExchangeQuote call.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptReservedInstancesExchangeQuote
&Version=2016-11-15
&ReservedInstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidReservedInstancesID.NotFound</Code>
      <Message>The reserved-instances ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>24a3f0a0-dff4-45c7-97cf-066cc14331d1</RequestID>
</Response>
```

`400` `InvalidReservedInstancesID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AcceptTransitGatewayClientVpnAttachment

Accepts a Transit Gateway attachment request for a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptTransitGatewayClientVpnAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>54e439af-a9ae-4f5b-bab8-20c4920b0ec3</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### AcceptTransitGatewayMulticastDomainAssociations

Accepts a request to associate subnets with a transit gateway multicast domain.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptTransitGatewayMulticastDomainAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter TransitGatewayMulticastDomainId</Message>
    </Error>
  </Errors>
  <RequestID>39aedc15-8f44-4532-b314-75676a0eee82</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AcceptTransitGatewayPeeringAttachment

Accepts a transit gateway peering attachment request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptTransitGatewayPeeringAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>27fa5702-a300-4268-b95e-024e70e8a760</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### AcceptTransitGatewayVpcAttachment

Accepts a request to attach a VPC to a transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>afee4d31-7c90-4f75-b6d2-f63270fd2a0f</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### AcceptVpcEndpointConnections

Accepts connection requests to your VPC endpoint service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptVpcEndpointConnections
&Version=2016-11-15
&ServiceId=example
&VpcEndpointId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 371
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid Id: &apos;example&apos; (expecting &apos;vpce-svc-...; the Id may only contain lowercase alphanumeric characters and two dashes&apos;)</Message>
    </Error>
  </Errors>
  <RequestID>7d1c15a7-b13b-4aa2-9213-cd50aa250808</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### AcceptVpcPeeringConnection

Accept a VPC peering connection request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptVpcPeeringConnection
&Version=2016-11-15
&VpcPeeringConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcPeeringConnectionID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>01040c18-bbe7-4c82-8151-9663c3604d93</RequestID>
</Response>
```

`400` `InvalidVpcPeeringConnectionID.Malformed`: the placeholder values failed the operation's input validation.

### AdvertiseByoipCidr

Advertises an IPv4 or IPv6 address range that is provisioned for use with your Amazon Web Services resources through bring your own IP addresses (BYOIP).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AdvertiseByoipCidr
&Version=2016-11-15
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The CIDR (example) is not valid.</Message>
    </Error>
  </Errors>
  <RequestID>36d8d8ee-b58b-41bd-b490-756a16b5e6a4</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AllocateAddress

Allocates an Elastic IP address to your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AllocateAddress
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 350
date: Thu, 31 Dec 2026 20:14:17 GMT

<AllocateAddressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <allocationId>eipalloc-0000002cf33ba84f9</allocationId>
  <publicIpv4Pool>amazon</publicIpv4Pool>
  <networkBorderGroup>us-east-1</networkBorderGroup>
  <domain>vpc</domain>
  <publicIp>3.0.0.3</publicIp>
  <requestId>bc35b46a-5177-49f8-af15-84760fb93ea2</requestId>
</AllocateAddressResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### AllocateHosts

Allocates a Dedicated Host to your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AllocateHosts
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either availabilityZone or availabilityZoneId must be specified</Message>
    </Error>
  </Errors>
  <RequestID>2ad0e2a1-56ba-4ac9-869d-95f1883c9a4e</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AllocateIpamPoolCidr

Allocate a CIDR from an IPAM pool.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AllocateIpamPoolCidr
&Version=2016-11-15
&IpamPoolId=example
&ClientToken=e0676ac4-9dbe-4fe3-aefe-ecb2041868ff
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9f30ae6d-f6a3-4f90-941a-91b5ae8910fd</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### ApplySecurityGroupsToClientVpnTargetNetwork

Applies a security group to the association between the target network and the Client VPN endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplySecurityGroupsToClientVpnTargetNetwork
&Version=2016-11-15
&ClientVpnEndpointId=example
&VpcId=example
&SecurityGroupId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>1efa7830-fe9d-4d67-aa19-93e842dad4b1</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssignIpv6Addresses

Assigns the specified IPv6 addresses to the specified network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssignIpv6Addresses
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>d898b307-5ffa-4197-84e6-56e84833016f</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### AssignPrivateIpAddresses

Assigns the specified secondary private IP addresses to the specified network interface.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssignPrivateIpAddresses
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>4fa5a22a-d467-44c8-a8a6-caf108b647ae</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### AssignPrivateNatGatewayAddress

Assigns private IPv4 addresses to a private NAT gateway.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssignPrivateNatGatewayAddress
&Version=2016-11-15
&NatGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either &apos;privateIpAddress&apos; or &apos;privateIpAddressCount&apos; must be specified</Message>
    </Error>
  </Errors>
  <RequestID>e848344e-a201-44ba-9ab6-86a288808dd1</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateAddress

Associates an Elastic IP address, or carrier IP address (for instances that are in subnets in Wavelength Zones) with an instance or a network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateAddress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter allocationId</Message>
    </Error>
  </Errors>
  <RequestID>3a132ab8-ca01-4ef2-b2f0-4d00d65fe6e2</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateApplicationStatusCheck

Associates an application status check with instances or tags .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateApplicationStatusCheck
&Version=2016-11-15
&ApplicationStatusCheckId=example
&ClientToken=8f988866-383c-46c1-b945-ff99f7cb8e08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidApplicationStatusCheckId.Malformed</Code>
      <Message>The application-status-check ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>24ae0707-4aff-44c6-87dd-b8167bf8b129</RequestID>
</Response>
```

`400` `InvalidApplicationStatusCheckId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateCapacityReservationBillingOwner

Initiates a request to assign billing of the unused capacity of a shared Capacity Reservation to a consumer account that is consolidated under the same Amazon Web Services organizations payer account.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateCapacityReservationBillingOwner
&Version=2016-11-15
&CapacityReservationId=example
&UnusedReservationBillingOwnerId=100000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>27f1265e-df7d-4e3a-a74e-843e5cb5af02</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateClientVpnTargetNetwork

Associates a target network with a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateClientVpnTargetNetwork
&Version=2016-11-15
&ClientVpnEndpointId=example
&ClientToken=c4c13635-0ded-4fea-b8bc-adbcdfa56ee3
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>ec9d0124-9809-4174-9783-19ae96641e7c</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateDhcpOptions

Associates a set of DHCP options (that you've previously created) with the specified VPC, or associates no DHCP options with the VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidDhcpOptionsId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>54b85ecb-1efb-4454-9226-8e5a41df46fb</RequestID>
</Response>
```

`400` `InvalidDhcpOptionsId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateEnclaveCertificateIamRole

Associates an Identity and Access Management (IAM) role with an Certificate Manager (ACM) certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateEnclaveCertificateIamRole
&Version=2016-11-15
&CertificateArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RoleArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCertificateArn.Malformed</Code>
      <Message>The request must contain a valid certificate arn</Message>
    </Error>
  </Errors>
  <RequestID>78d96b11-c0bc-4d51-804e-bd8487ab8d9f</RequestID>
</Response>
```

`400` `InvalidCertificateArn.Malformed`: the placeholder values failed the operation's input validation.

### AssociateIamInstanceProfile

Associates an IAM instance profile with a running or stopped instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateIamInstanceProfile
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:17 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the IamInstanceProfile parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>cc5eff95-0a86-466f-bc28-b498a6a1f0fb</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateInstanceEventWindow

Associates one or more targets with an event window.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateInstanceEventWindow
&Version=2016-11-15
&InstanceEventWindowId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:17 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the AssociationTarget parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>5424afb6-91a5-4ca7-8905-c56b7a261d97</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateIpamByoasn

Associates your Autonomous System Number (ASN) with a BYOIP CIDR that you own in the same Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateIpamByoasn
&Version=2016-11-15
&Asn=example
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 296
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for Asn. It must be a public 2-byte or 4-byte ASN</Message>
    </Error>
  </Errors>
  <RequestID>ab7b2d37-3297-40f6-b894-376731d0f560</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AssociateIpamResourceDiscovery

Associates an IPAM resource discovery with an Amazon VPC IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateIpamResourceDiscovery
&Version=2016-11-15
&IpamId=example
&IpamResourceDiscoveryId=example
&ClientToken=42ba3ecf-f37c-477b-b809-1577ebbee828
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>49d20a3f-bd83-4b2d-856f-89cb37f75a1d</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateNatGatewayAddress

Associates Elastic IP addresses (EIPs) and private IPv4 addresses with a public NAT gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateNatGatewayAddress
&Version=2016-11-15
&NatGatewayId=example
&AllocationId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 242
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NatGatewayMalformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b4a064cf-310e-47ac-84e0-b1464802cf4a</RequestID>
</Response>
```

`400` `NatGatewayMalformed`: the placeholder values failed the operation's input validation.

### AssociateRouteServer

Associates a route server with a VPC to enable dynamic route updates.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteServer
&Version=2016-11-15
&RouteServerId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>38eb0f7a-fcf0-42cf-a5ed-adcc37cfb296</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateRouteTable

Associates a subnet in your VPC or an internet gateway or virtual private gateway attached to your VPC with a route table in your VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteTable
&Version=2016-11-15
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 275
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter subnetId or gatewayId</Message>
    </Error>
  </Errors>
  <RequestID>c6179d16-a457-4116-87a8-5c08aae6b70a</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateSecurityGroupVpc

Associates a security group with another VPC in the same Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateSecurityGroupVpc
&Version=2016-11-15
&GroupId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidGroupId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>80f7d50d-6206-45ea-b989-c84502b1da34</RequestID>
</Response>
```

`400` `InvalidGroupId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateSubnetCidrBlock

Associates a CIDR block with your subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateSubnetCidrBlock
&Version=2016-11-15
&SubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.NotFound</Code>
      <Message>The subnet ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>24a74624-d47b-4e87-8b5a-d848231ba914</RequestID>
</Response>
```

`400` `InvalidSubnetID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateTransitGatewayMulticastDomain

Associates the specified subnets and transit gateway attachments with the specified transit gateway multicast domain.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTransitGatewayMulticastDomain
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
&TransitGatewayAttachmentId=example
&SubnetIds.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>09db7c7e-b364-4c67-b780-2db437445b88</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateTransitGatewayPolicyTable

Associates the specified transit gateway attachment with a transit gateway policy table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTransitGatewayPolicyTable
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>696c9fd2-ee87-404f-acb7-af82565887af</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateTransitGatewayRouteTable

Associates the specified attachment with the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>fa325ff7-0bb0-4a80-84a2-43d3810b4a68</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### AssociateTrunkInterface

Associates a branch network interface with a trunk network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTrunkInterface
&Version=2016-11-15
&BranchInterfaceId=example
&TrunkInterfaceId=example
&ClientToken=d18c0a3a-109f-4b63-9983-b20fa1b26b3a
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>OperationNotPermitted</Code>
      <Message>User 000000000000 is not permitted to perform this operation</Message>
    </Error>
  </Errors>
  <RequestID>c1f5a75c-6ef4-4fe6-b58a-b83679753887</RequestID>
</Response>
```

`400` `OperationNotPermitted`.

### AssociateVpcCidrBlock

Associates a CIDR block with your VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateVpcCidrBlock
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 334
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter cidrBlock, ipv6CidrBlock, amazonProvidedIpv6CidrBlock, ipv4IpamPoolId or ipv6IpamPoolId</Message>
    </Error>
  </Errors>
  <RequestID>a6f80450-40c0-4dd8-8243-b2dd8ff74415</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AttachClassicLinkVpc

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachClassicLinkVpc
&Version=2016-11-15
&InstanceId=example
&VpcId=example
&SecurityGroupId.1=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 287
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation AttachClassicLinkVpc is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>c0053b08-36fa-4d1a-98b8-66d692b4043b</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### AttachImageWatermark

Attaches a watermark to a non-public AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachImageWatermark
&Version=2016-11-15
&ImageId=example
&WatermarkName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6e1304ae-0836-418c-aec8-d44ed538f93c</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### AttachInternetGateway

Attaches an internet gateway or a virtual private gateway to a VPC, enabling connectivity between the internet and the VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInternetGateway
&Version=2016-11-15
&InternetGatewayId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 282
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInternetGatewayID.NotFound</Code>
      <Message>The internetGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>190174e8-6a58-4089-a8a3-921db7837c93</RequestID>
</Response>
```

`400` `InvalidInternetGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachNetworkInterface

Attaches a network interface to an instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachNetworkInterface
&Version=2016-11-15
&NetworkInterfaceId=example
&InstanceId=example
&DeviceIndex=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>d0d34743-7eb6-4306-9128-f5ab0e6e1d30</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### AttachVerifiedAccessTrustProvider

Attaches the specified Amazon Web Services Verified Access trust provider to the specified Amazon Web Services Verified Access instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachVerifiedAccessTrustProvider
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&VerifiedAccessTrustProviderId=example
&ClientToken=0e0a68b7-23ac-48fe-bd08-24a27b456809
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>c52e72c2-70a2-48f6-a97e-5a7a2df11dbf</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachVolume

Attaches an Amazon EBS volume to a running or stopped instance, and exposes it to the instance with the specified device name.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachVolume
&Version=2016-11-15
&Device=example
&InstanceId=example
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>The volume ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>7e155b6b-7350-4d9b-a54c-3b4b5ec1ae92</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### AttachVpnGateway

Attaches an available virtual private gateway to a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachVpnGateway
&Version=2016-11-15
&VpcId=example
&VpnGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnGatewayID.NotFound</Code>
      <Message>The vpnGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e33a7bb3-0de8-4cb2-bb8a-6753e69ad82a</RequestID>
</Response>
```

`400` `InvalidVpnGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AuthorizeClientVpnIngress

Adds an ingress authorization rule to a Client VPN endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeClientVpnIngress
&Version=2016-11-15
&ClientVpnEndpointId=example
&TargetNetworkCidr=example
&ClientToken=95ab9094-eedd-48ad-80ce-9314a7a61c3a
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter accessGroupId</Message>
    </Error>
  </Errors>
  <RequestID>5226d412-ce8a-4312-b9a0-fe1638b11a83</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AuthorizeSecurityGroupEgress

Adds the specified outbound (egress) rules to a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupEgress
&Version=2016-11-15
&GroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter ipPermissions</Message>
    </Error>
  </Errors>
  <RequestID>707cce0b-d975-4077-905a-03789d7961c7</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AuthorizeSecurityGroupIngress

Adds the specified inbound (ingress) rules to a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter ipPermissions</Message>
    </Error>
  </Errors>
  <RequestID>07c9dbdb-b6ee-4573-bb35-3a7eaa9274c9</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-authorizesecuritygroupingress) for a successful call.

### BatchModifyIpamRoutingPolicyRegistrations

Modifies multiple routing policy registrations in a single operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 176
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchModifyIpamRoutingPolicyRegistrations
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
&DeltaJson=example
&ClientToken=a2ebe748-ccb8-4c63-b723-c6888e5455b8
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 308
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation BatchModifyIpamRoutingPolicyRegistrations is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>6b8a6332-b94c-4235-a938-51b660f35e4a</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### BundleInstance

Bundles an Amazon instance store-backed Windows instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BundleInstance
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:17 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the Storage parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>86896f69-d4ec-4e03-872f-8f072cb6cded</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CancelBundleTask

Cancels a bundling operation for an instance store-backed Windows instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelBundleTask
&Version=2016-11-15
&BundleId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>UnsupportedOperation</Code>
      <Message>CancelBundleTask API is not supported.</Message>
    </Error>
  </Errors>
  <RequestID>4b2cf9d4-5926-4283-96c0-23f57affd626</RequestID>
</Response>
```

`400` `UnsupportedOperation`.

### CancelCapacityReservation

Cancels the specified Capacity Reservation, releases the reserved capacity, and changes the Capacity Reservation's state to cancelled .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelCapacityReservation
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>eae3dfc4-44eb-43a3-9793-50229d175be6</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### CancelCapacityReservationFleets

Cancels one or more Capacity Reservation Fleets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelCapacityReservationFleets
&Version=2016-11-15
&CapacityReservationFleetId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationFleetId.Malformed</Code>
      <Message>Capacity Reservation Fleet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5bc05afc-bd6f-4c65-b2ef-568c95570269</RequestID>
</Response>
```

`400` `InvalidCapacityReservationFleetId.Malformed`: the placeholder values failed the operation's input validation.

### CancelConversionTask

Cancels an active conversion task.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelConversionTask
&Version=2016-11-15
&ConversionTaskId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidConversionTaskId</Code>
      <Message>Parameter conversion-task-id (example) has an invalid format.</Message>
    </Error>
  </Errors>
  <RequestID>c81acae8-1557-420f-b5c6-d8affb6b64b5</RequestID>
</Response>
```

`400` `InvalidConversionTaskId`.

### CancelDeclarativePoliciesReport

Cancels the generation of an account status report.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelDeclarativePoliciesReport
&Version=2016-11-15
&ReportId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 303
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidDeclarativePoliciesReportId.Malformed</Code>
      <Message>The declarative-policies-report ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a7d56348-4879-4178-9720-4cfdc13383d0</RequestID>
</Response>
```

`400` `InvalidDeclarativePoliciesReportId.Malformed`: the placeholder values failed the operation's input validation.

### CancelExportTask

Cancels an active export task.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelExportTask
&Version=2016-11-15
&ExportTaskId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 240
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidID</Code>
      <Message>The ID &apos;example&apos; is not valid</Message>
    </Error>
  </Errors>
  <RequestID>d727ecb6-0c2e-4f07-8efc-f4fdeda2e8fd</RequestID>
</Response>
```

`400` `InvalidID`.

### CancelImageLaunchPermission

Removes your Amazon Web Services account from the launch permissions for the specified AMI.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelImageLaunchPermission
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f7e0dcea-e5e2-4222-bb0e-b416dfef28bc</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### CancelImportTask

Cancels an in-process import virtual machine or import snapshot task.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelImportTask
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter importTaskId</Message>
    </Error>
  </Errors>
  <RequestID>891699cf-03e2-4720-896e-3bdd1d8ab21b</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CancelReservedInstancesListing

Cancels the specified Reserved Instance listing in the Reserved Instance Marketplace.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelReservedInstancesListing
&Version=2016-11-15
&ReservedInstancesListingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 401
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInput</Code>
      <Message>1 validation error detected: Value &apos;example&apos; at &apos;reservedInstanceListingId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: \w{8}(-\w{4}){3}-\w{12}</Message>
    </Error>
  </Errors>
  <RequestID>011aba45-9b49-4a10-9fb3-3df0d957a9b4</RequestID>
</Response>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CancelSpotFleetRequests

Cancels the specified Spot Fleet requests.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelSpotFleetRequests
&Version=2016-11-15
&SpotFleetRequestId.1=example
&TerminateInstances=false
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 498
date: Thu, 31 Dec 2026 20:14:17 GMT

<CancelSpotFleetRequestsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <successfulFleetRequestSet></successfulFleetRequestSet>
  <unsuccessfulFleetRequestSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <error>
        <code>fleetRequestIdMalformed</code>
        <message>Invalid id: &quot;example&quot;</message>
      </error>
      <spotFleetRequestId>example</spotFleetRequestId>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CancelSpotInstanceRequests

Cancels one or more Spot Instance requests.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelSpotInstanceRequests
&Version=2016-11-15
&SpotInstanceRequestId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotInstanceRequestID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>97c9ab28-cb1d-49a2-bbb8-208e645bac6c</RequestID>
</Response>
```

`400` `InvalidSpotInstanceRequestID.Malformed`: the placeholder values failed the operation's input validation.

### ConfirmProductInstance

Determines whether a product code is associated with an instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfirmProductInstance
&Version=2016-11-15
&InstanceId=example
&ProductCode=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 242
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>AuthFailure</Code>
      <Message>Not authorised for product code example</Message>
    </Error>
  </Errors>
  <RequestID>20a91806-4e0d-478f-b6c8-5feb82161750</RequestID>
</Response>
```

`400` `AuthFailure`.

### CopyFpgaImage

Copies the specified Amazon FPGA Image (AFI) to the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyFpgaImage
&Version=2016-11-15
&SourceFpgaImageId=example
&SourceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Region name &apos;example&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>66f84d02-c41a-46ac-8b42-d938f0c83e9b</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CopyImage

Initiates an AMI copy operation.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyImage
&Version=2016-11-15
&ClientToken=87a35e7f-78b4-4b8f-883e-d59b64172717
&Name=example
&SourceImageId=example
&SourceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Region name &apos;example&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>893c60c4-3231-4e18-9659-c4c7be30ed8e</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CopySnapshot

Creates an exact copy of an Amazon EBS snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopySnapshot
&Version=2016-11-15
&SourceRegion=example
&SourceSnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 248
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The specified snapshotId is invalid</Message>
    </Error>
  </Errors>
  <RequestID>3f5f8fcc-7f46-49e1-9bf4-e501a5934c1c</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CopyVolumes

Creates a crash-consistent, point-in-time copy of an existing Amazon EBS volume within the same Availability Zone.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyVolumes
&Version=2016-11-15
&SourceVolumeId=example
&ClientToken=e3025b6f-e027-46b6-91c4-2607d6ad2c89
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>The volume ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>9ff2cc2f-b03b-42d4-a0ed-cab843b9c4ac</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### CreateApplicationStatusCheck

Creates an application status check for monitoring the health of applications running on your instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplicationStatusCheck
&Version=2016-11-15
&Protocol=http
&Port=1
&ClientToken=8fdeeff3-edd4-470e-bb4d-e1be849aba3c
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 919
date: Thu, 31 Dec 2026 20:14:17 GMT

<CreateApplicationStatusCheckResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <applicationStatusCheck xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <applicationStatusCheckId>asc-01a09d51c78a48b72</applicationStatusCheckId>
    <aggregation>included</aggregation>
    <healthCheckPathSet></healthCheckPathSet>
    <protocol>http</protocol>
    <port>1</port>
    <path>/</path>
    <deviceIndex>0</deviceIndex>
    <ipVersion>ipv4</ipVersion>
… (13 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateCapacityManagerDataExport

Creates a new data export configuration for EC2 Capacity Manager.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201417Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityManagerDataExport
&Version=2016-11-15
&S3BucketName=example
&Schedule=hourly
&OutputFormat=csv
&ClientToken=4be9604b-8e20-4fbf-9cef-72da29f1b172
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:17 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The S3 Bucket Name isn&apos;t valid.</Message>
    </Error>
  </Errors>
  <RequestID>c38ca643-5450-4340-9cb1-788cf21f01d8</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCapacityReservation

Creates a new Capacity Reservation with the specified attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityReservation
&Version=2016-11-15
&InstanceType=example
&InstancePlatform=Linux%2FUNIX
&InstanceCount=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either availabilityZone or availabilityZoneId must be specified</Message>
    </Error>
  </Errors>
  <RequestID>5d7f173d-a830-4f18-a89b-e0f962743e0b</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateCapacityReservationBySplitting

Create a new Capacity Reservation by splitting the capacity of the source Capacity Reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityReservationBySplitting
&Version=2016-11-15
&ClientToken=7fdf9613-af51-4379-807a-8763f4dd2f65
&SourceCapacityReservationId=example
&InstanceCount=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a52710dc-4651-4124-abe2-e2b8bc246d63</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### CreateCapacityReservationCancellationQuote

Generates a cancellation quote for a future-dated Capacity Reservation that is within its commitment duration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityReservationCancellationQuote
&Version=2016-11-15
&CapacityReservationId=example
&ClientToken=d72db02b-252a-4482-a4cd-ab0bf99fca7f
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>e64dcf02-e8f8-47dc-96ab-0f7a28874872</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### CreateCapacityReservationDateChangeQuote

Generates a quote for changing the start date of a future-dated Capacity Reservation that has not yet been delivered.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityReservationDateChangeQuote
&Version=2016-11-15
&CapacityReservationId=example
&NewStartDate=2026-11-16T12%3A11%3A31Z
&ClientToken=9bd5c620-7699-411e-8f19-ee32a5ee69b4
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation CreateCapacityReservationDateChangeQuote is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>c656ef35-355c-4add-8239-ea7c922bbcfb</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateCapacityReservationFleet

Creates a Capacity Reservation Fleet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCapacityReservationFleet
&Version=2016-11-15
&ClientToken=450fe4f0-789f-4b43-8d8b-b34863c96f2c
&TotalTargetCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The following parameter is missing: instanceMatchCriteria</Message>
    </Error>
  </Errors>
  <RequestID>077c8c1b-4afd-43d7-be2b-4f86aeed13cd</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateCarrierGateway

Creates a carrier gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCarrierGateway
&Version=2016-11-15
&VpcId=example
&ClientToken=9e240fab-508c-441d-a7d4-5b48e2efeeda
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcId.Malformed</Code>
      <Message>The vpc ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>95d58a8f-e4c6-4b26-8ff9-76154258db66</RequestID>
</Response>
```

`400` `InvalidVpcId.Malformed`: the placeholder values failed the operation's input validation.

### CreateClientVpnEndpoint

Creates a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 182
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateClientVpnEndpoint
&Version=2016-11-15
&ServerCertificateArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ClientToken=15d87494-9aa5-4de7-893c-fe01347fbdca
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the AuthenticationOptions parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>968a5aa8-7293-4806-9b0c-d66858f0d98f</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateClientVpnRoute

Adds a route to a network to a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateClientVpnRoute
&Version=2016-11-15
&ClientVpnEndpointId=example
&DestinationCidrBlock=example
&ClientToken=f1c20c19-1101-453e-b762-d79fd120e102
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter destinationCidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>9546c9ec-745f-4288-bf27-11a8a4928a04</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCoipCidr

Creates a range of customer-owned IP addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCoipCidr
&Version=2016-11-15
&Cidr=example
&CoipPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpv4PoolCoipId.Malformed</Code>
      <Message>The coip-pool ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c278e9ef-449e-49ba-afd6-11eaa53bf812</RequestID>
</Response>
```

`400` `InvalidIpv4PoolCoipId.Malformed`: the placeholder values failed the operation's input validation.

### CreateCoipPool

Creates a pool of customer-owned IP (CoIP) addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCoipPool
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>b1557146-9c9b-415b-bab9-c27afc305535</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### CreateCustomerGateway

Provides information to Amazon Web Services about your customer gateway device.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCustomerGateway
&Version=2016-11-15
&Type=ipsec.1
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 442
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateCustomerGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <customerGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <tagSet></tagSet>
    <customerGatewayId>cgw-0000002cf33cb9c26</customerGatewayId>
    <state>available</state>
    <type>ipsec.1</type>
    <bgpAsn>65000</bgpAsn>
    <certificatePinning>false</certificatePinning>
  </customerGateway>
  <requestId>7ff9d355-9931-4a21-966c-7401cefa7b05</requestId>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateDefaultSubnet

Creates a default subnet with a size /20 IPv4 CIDR block in the specified Availability Zone in your default VPC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDefaultSubnet
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either availabilityZone or availabilityZoneId must be specified, but not both</Message>
    </Error>
  </Errors>
  <RequestID>e5939307-df3b-47b1-b297-b29c90169411</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateDefaultVpc

Creates a default VPC with a size /16 IPv4 CIDR block and a default subnet in each Availability Zone.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDefaultVpc
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DefaultVpcAlreadyExists</Code>
      <Message>A Default VPC already exists for this account in this region.</Message>
    </Error>
  </Errors>
  <RequestID>b855fc07-6dee-4431-b9b6-c8c1480d6f04</RequestID>
</Response>
```

`400` `DefaultVpcAlreadyExists`.

### CreateDelegateMacVolumeOwnershipTask

Delegates ownership of the Amazon EBS root volume for an Apple silicon Mac instance to an administrative user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDelegateMacVolumeOwnershipTask
&Version=2016-11-15
&ClientToken=286e6223-4617-46e1-80ec-f9a5ddb8f6cb
&InstanceId=example
&MacCredentials=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>75f36161-187d-4b14-8cc7-557fb501a77e</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### CreateDhcpOptions

Creates a custom set of DHCP options.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDhcpOptions
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the DhcpConfigurations parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>bc6aae6f-691c-400e-8a66-d265fca6d1c2</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateEgressOnlyInternetGateway

[IPv6 only] Creates an egress-only internet gateway for your VPC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEgressOnlyInternetGateway
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcId.Malformed</Code>
      <Message>The vpc ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>821cdb11-be89-4f11-9357-032f1af65c7e</RequestID>
</Response>
```

`400` `InvalidVpcId.Malformed`: the placeholder values failed the operation's input validation.

### CreateFleet

Creates an EC2 Fleet that contains the configuration information for On-Demand Instances and Spot Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateFleet
&Version=2016-11-15
&ClientToken=12a14828-e04d-41ec-afa3-51d7a43e0a4c
&TargetCapacitySpecification.TotalTargetCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the LaunchTemplateConfigs parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>0c552cca-2987-498c-82df-a8b040e74acb</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateFlowLogs

Creates one or more flow logs to capture information about IP traffic for a specific network interface, subnet, or VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateFlowLogs
&Version=2016-11-15
&ResourceId.1=example
&ResourceType=VPC
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 317
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>1 validation error detected: Value &apos;[example]&apos; at &apos;resourceId&apos; has an invalid format</Message>
    </Error>
  </Errors>
  <RequestID>614861a9-ebb3-4651-98ee-3766711a14c3</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateFpgaImage

Creates an Amazon FPGA Image (AFI) from the specified design checkpoint (DCP).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateFpgaImage
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the InputStorageLocation parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>549c0250-c2d7-40bf-b561-2ba91d90b50c</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateImage

Creates an Amazon EBS-backed AMI from an Amazon EBS-backed instance that is either running or stopped.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateImage
&Version=2016-11-15
&InstanceId=example
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6638f39b-064f-4947-9b83-87d2c8cbe932</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### CreateImageUsageReport

Creates a report that shows how your image is used across other Amazon Web Services accounts.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateImageUsageReport
&Version=2016-11-15
&ImageId=example
&ClientToken=c7b10a9b-46a6-4338-95d0-ecf98653a79e
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the ResourceTypes parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>df05b26f-7faa-4aba-9f1c-48b18f98fa92</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateInstanceConnectEndpoint

Creates an EC2 Instance Connect Endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInstanceConnectEndpoint
&Version=2016-11-15
&SubnetId=example
&ClientToken=e243e1b4-c1d2-4871-9e51-11522b2fbfe5
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.NotFound</Code>
      <Message>The subnet ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>494b014f-9d38-4c7a-993a-e032142f4008</RequestID>
</Response>
```

`400` `InvalidSubnetID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateInstanceEventWindow

Creates an event window in which scheduled events for the associated Amazon EC2 instances can run.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInstanceEventWindow
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either cronExpression or timeRanges must be specified</Message>
    </Error>
  </Errors>
  <RequestID>ae833a5f-9579-45fd-bb8a-f0b8da4351fa</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateInstanceExportTask

Exports a running or stopped instance to an Amazon S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInstanceExportTask
&Version=2016-11-15
&InstanceId=example
&TargetEnvironment=citrix
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>InvalidParameter</Code>
      <Message>The instance ID provided (example) does not exist. Please make sure the ID is correct.</Message>
    </Error>
  </Errors>
  <RequestID>7cad788c-3662-4d1b-bbf9-eb894851a0f9</RequestID>
</Response>
```

`400` `InvalidParameter`: the placeholder values failed the operation's input validation.

### CreateInternetGateway

Creates an internet gateway for use with a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInternetGateway
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 419
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <internetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet></attachmentSet>
    <internetGatewayId>igw-0000002cf33df3233</internetGatewayId>
    <ownerId>000000000000</ownerId>
    <tagSet></tagSet>
    <association></association>
  </internetGateway>
  <requestId>24a56cc0-6222-4089-b958-d70a7d53900d</requestId>
</CreateInternetGatewayResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateInterruptibleCapacityReservationAllocation

Creates an interruptible Capacity Reservation by specifying the number of unused instances you want to allocate from your source reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInterruptibleCapacityReservationAllocation
&Version=2016-11-15
&CapacityReservationId=example
&InstanceCount=1
&ClientToken=76128eca-ab3a-41fe-9daa-0c68a6440f00
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>e0204ff1-4005-4746-849d-7274ea9708d2</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpam

Create an IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpam
&Version=2016-11-15
&ClientToken=34053775-8108-4470-9db2-5827a503b70f
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1077
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateIpamResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipam xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <ipamId>ipam-0000002cf33eef76c</ipamId>
    <ipamArn>arn:aws:ec2::000000000000:ipam/ipam-0000002cf33eef76c</ipamArn>
    <ipamRegion>us-east-1</ipamRegion>
    <publicDefaultScopeId>ipam-scope-0000002cf33f8d41f</publicDefaultScopeId>
    <privateDefaultScopeId>ipam-scope-0000002cf340f1336</privateDefaultScopeId>
    <scopeCount>2</scopeCount>
    <operatingRegionSet>
… (15 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateIpamExternalResourceVerificationToken

Create a verification token.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamExternalResourceVerificationToken
&Version=2016-11-15
&IpamId=example
&ClientToken=712e7a21-3b52-4081-b1a5-8e99a6d01b6f
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>f9397d84-40a1-4c08-a80a-e04b3bcb9c90</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamInternetRegistryAssociation

Creates an association between an IPAM and a Regional Internet Registry (RIR) for Resource Public Key Infrastructure (RPKI) management.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamInternetRegistryAssociation
&Version=2016-11-15
&IpamId=example
&Rir=ripe
&OrganizationHandle=example
&ClientToken=b3e0133d-e79f-4d49-9e62-1af929871e41
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>d5afa3dd-e5e5-4091-9f1e-64931612351f</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamPolicy

Creates an IPAM policy.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamPolicy
&Version=2016-11-15
&ClientToken=098d66ae-4427-4e25-8592-b23323e26d2d
&IpamId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>670e296d-2cde-4f0c-9dc4-e9270bc62858</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamPool

Create an IP address pool for Amazon VPC IP Address Manager (IPAM).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamPool
&Version=2016-11-15
&IpamScopeId=example
&AddressFamily=ipv4
&ClientToken=2cad27f9-497b-46cd-b811-1bc97b88bf24
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamScopeId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>ed26e1e3-8eff-4032-a4ef-21052f0affe4</RequestID>
</Response>
```

`400` `InvalidIpamScopeId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamPrefixListResolver

Creates an IPAM prefix list resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamPrefixListResolver
&Version=2016-11-15
&IpamId=example
&AddressFamily=ipv4
&ClientToken=c10e14f9-4fbe-45b0-8e99-92d6e34b1d30
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b070ea22-7e19-40fa-a3b9-2fb4244ffa1a</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamPrefixListResolverTarget

Creates an IPAM prefix list resolver target.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamPrefixListResolverTarget
&Version=2016-11-15
&IpamPrefixListResolverId=example
&PrefixListId=example
&PrefixListRegion=example
&TrackLatestVersion=false
&ClientToken=24ba8407-ede7-459a-a785-d33530f63462
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>7c983be0-1fe9-4f40-b52d-f552defcaf62</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamResourceDiscovery

Creates an IPAM resource discovery.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamResourceDiscovery
&Version=2016-11-15
&ClientToken=6f7b2995-7cbc-4ccb-a608-75d5c2e4d90d
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 825
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateIpamResourceDiscoveryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamResourceDiscovery xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <ipamResourceDiscoveryId>ipam-res-disco-0000002cf343c0af9</ipamResourceDiscoveryId>
    <ipamResourceDiscoveryArn>arn:aws:ec2::000000000000:ipam-resource-discovery/ipam-res-disco-0000002cf343c0af9</ipamResourceDiscoveryArn>
    <ipamResourceDiscoveryRegion>us-east-1</ipamResourceDiscoveryRegion>
    <operatingRegionSet>
      <item>
        <regionName>us-east-1</regionName>
      </item>
… (8 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateIpamRoutingPolicyRegistration

Creates a routing policy registration and publishes Route Origin Authorizations (ROAs) to the RPKI for the specified CIDR prefix and ASNs.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamRoutingPolicyRegistration
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
&Cidr=example
&Asn.1=example
&ClientToken=bb84b0a8-a8d0-4bd5-9efd-48d3b58f6ec0
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamInternetRegistryAssociationId.Malformed</Code>
      <Message>The ipam-internet-registry-association ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a0cab5dd-aa97-4113-9721-79475616fb49</RequestID>
</Response>
```

`400` `InvalidIpamInternetRegistryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### CreateIpamScope

Create an IPAM scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIpamScope
&Version=2016-11-15
&IpamId=example
&ClientToken=f7bdd839-4dcb-41bd-9700-73b345a9c797
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>1a961419-c011-4512-81c6-e14d196859dd</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### CreateKeyPair

Creates an ED25519 or 2048-bit RSA key pair with the specified name and in the specified format.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateKeyPair
&Version=2016-11-15
&KeyName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 2035
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateKeyPairResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <keyPairId>key-0000002cf344a3fa4</keyPairId>
  <tagSet></tagSet>
  <keyName>example</keyName>
  <keyFingerprint>32:a1:ac:9f:fe:1e:7f:37:7f:30:f2:b9:b3:98:90:5f:a7:9d:0e:42</keyFingerprint>
  <keyMaterial>-----BEGIN RSA PRIVATE KEY-----
MIIEowIBAAKCAQEAxssEzjxQtlSYEwMnR3meZSonlnSAokfkAJyMtSk/sEIp9yTm
W88tqQkpmRiIR6iI5GoF//2rwNXZnmRbxvVOPXbmT797Jjhgx0ZgoHWYbXczrpci
jW3DGI2GT8BFrvnNzip/jaj5d6ch7wglyGVX9DlY02RI85Vu/ZQDbwf2ZKjlDfyC
TlUe2or+REt1JtM9KUYV8hbBzPYX4ZM/iipBDynNZ9810EHCi0dC3r9LA9ubGDjm
… (25 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateLaunchTemplate

Creates a launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchTemplate
&Version=2016-11-15
&ClientToken=00be74f7-af5d-45f2-aaaf-302e8a8b38d6
&LaunchTemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the LaunchTemplateData parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>3fc620fb-0df6-492a-9eab-08092357dbe5</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateLaunchTemplateVersion

Creates a new version of a launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchTemplateVersion
&Version=2016-11-15
&ClientToken=a2cd5de2-1ab4-4507-9050-d553596f4add
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the LaunchTemplateData parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>a4e035b3-132d-4828-bda5-5818008806f2</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateLocalGatewayRoute

Creates a static route for the specified local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayRoute
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f05dcb88-f9b9-4c73-a5d6-d2d4c59f177d</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### CreateLocalGatewayRouteTable

Creates a local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayRouteTable
&Version=2016-11-15
&LocalGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayID.Malformed</Code>
      <Message>The local-gateway ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>9043b460-89a7-4b30-b1dd-3871d02850cf</RequestID>
</Response>
```

`400` `InvalidLocalGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateLocalGatewayRouteTableVirtualInterfaceGroupAssociation

Creates a local gateway route table virtual interface group association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayRouteTableVirtualInterfaceGroupAssociation
&Version=2016-11-15
&LocalGatewayRouteTableId=example
&LocalGatewayVirtualInterfaceGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>83413fba-e361-45a7-863f-2a20a1885e60</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### CreateLocalGatewayRouteTableVpcAssociation

Associates the specified VPC with the specified local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayRouteTableVpcAssociation
&Version=2016-11-15
&LocalGatewayRouteTableId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>1ba0a757-c746-449c-ab12-2d7d902e6e7f</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateLocalGatewayVirtualInterface

Create a virtual interface for a local gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayVirtualInterface
&Version=2016-11-15
&LocalGatewayVirtualInterfaceGroupId=example
&OutpostLagId=example
&Vlan=1
&LocalAddress=example
&PeerAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 321
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayVirtualInterfaceGroupID.Malformed</Code>
      <Message>The local-gateway-virtual-interface-group ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>13426624-bdfa-4de6-acad-5dde884aec71</RequestID>
</Response>
```

`400` `InvalidLocalGatewayVirtualInterfaceGroupID.Malformed`: the placeholder values failed the operation's input validation.

### CreateLocalGatewayVirtualInterfaceGroup

Create a local gateway virtual interface group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLocalGatewayVirtualInterfaceGroup
&Version=2016-11-15
&LocalGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayID.Malformed</Code>
      <Message>The local-gateway ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>20085ba4-1019-4029-bd6d-8d9e144a0ac6</RequestID>
</Response>
```

`400` `InvalidLocalGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateMacSystemIntegrityProtectionModificationTask

Creates a System Integrity Protection (SIP) modification task to configure the SIP settings for an x86 Mac instance or Apple silicon Mac instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateMacSystemIntegrityProtectionModificationTask
&Version=2016-11-15
&ClientToken=ad1434a1-01b9-4c70-afde-a0ec15b4b3bc
&InstanceId=example
&MacSystemIntegrityProtectionStatus=enabled
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>b4e42e21-c7e3-49ef-b9d0-1a709564cf0a</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### CreateManagedPrefixList

Creates a managed prefix list.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateManagedPrefixList
&Version=2016-11-15
&PrefixListName=example
&MaxEntries=1
&AddressFamily=example
&ClientToken=98def155-a9fd-43fb-b462-eac1dc4c551c
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for addressFamily. Valid values: IPv4 | IPv6</Message>
    </Error>
  </Errors>
  <RequestID>966d6634-7dc0-4eb4-a8d8-72d4d6d47ccc</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateNatGateway

Creates a NAT gateway in the specified subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNatGateway
&Version=2016-11-15
&ClientToken=5b4e8f16-6070-404d-9994-b4db19b99cdb
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 255
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter subnetId</Message>
    </Error>
  </Errors>
  <RequestID>401d8bab-7279-487d-bd85-7a5db9f1d822</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateNetworkAcl

Creates a network ACL in a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkAcl
&Version=2016-11-15
&ClientToken=084dbb90-8bf2-4792-84d8-0dc74f1f6b2f
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>66a8f648-4647-4556-8711-52149ea353cf</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateNetworkAclEntry

Creates an entry (a rule) in a network ACL with the specified rule number.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=example
&RuleNumber=1
&Protocol=example
&RuleAction=allow
&Egress=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkAclID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>6b200bad-c3f4-4e12-b410-d121726468b4</RequestID>
</Response>
```

`400` `InvalidNetworkAclID.Malformed`: the placeholder values failed the operation's input validation.

### CreateNetworkInsightsAccessScope

Creates a Network Access Scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInsightsAccessScope
&Version=2016-11-15
&ClientToken=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 800
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateNetworkInsightsAccessScopeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAccessScope xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <networkInsightsAccessScopeId>nis-0000002cf345d2047</networkInsightsAccessScopeId>
    <networkInsightsAccessScopeArn>arn:aws:ec2:us-east-1:000000000000:network-insights-access-scope/nis-0000002cf345d2047</networkInsightsAccessScopeArn>
    <createdDate>2026-12-31T20:14:18.213Z</createdDate>
    <updatedDate>2026-12-31T20:14:18.213Z</updatedDate>
    <tagSet></tagSet>
  </networkInsightsAccessScope>
  <networkInsightsAccessScopeContent>
    <networkInsightsAccessScopeId>nis-0000002cf345d2047</networkInsightsAccessScopeId>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateNetworkInsightsPath

Creates a path to analyze for reachability.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInsightsPath
&Version=2016-11-15
&Source=example
&Protocol=tcp
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 367
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include either the Destination parameter or the FilterAtSource.DestinationAddress parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>b02d5e3d-4a69-4be2-a0a1-8d7e74020e21</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateNetworkInterface

Creates a network interface in the specified subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInterface
&Version=2016-11-15
&ClientToken=25a0166a-e123-4ee2-8811-088566c0e5eb
&SubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.NotFound</Code>
      <Message>The subnet ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e38e5301-2a3c-4e02-90f6-a0fe5fde3453</RequestID>
</Response>
```

`400` `InvalidSubnetID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateNetworkInterfacePermission

Grants an Amazon Web Services-authorized account permission to attach the specified network interface to an instance in their account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInterfacePermission
&Version=2016-11-15
&NetworkInterfaceId=example
&Permission=INSTANCE-ATTACH
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter awsAccountId</Message>
    </Error>
  </Errors>
  <RequestID>bc9bc0a7-1722-4cf6-9208-417e585335f6</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreatePlacementGroup

Creates a placement group in which to launch instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlacementGroup
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter GroupName</Message>
    </Error>
  </Errors>
  <RequestID>a4150262-b528-42d4-ad88-cd7ab4ca42f1</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreatePublicIpv4Pool

Creates a public IPv4 address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePublicIpv4Pool
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 215
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreatePublicIpv4PoolResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <poolId>ipv4pool-ec2-0000002cf346f0558</poolId>
  <requestId>b3762696-84d1-432f-9953-f1cd69c41337</requestId>
</CreatePublicIpv4PoolResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateReplaceRootVolumeTask

Replaces the EBS-backed root volume for a running instance with a new volume that is restored to the original root volume's launch state, that is restored to a specific snapshot taken from the original root volume, that is restored from an AMI that has the same key characteristics as that of the instance, or that is replaced by a specified volume.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateReplaceRootVolumeTask
&Version=2016-11-15
&InstanceId=example
&ClientToken=c9c16ad7-3783-45c8-be40-b239c003020f
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>ba852cee-e73c-45f7-9530-1c5a12f1e1b0</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### CreateReservedInstancesListing

Creates a listing for Amazon EC2 Standard Reserved Instances to be sold in the Reserved Instance Marketplace.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateReservedInstancesListing
&Version=2016-11-15
&ReservedInstancesId=example
&InstanceCount=1
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the PriceSchedules parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>a560f3d4-d19e-4b25-ad46-fa9b14e59db6</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateRestoreImageTask

Starts a task that restores an AMI from an Amazon S3 object that was previously created by using CreateStoreImageTask .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRestoreImageTask
&Version=2016-11-15
&Bucket=example
&ObjectKey=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 364
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRequest</Code>
      <Message>Error accessing resource in S3. Check permissions, naming, and ensure the bucket is within the same region as the API endpoint. Bucket: example, Key: example.</Message>
    </Error>
  </Errors>
  <RequestID>4c9d2b64-dbb8-4d19-9902-ca8db5387882</RequestID>
</Response>
```

`400` `InvalidRequest`: the placeholder values failed the operation's input validation.

### CreateRoute

Creates a route in a route table within a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 327
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter destinationCidrBlock, destinationIpv6CidrBlock or destinationPrefixListId</Message>
    </Error>
  </Errors>
  <RequestID>17818ef7-497a-45d2-80f3-40dce24d4caa</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateRouteServer

Creates a new route server to manage dynamic routing in a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteServer
&Version=2016-11-15
&AmazonSideAsn=1
&ClientToken=2ea689ea-7960-4f66-9c10-a9a75fe1b3bf
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 464
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateRouteServerResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeServer xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <routeServerId>rs-0000002cf347818d8</routeServerId>
    <amazonSideAsn>1</amazonSideAsn>
    <state>pending</state>
    <tagSet></tagSet>
    <persistRoutesState>disabled</persistRoutesState>
    <snsNotificationsEnabled>false</snsNotificationsEnabled>
  </routeServer>
  <requestId>642fcbf7-03da-42bd-b1d1-51f8547ee788</requestId>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateRouteServerEndpoint

Creates a new endpoint for a route server in a specified subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteServerEndpoint
&Version=2016-11-15
&RouteServerId=example
&SubnetId=example
&ClientToken=b7e5064e-a431-4478-9424-682bcd089cfe
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>d05643f2-48ac-48b3-9f49-119f51dde0fb</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### CreateRouteServerPeer

Creates a new BGP peer for a specified route server endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteServerPeer
&Version=2016-11-15
&RouteServerEndpointId=example
&PeerAddress=example
&BgpOptions.PeerAsn=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerEndpointId.NotFound</Code>
      <Message>The route-server-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a225d360-8785-4e55-ad6c-85c32970fe7e</RequestID>
</Response>
```

`400` `InvalidRouteServerEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateRouteTable

Creates a route table for the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteTable
&Version=2016-11-15
&ClientToken=a770569d-c943-4a02-9aa3-310c2d9ec85c
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>aa8cc4d9-b8d5-442e-8588-18c56ede0f46</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSecondaryNetwork

Creates a secondary network.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecondaryNetwork
&Version=2016-11-15
&ClientToken=c04533bf-5305-4296-8fdb-6a20e80a89a5
&Ipv4CidrBlock=example
&NetworkType=rdma
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 300
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter ipv4CidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>e617999c-1551-4381-9853-925eb0cca706</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateSecondarySubnet

Creates a secondary subnet in a secondary network.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecondarySubnet
&Version=2016-11-15
&ClientToken=b41ae075-4371-4ad2-b1d8-54ef2ff1958f
&Ipv4CidrBlock=example
&SecondaryNetworkId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 300
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter ipv4CidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>d8b67e06-bf0f-40df-b449-5d072f31ce66</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateSecurityGroup

Creates a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&GroupDescription=example
&GroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-0000002cf348eaa2d</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-0000002cf348eaa2d</securityGroupArn>
  <return>true</return>
  <requestId>4248888c-4411-4fe5-a2ce-57e4825f3457</requestId>
</CreateSecurityGroupResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-createsecuritygroup) for a successful call.

### CreateSnapshot

Creates a snapshot of an EBS volume and stores it in Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSnapshot
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>Value ( example ) for parameter VOLUME is invalid. </Message>
    </Error>
  </Errors>
  <RequestID>3c3d9d73-990c-414b-b776-1e6e9230918d</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### CreateSnapshots

Creates crash-consistent snapshots of multiple EBS volumes attached to an Amazon EC2 instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSnapshots
&Version=2016-11-15
&InstanceSpecification.InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 244
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>Unable to unobfuscate ID.</Message>
    </Error>
  </Errors>
  <RequestID>83142488-079e-4568-90b5-464d16d7f89c</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### CreateSpotDatafeedSubscription

Creates a data feed for Spot Instances, enabling you to view Spot Instance usage logs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSpotDatafeedSubscription
&Version=2016-11-15
&Bucket=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 365
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateSpotDatafeedSubscriptionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <spotDatafeedSubscription xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <bucket>example</bucket>
    <ownerId>000000000000</ownerId>
    <state>Active</state>
  </spotDatafeedSubscription>
  <requestId>faabb4d1-9a91-4e5c-b556-b52032f4c6d9</requestId>
</CreateSpotDatafeedSubscriptionResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateStoreImageTask

Stores an AMI as a single object in an Amazon S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStoreImageTask
&Version=2016-11-15
&ImageId=example
&Bucket=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>dad6a7e4-120f-47b4-82c8-be5a48a4ce34</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### CreateSubnet

Creates a subnet in the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 283
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either &apos;cidrBlock&apos; or &apos;ipv6CidrBlock&apos; must be specified</Message>
    </Error>
  </Errors>
  <RequestID>1e761bc7-f870-4123-a3ca-a6e1db73e556</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createsubnet) for a successful call.

### CreateSubnetCidrReservation

Creates a subnet CIDR reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnetCidrReservation
&Version=2016-11-15
&SubnetId=example
&Cidr=example
&ReservationType=prefix
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter cidr is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>004e82f4-4826-420c-9d98-1a0b97b7b42c</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTags

Adds or overwrites only the specified tags for the specified Amazon EC2 resource or resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTags
&Version=2016-11-15
&ResourceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 275
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the Tags parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>5e836b2c-8094-44de-8b24-a82a02cee370</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateTrafficMirrorFilter

Creates a Traffic Mirror filter.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrafficMirrorFilter
&Version=2016-11-15
&ClientToken=8e575ea0-f829-4f32-a7c3-a50f04fe6208
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 544
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateTrafficMirrorFilterResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <trafficMirrorFilter xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <trafficMirrorFilterId>tmf-0000002cf34aec74f</trafficMirrorFilterId>
    <ingressFilterRuleSet></ingressFilterRuleSet>
    <egressFilterRuleSet></egressFilterRuleSet>
    <networkServiceSet></networkServiceSet>
    <tagSet></tagSet>
  </trafficMirrorFilter>
  <clientToken>8e575ea0-f829-4f32-a7c3-a50f04fe6208</clientToken>
  <requestId>60d59bfd-7cdc-4914-a2de-7e23e99c21ca</requestId>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateTrafficMirrorFilterRule

Creates a Traffic Mirror filter rule.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrafficMirrorFilterRule
&Version=2016-11-15
&TrafficMirrorFilterId=example
&TrafficDirection=ingress
&RuleNumber=1
&RuleAction=accept
&DestinationCidrBlock=example
&SourceCidrBlock=example
&ClientToken=647a9050-5d7b-48c8-ae10-2ea41729f797
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter destinationCidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>fff64437-c220-459c-ae9e-dae2eee786da</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTrafficMirrorSession

Creates a Traffic Mirror session.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 204
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrafficMirrorSession
&Version=2016-11-15
&NetworkInterfaceId=example
&TrafficMirrorTargetId=example
&TrafficMirrorFilterId=example
&SessionNumber=1
&ClientToken=85873d10-ecb1-4103-8866-39b1e99864df
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>d4898db5-aea0-47b7-9dfa-2793e7adbb5f</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### CreateTrafficMirrorTarget

Creates a target for your Traffic Mirror session.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrafficMirrorTarget
&Version=2016-11-15
&ClientToken=f8dc7bc7-8131-42f6-b97e-111d507f9784
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 308
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameter</Code>
      <Message>Either networkInterfaceId, networkLoadBalancerArn or gatewayLoadBalancerEndpointId must be specified</Message>
    </Error>
  </Errors>
  <RequestID>e0c88673-4528-4d21-a968-58aae3348d9e</RequestID>
</Response>
```

`400` `InvalidParameter`: the placeholder values failed the operation's input validation.

### CreateTransitGateway

Creates a transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGateway
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1246
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateTransitGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayId>tgw-0000002cf34bd040b</transitGatewayId>
    <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-0000002cf34bd040b</transitGatewayArn>
    <state>pending</state>
    <ownerId>000000000000</ownerId>
    <creationTime>2026-12-31T20:14:18.276Z</creationTime>
    <options>
      <amazonSideAsn>64512</amazonSideAsn>
      <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
… (16 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateTransitGatewayConnect

Creates a Connect attachment from a specified transit gateway attachment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayConnect
&Version=2016-11-15
&TransportTransitGatewayAttachmentId=example
&Options.Protocol=gre
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>9dd11808-9df7-4258-ba9b-4c97b74abc3f</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayConnectPeer

Creates a Connect peer for a specified transit gateway Connect attachment between a transit gateway and an appliance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayConnectPeer
&Version=2016-11-15
&TransitGatewayAttachmentId=example
&PeerAddress=example
&InsideCidrBlocks.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>02a35e1d-ca4c-4cd6-bd4a-5cb8ce7e1e60</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayMeteringPolicy

Creates a metering policy for a transit gateway to track and measure network traffic.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayMeteringPolicy
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>a5f9d3b6-d239-41fc-a558-cdddeee491b6</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayMeteringPolicyEntry

Creates an entry in a transit gateway metering policy to define traffic measurement rules.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 162
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayMeteringPolicyEntry
&Version=2016-11-15
&TransitGatewayMeteringPolicyId=example
&PolicyRuleNumber=1
&MeteredAccount=source-attachment-owner
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMeteringPolicyIdMalformedException</Code>
      <Message>The transit-gateway-metering-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>7249ac3f-ee15-47ec-ba6f-243b4a7d13dd</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMeteringPolicyIdMalformedException`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayMulticastDomain

Creates a multicast domain using the specified transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayMulticastDomain
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>26007ce9-1afd-4cbc-b3ee-e401da75d3bf</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayPeeringAttachment

Requests a transit gateway peering attachment between the specified transit gateway (requester) and a peer transit gateway (accepter).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayPeeringAttachment
&Version=2016-11-15
&TransitGatewayId=example
&PeerTransitGatewayId=example
&PeerAccountId=example
&PeerRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 336
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value example for PeerTransitGatewayId. The value of PeerTransitGatewayId needs to be different to TransitGatewayId</Message>
    </Error>
  </Errors>
  <RequestID>3f33cc6e-87a2-4a71-b20d-24fd2a568799</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayPolicyTable

Creates a transit gateway policy table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayPolicyTable
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>b078a943-2fdf-4ac9-822a-a24682b247d8</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayPolicyTableEntry

Creates an entry in a transit gateway policy table to route matching traffic to a specified route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayPolicyTableEntry
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
&PolicyRuleNumber=example
&TargetRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 315
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter policyRuleNumber is invalid. A rule number is a positive integer, from 1</Message>
    </Error>
  </Errors>
  <RequestID>7f92596c-21e7-46ae-87a8-cbd0cabc5f14</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayPrefixListReference

Creates a reference (route) to a prefix list in a specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayPrefixListReference
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>ba0d4da2-56fa-47ab-aa91-487e1f4a656d</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayRoute

Creates a static route for the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRoute
&Version=2016-11-15
&DestinationCidrBlock=example
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for destinationCidrBlock. A destination is a CIDR block</Message>
    </Error>
  </Errors>
  <RequestID>a1a1872c-bb99-4a40-bfdc-0db2f52f2d25</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayRouteTable

Creates a route table for the specified transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>274dba77-95ab-4cbd-a064-4ff348a0a8c5</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayRouteTableAnnouncement

Advertises a new transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRouteTableAnnouncement
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&PeeringAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>41b5c47a-4b1e-4019-bea1-6ef93f6fb3c3</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### CreateTransitGatewayVpcAttachment

Attaches the specified VPC to the specified transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayId=example
&VpcId=example
&SubnetIds.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.Malformed</Code>
      <Message>The subnet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c340903c-d72b-4e14-8fc6-dc5d3df3ee3c</RequestID>
</Response>
```

`400` `InvalidSubnetID.Malformed`: the placeholder values failed the operation's input validation.

### CreateVerifiedAccessEndpoint

An Amazon Web Services Verified Access endpoint is where you define your application along with an optional endpoint-level access policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVerifiedAccessEndpoint
&Version=2016-11-15
&VerifiedAccessGroupId=example
&EndpointType=load-balancer
&AttachmentType=vpc
&ClientToken=86802f94-ef12-4775-9f97-84e5ca874fc7
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>loadBalancerOptions is required when endpointType is load-balancer</Message>
    </Error>
  </Errors>
  <RequestID>0ec54dac-8eeb-4cd0-a81f-155ae2161578</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVerifiedAccessGroup

An Amazon Web Services Verified Access group is a collection of Amazon Web Services Verified Access endpoints who's associated applications have similar security requirements.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVerifiedAccessGroup
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&ClientToken=93ef0444-e960-4f90-9180-93ba9db799af
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>f6decf78-293b-468f-8d0a-c3d6d3028bea</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateVerifiedAccessInstance

An Amazon Web Services Verified Access instance is a regional entity that evaluates application requests and grants access only when your security requirements are met.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVerifiedAccessInstance
&Version=2016-11-15
&ClientToken=888bd172-28b3-4bcb-b923-f6d241eef6a9
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 690
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateVerifiedAccessInstanceResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <verifiedAccessInstance xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <verifiedAccessInstanceId>vai-0000002cf34d949ea</verifiedAccessInstanceId>
    <verifiedAccessTrustProviderSet></verifiedAccessTrustProviderSet>
    <creationTime>2026-12-31T20:14:18.313231Z</creationTime>
    <lastUpdatedTime>2026-12-31T20:14:18.313231Z</lastUpdatedTime>
    <tagSet></tagSet>
    <fipsEnabled>false</fipsEnabled>
    <verifiedAccessInstanceTransitGatewayAttachmentSet></verifiedAccessInstanceTransitGatewayAttachmentSet>
  </verifiedAccessInstance>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateVerifiedAccessTrustProvider

A trust provider is a third-party entity that creates, maintains, and manages identity information for users and devices.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVerifiedAccessTrustProvider
&Version=2016-11-15
&TrustProviderType=user
&PolicyReferenceName=example
&ClientToken=11d62cef-02cf-4874-b6fd-8078421fcafb
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>userTrustProviderType is required when trustProviderType is user</Message>
    </Error>
  </Errors>
  <RequestID>7220bde9-0c41-433c-a1c7-a33dd7a4d0d6</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVolume

Creates an EBS volume that can be attached to an instance in the same Availability Zone.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVolume
&Version=2016-11-15
&ClientToken=57dae450-7890-4db0-8951-2f46cb1e9979
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either availabilityZone or availabilityZoneId must be specified</Message>
    </Error>
  </Errors>
  <RequestID>23de5897-5eff-4852-8ef5-c35db72486f5</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVpc

Creates a VPC with the specified CIDR blocks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either &apos;cidrBlock&apos; or &apos;ipv4IpamPoolId&apos; should be provided.</Message>
    </Error>
  </Errors>
  <RequestID>8bac3378-ea4e-43fe-b828-cec90ae02e92</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createvpc) for a successful call.

### CreateVpcBlockPublicAccessExclusion

Create a VPC Block Public Access (BPA) exclusion.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcBlockPublicAccessExclusion
&Version=2016-11-15
&InternetGatewayExclusionMode=allow-bidirectional
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>One of the following parameters must be provided: VpcId, SubnetId</Message>
    </Error>
  </Errors>
  <RequestID>eacd0618-8b41-4a6a-aad4-77966891acee</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVpcEncryptionControl

Creates a VPC Encryption Control configuration for a specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEncryptionControl
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>d0dbcd11-e983-4d8e-8a94-4d208d3d8b5a</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateVpcEndpoint

Creates a VPC endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpoint
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter ServiceName</Message>
    </Error>
  </Errors>
  <RequestID>c7c7a8ea-dcd9-4e1a-911b-2e75711e170a</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVpcEndpointConnectionNotification

Creates a connection notification for a specified VPC endpoint or VPC endpoint service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 181
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpointConnectionNotification
&Version=2016-11-15
&ConnectionNotificationArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ConnectionEvents.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameter</Code>
      <Message>Either serviceId or vpcEndpointId must be specified</Message>
    </Error>
  </Errors>
  <RequestID>2f1c86a2-54e6-490c-ada0-90e53eecb32e</RequestID>
</Response>
```

`400` `InvalidParameter`: the placeholder values failed the operation's input validation.

### CreateVpcEndpointServiceConfiguration

Creates a VPC endpoint service to which service consumers (Amazon Web Services accounts, users, and IAM roles) can connect.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpointServiceConfiguration
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>You must specify either NetworkLoadBalancerArn or GatewayLoadBalancerArn</Message>
    </Error>
  </Errors>
  <RequestID>6daf07f6-8b4d-4d40-a834-9f655f6106fa</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateVpcPeeringConnection

Requests a VPC peering connection between two VPCs: a requester VPC that you own and an accepter VPC with which to create the connection.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcPeeringConnection
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter peerVpcId</Message>
    </Error>
  </Errors>
  <RequestID>db8b4d01-40bc-4c2b-8065-7b444a86ad40</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVpnConcentrator

Creates a VPN concentrator that aggregates multiple VPN connections to a transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConcentrator
&Version=2016-11-15
&Type=ipsec.1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter transitGatewayId</Message>
    </Error>
  </Errors>
  <RequestID>2bfd0e96-702f-4456-b763-b9ed408959e9</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateVpnConnection

Creates a VPN connection between an existing virtual private gateway or transit gateway and a customer gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnection
&Version=2016-11-15
&CustomerGatewayId=example
&Type=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 303
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for type. The only supported type is &apos;ipsec.1&apos;</Message>
    </Error>
  </Errors>
  <RequestID>a25a7f48-7233-40f9-81bf-c171d8489da6</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateVpnConnectionRoute

Creates a static route associated with a VPN connection between an existing virtual private gateway and a VPN customer gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnectionRoute
&Version=2016-11-15
&DestinationCidrBlock=example
&VpnConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter destinationCidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>4db3e61c-b359-48e7-b3a1-def0d03b88c8</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateVpnGateway

Creates a virtual private gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnGateway
&Version=2016-11-15
&Type=ipsec.1
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 405
date: Thu, 31 Dec 2026 20:14:18 GMT

<CreateVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <amazonSideAsn>64512</amazonSideAsn>
    <tagSet></tagSet>
    <vpnGatewayId>vgw-0000002cf34efabe8</vpnGatewayId>
    <state>pending</state>
    <type>ipsec.1</type>
    <attachments></attachments>
  </vpnGateway>
  <requestId>ffcb8509-5826-40a5-981f-185946dd9a9a</requestId>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteApplicationStatusCheck

Deletes an application status check.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplicationStatusCheck
&Version=2016-11-15
&ApplicationStatusCheckId=example
&ClientToken=8aa1d893-96eb-4849-8bbe-3ffdeabd8ed5
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidApplicationStatusCheckId.Malformed</Code>
      <Message>The application-status-check ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5ca8bf21-6f0e-448f-8913-48ef60d6ed18</RequestID>
</Response>
```

`400` `InvalidApplicationStatusCheckId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteCapacityManagerDataExport

Deletes an existing Capacity Manager data export configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCapacityManagerDataExport
&Version=2016-11-15
&CapacityManagerDataExportId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityManagerDataExportId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>4e3e7385-e5d9-4338-bfe4-90fb0e7620e1</RequestID>
</Response>
```

`400` `InvalidCapacityManagerDataExportId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteCarrierGateway

Deletes a carrier gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCarrierGateway
&Version=2016-11-15
&CarrierGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 280
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCarrierGatewayID.NotFound</Code>
      <Message>The CarrierGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e7524afc-09c6-4ab8-be7e-04bb2eaffa0e</RequestID>
</Response>
```

`400` `InvalidCarrierGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteClientVpnEndpoint

Deletes the specified Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteClientVpnEndpoint
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>56d8087a-31ce-4cd8-9b95-257ed39bba32</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteClientVpnEndpointAuthorizationPolicy

Deletes the authorization policy for a Client VPN endpoint.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteClientVpnEndpointAuthorizationPolicy
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>4f5c9c1a-1f97-4c48-a98c-52a159d12056</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteClientVpnRoute

Deletes a route from a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteClientVpnRoute
&Version=2016-11-15
&ClientVpnEndpointId=example
&DestinationCidrBlock=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter destinationCidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>763312f2-00f1-41d3-928d-a66c2357fcff</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCoipCidr

Deletes a range of customer-owned IP addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCoipCidr
&Version=2016-11-15
&Cidr=example
&CoipPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpv4PoolCoipId.Malformed</Code>
      <Message>The coip-pool ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>0eb98253-145a-4b29-b74e-9efa5a75830a</RequestID>
</Response>
```

`400` `InvalidIpv4PoolCoipId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteCoipPool

Deletes a pool of customer-owned IP (CoIP) addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCoipPool
&Version=2016-11-15
&CoipPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpv4PoolCoipId.Malformed</Code>
      <Message>The coip-pool ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>4f727bd7-641f-4796-b74b-ada121103d60</RequestID>
</Response>
```

`400` `InvalidIpv4PoolCoipId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteCustomerGateway

Deletes the specified customer gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCustomerGateway
&Version=2016-11-15
&CustomerGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 282
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCustomerGatewayID.NotFound</Code>
      <Message>The customerGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e5ca9d3a-ece3-4251-bff5-2ae8b9be5359</RequestID>
</Response>
```

`400` `InvalidCustomerGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDhcpOptions

Deletes the specified set of DHCP options.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidDhcpOptionsId.Malformed</Code>
      <Message>The dhcp-options ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>59f40eea-568c-4177-b254-e214f3255a9e</RequestID>
</Response>
```

`400` `InvalidDhcpOptionsId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteEgressOnlyInternetGateway

Deletes an egress-only internet gateway.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEgressOnlyInternetGateway
&Version=2016-11-15
&EgressOnlyInternetGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidGatewayID.NotFound</Code>
      <Message>The eigw ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>596a03a4-1856-4877-a2aa-64ad2a0b3f07</RequestID>
</Response>
```

`400` `InvalidGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFleets

Deletes the specified EC2 Fleet request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteFleets
&Version=2016-11-15
&FleetId.1=example
&TerminateInstances=false
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 451
date: Thu, 31 Dec 2026 20:14:18 GMT

<DeleteFleetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <successfulFleetDeletionSet></successfulFleetDeletionSet>
  <unsuccessfulFleetDeletionSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <error>
        <code>fleetIdMalformed</code>
        <message>Invalid id: &quot;example&quot;</message>
      </error>
      <fleetId>example</fleetId>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteFlowLogs

Deletes one or more flow logs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteFlowLogs
&Version=2016-11-15
&FlowLogId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>1 validation error detected: Value &apos;[example]&apos; at &apos;flowLogId&apos; has an invalid format</Message>
    </Error>
  </Errors>
  <RequestID>9aac5eb7-dbdc-4b4a-a1f2-ec0b11ace1cd</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteFpgaImage

Deletes the specified Amazon FPGA Image (AFI).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteFpgaImage
&Version=2016-11-15
&FpgaImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFpgaImageID.Malformed</Code>
      <Message>Image ID &apos;example&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>2408efa0-ff08-4297-a3f5-748d2e446141</RequestID>
</Response>
```

`400` `InvalidFpgaImageID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteImageUsageReport

Deletes the specified image usage report.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteImageUsageReport
&Version=2016-11-15
&ReportId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidImageUsageReportId.Malformed</Code>
      <Message>The image-usage-report ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>7f77765c-3ff1-4273-81c6-6dcdc42f89c2</RequestID>
</Response>
```

`400` `InvalidImageUsageReportId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteInstanceConnectEndpoint

Deletes the specified EC2 Instance Connect Endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInstanceConnectEndpoint
&Version=2016-11-15
&InstanceConnectEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceConnectEndpointId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>60efb16d-ed7e-4665-ae38-7cf460bbaed1</RequestID>
</Response>
```

`400` `InvalidInstanceConnectEndpointId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteInstanceEventWindow

Deletes the specified event window.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInstanceEventWindow
&Version=2016-11-15
&InstanceEventWindowId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceEventWindowId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>a412fb18-9ffe-4cf8-b647-0e7b0307d4b1</RequestID>
</Response>
```

`400` `InvalidInstanceEventWindowId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteInternetGateway

Deletes the specified internet gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInternetGateway
&Version=2016-11-15
&InternetGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 282
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInternetGatewayId.Malformed</Code>
      <Message>The internet-gateway ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>705e2ee2-7e96-4dfd-b8f0-9cadc0579f6b</RequestID>
</Response>
```

`400` `InvalidInternetGatewayId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpam

Delete an IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpam
&Version=2016-11-15
&IpamId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>4d45b5ea-89cb-46ba-9e25-5c592cfa6e54</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamExternalResourceVerificationToken

Delete a verification token.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamExternalResourceVerificationToken
&Version=2016-11-15
&IpamExternalResourceVerificationTokenId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamExternalResourceVerificationTokenId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>92430656-9130-4cad-b606-30ccf88d77fa</RequestID>
</Response>
```

`400` `InvalidIpamExternalResourceVerificationTokenId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamInternetRegistryAssociation

Deletes an IPAM internet registry association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamInternetRegistryAssociation
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamInternetRegistryAssociationId.Malformed</Code>
      <Message>The ipam-internet-registry-association ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>10b30d95-68d9-4f46-8b67-d6abbf9094fc</RequestID>
</Response>
```

`400` `InvalidIpamInternetRegistryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamPolicy

Deletes an IPAM policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamPolicy
&Version=2016-11-15
&IpamPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>b5fb7ee3-6a09-4a14-9bf0-118cd3d490a7</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamPool

Delete an IPAM pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamPool
&Version=2016-11-15
&IpamPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>80e7f0f4-ee38-4732-ad65-5293a1948fcd</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamPrefixListResolver

Deletes an IPAM prefix list resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamPrefixListResolver
&Version=2016-11-15
&IpamPrefixListResolverId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 299
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPrefixListResolverId.NotFound</Code>
      <Message>The ipam-prefix-list-resolver ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>cec327f7-ce03-4dd0-a647-d9c90b3891c6</RequestID>
</Response>
```

`400` `InvalidIpamPrefixListResolverId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIpamPrefixListResolverTarget

Deletes an IPAM prefix list resolver target.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamPrefixListResolverTarget
&Version=2016-11-15
&IpamPrefixListResolverTargetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 312
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPrefixListResolverTargetId.NotFound</Code>
      <Message>The ipam-prefix-list-resolver-target ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e7b85aa7-4f45-4005-be8f-838781c6b83f</RequestID>
</Response>
```

`400` `InvalidIpamPrefixListResolverTargetId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIpamResourceDiscovery

Deletes an IPAM resource discovery.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamResourceDiscovery
&Version=2016-11-15
&IpamResourceDiscoveryId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>885e8b95-910d-4051-af87-2a2adfffda47</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamRoutingPolicyRegistration

Deletes a routing policy registration for a specified CIDR prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamRoutingPolicyRegistration
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
&Cidr=example
&ClientToken=24b7ec78-59a6-4e8f-a156-6e17bfccd420
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamInternetRegistryAssociationId.Malformed</Code>
      <Message>The ipam-internet-registry-association ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>be17baff-21fa-47b1-b0d6-6519e07b0afa</RequestID>
</Response>
```

`400` `InvalidIpamInternetRegistryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteIpamScope

Delete the scope for an IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIpamScope
&Version=2016-11-15
&IpamScopeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamScopeId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>cd308b31-b3b9-489d-af6b-4435de103773</RequestID>
</Response>
```

`400` `InvalidIpamScopeId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteKeyPair

Deletes the specified key pair, by removing the public key from Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteKeyPair
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter keyName or keyPairId</Message>
    </Error>
  </Errors>
  <RequestID>e6fa5ab0-de13-4486-a4f9-d9dd181f3ac6</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DeleteLaunchTemplate

Deletes a launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchTemplate
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 306
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter LaunchTemplateId or the parameter LaunchTemplateName</Message>
    </Error>
  </Errors>
  <RequestID>aa01bc06-6147-4c52-a8f3-cacc390d5ccc</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DeleteLaunchTemplateVersions

Deletes one or more versions of a launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchTemplateVersions
&Version=2016-11-15
&LaunchTemplateVersion.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 329
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid launch template version: either &apos;$Default&apos;, &apos;$Latest&apos;, or a numeric version are allowed.</Message>
    </Error>
  </Errors>
  <RequestID>df0f8ff9-e804-402b-9ef8-a4d40ed772d8</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteLocalGatewayRoute

Deletes the specified route from the specified local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayRoute
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>902ebe35-7da8-4bef-ad60-a873be20da5c</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteLocalGatewayRouteTable

Deletes a local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayRouteTable
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c9e38ad2-284e-4fe7-8552-94d402f13c77</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteLocalGatewayRouteTableVirtualInterfaceGroupAssociation

Deletes a local gateway route table virtual interface group association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayRouteTableVirtualInterfaceGroupAssociation
&Version=2016-11-15
&LocalGatewayRouteTableVirtualInterfaceGroupAssociationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 327
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DeleteLocalGatewayRouteTableVirtualInterfaceGroupAssociation is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>293ffaa7-fd73-4c75-ab8e-27d2d48c8c8e</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteLocalGatewayRouteTableVpcAssociation

Deletes the specified association between a VPC and local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayRouteTableVpcAssociation
&Version=2016-11-15
&LocalGatewayRouteTableVpcAssociationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 309
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DeleteLocalGatewayRouteTableVpcAssociation is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>fa6b7b53-6835-45ca-b180-709e57663c36</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteLocalGatewayVirtualInterface

Deletes the specified local gateway virtual interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayVirtualInterface
&Version=2016-11-15
&LocalGatewayVirtualInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 310
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayVirtualInterfaceID.Malformed</Code>
      <Message>The local-gateway-virtual-interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>99544477-3206-4578-b6a7-21eac54e04d4</RequestID>
</Response>
```

`400` `InvalidLocalGatewayVirtualInterfaceID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteLocalGatewayVirtualInterfaceGroup

Delete the specified local gateway interface group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLocalGatewayVirtualInterfaceGroup
&Version=2016-11-15
&LocalGatewayVirtualInterfaceGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 321
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayVirtualInterfaceGroupID.Malformed</Code>
      <Message>The local-gateway-virtual-interface-group ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>532addc3-bb1e-4b9a-80f8-9c0dc1e347d2</RequestID>
</Response>
```

`400` `InvalidLocalGatewayVirtualInterfaceGroupID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteManagedPrefixList

Deletes the specified managed prefix list.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteManagedPrefixList
&Version=2016-11-15
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>015aad93-c3b0-4999-986f-ba91e516797e</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteNatGateway

Deletes the specified NAT gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNatGateway
&Version=2016-11-15
&NatGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 238
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NatGatewayMalformed</Code>
      <Message>Invalid Nat Gateway example</Message>
    </Error>
  </Errors>
  <RequestID>f2cd068e-240c-48e1-9c93-340f540da306</RequestID>
</Response>
```

`400` `NatGatewayMalformed`: the placeholder values failed the operation's input validation.

### DeleteNetworkAcl

Deletes the specified network ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkAcl
&Version=2016-11-15
&NetworkAclId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkAclID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>3ff7fb73-f85f-4ab2-bd79-cd82bb681ac1</RequestID>
</Response>
```

`400` `InvalidNetworkAclID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteNetworkAclEntry

Deletes the specified ingress or egress entry (rule) from the specified network ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=example
&RuleNumber=1
&Egress=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkAclID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>e4b0c276-5414-44da-8427-c9da318d05e3</RequestID>
</Response>
```

`400` `InvalidNetworkAclID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteNetworkInsightsAccessScope

Deletes the specified Network Access Scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsAccessScope
&Version=2016-11-15
&NetworkInsightsAccessScopeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAccessScopeId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>4b8c6205-e062-41e3-bb57-667fd5b29efc</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteNetworkInsightsAccessScopeAnalysis

Deletes the specified Network Access Scope analysis.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsAccessScopeAnalysis
&Version=2016-11-15
&NetworkInsightsAccessScopeAnalysisId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAccessScopeAnalysisId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>20a28e42-144e-4191-9a32-14ab789899b9</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteNetworkInsightsAnalysis

Deletes the specified network insights analysis.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsAnalysisId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAnalysisId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>563e5143-0f9b-4fc2-a797-9f4270e7f7f0</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteNetworkInsightsPath

Deletes the specified path.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsPath
&Version=2016-11-15
&NetworkInsightsPathId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsPathId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>b298f12c-f82f-448c-acc3-8e5a8ce7cdc2</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteNetworkInterface

Deletes the specified network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInterface
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>d65cd27f-23eb-44ee-8502-c4c47357d592</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteNetworkInterfacePermission

Deletes a permission for a network interface.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInterfacePermission
&Version=2016-11-15
&NetworkInterfacePermissionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfacePermissionID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>8e2739a9-cefb-4dc1-90cf-b39e706d834c</RequestID>
</Response>
```

`400` `InvalidNetworkInterfacePermissionID.Malformed`: the placeholder values failed the operation's input validation.

### DeletePlacementGroup

Deletes the specified placement group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlacementGroup
&Version=2016-11-15
&GroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPlacementGroup.Unknown</Code>
      <Message>The placement group &apos;example&apos; is unknown.</Message>
    </Error>
  </Errors>
  <RequestID>1910c74e-770d-429e-8b45-ac524ec89dd3</RequestID>
</Response>
```

`400` `InvalidPlacementGroup.Unknown`.

### DeletePublicIpv4Pool

Delete a public IPv4 pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePublicIpv4Pool
&Version=2016-11-15
&PoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPublicIpv4Pool.NotFound</Code>
      <Message>The pool ID &apos;example&apos; does not exist.</Message>
    </Error>
  </Errors>
  <RequestID>93e22696-bc73-4832-b9bc-c53a02f52fbc</RequestID>
</Response>
```

`400` `InvalidPublicIpv4Pool.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteQueuedReservedInstances

Deletes the queued purchases for the specified Reserved Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteQueuedReservedInstances
&Version=2016-11-15
&ReservedInstancesId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 305
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for reservedInstancesId. A Reserved Instances ID is a UUID</Message>
    </Error>
  </Errors>
  <RequestID>35164d3d-6631-4c03-9192-a0ad388bc78e</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteRoute

Deletes the specified route from the specified route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 327
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter destinationCidrBlock, destinationIpv6CidrBlock or destinationPrefixListId</Message>
    </Error>
  </Errors>
  <RequestID>49e34131-81ea-450e-a732-a0076d843d91</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DeleteRouteServer

Deletes the specified route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteServer
&Version=2016-11-15
&RouteServerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>33f88438-b644-43a3-adfd-3b22a7ec600f</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteRouteServerEndpoint

Deletes the specified route server endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteServerEndpoint
&Version=2016-11-15
&RouteServerEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerEndpointId.NotFound</Code>
      <Message>The route-server-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a2805bc8-dac1-4d65-bade-3fb6f9b204fe</RequestID>
</Response>
```

`400` `InvalidRouteServerEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRouteServerPeer

Deletes the specified BGP peer from a route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteServerPeer
&Version=2016-11-15
&RouteServerPeerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerPeerId.NotFound</Code>
      <Message>The route-server-peer ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>716edc0d-057d-4103-8784-4469e95a3601</RequestID>
</Response>
```

`400` `InvalidRouteServerPeerId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRouteTable

Deletes the specified route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableID.NotFound</Code>
      <Message>The routeTable ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a140a3ba-39e9-4979-a1d1-bf9e68900a82</RequestID>
</Response>
```

`400` `InvalidRouteTableID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSecondaryNetwork

Deletes a secondary network.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecondaryNetwork
&Version=2016-11-15
&ClientToken=0cecf137-08e1-4caa-8fe5-dd3d2e68b7ff
&SecondaryNetworkId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSecondaryNetworkId.Malformed</Code>
      <Message>The secondary-network ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>011b95ec-eb66-4ff0-a5ca-18d89a962a40</RequestID>
</Response>
```

`400` `InvalidSecondaryNetworkId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteSecondarySubnet

Deletes a secondary subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecondarySubnet
&Version=2016-11-15
&ClientToken=85ca307e-dc62-4dd6-b401-356ff57d678c
&SecondarySubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 282
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSecondarySubnetId.Malformed</Code>
      <Message>The secondary-subnet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>ceb9fa0a-7040-40c5-825e-3145345a59e5</RequestID>
</Response>
```

`400` `InvalidSecondarySubnetId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteSecurityGroup

Deletes a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter GroupId or GroupName</Message>
    </Error>
  </Errors>
  <RequestID>010725d0-852e-40ed-998c-6aa0e3438094</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#11-deletesecuritygroup) for a successful call.

### DeleteSnapshot

Deletes the specified snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSnapshot
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSnapshotID.Malformed</Code>
      <Message>Value (example) for snapshot ID is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>f53a93c2-ed02-4f1a-9f11-3f0d4c1433f0</RequestID>
</Response>
```

`400` `InvalidSnapshotID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteSpotDatafeedSubscription

Deletes the data feed for Spot Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSpotDatafeedSubscription
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:18 GMT

<DeleteSpotDatafeedSubscriptionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>79b91bc4-637b-4025-bf24-44cd456317c5</requestId>
</DeleteSpotDatafeedSubscriptionResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteSubnet

Deletes the specified subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.NotFound</Code>
      <Message>The subnet ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a3eea09a-cbd4-4811-839c-5ae270e53514</RequestID>
</Response>
```

`400` `InvalidSubnetID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-deletesubnet) for a successful call.

### DeleteSubnetCidrReservation

Deletes a subnet CIDR reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnetCidrReservation
&Version=2016-11-15
&SubnetCidrReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 296
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetCidrReservationID.NotFound</Code>
      <Message>The subnet-cidr-reservation ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>31762f42-5d0d-410a-bae9-57150e367f43</RequestID>
</Response>
```

`400` `InvalidSubnetCidrReservationID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTags

Deletes the specified set of tags from the specified set of resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTags
&Version=2016-11-15
&ResourceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 240
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidID</Code>
      <Message>The ID &apos;example&apos; is not valid</Message>
    </Error>
  </Errors>
  <RequestID>9b4e607f-a260-4189-addc-1706e7dad0ed</RequestID>
</Response>
```

`400` `InvalidID`.

### DeleteTrafficMirrorFilter

Deletes the specified Traffic Mirror filter.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrafficMirrorFilter
&Version=2016-11-15
&TrafficMirrorFilterId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorFilterId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>5753b533-bcaf-4e8c-874b-2c45b5d9d2c7</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorFilterId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTrafficMirrorFilterRule

Deletes the specified Traffic Mirror rule.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrafficMirrorFilterRule
&Version=2016-11-15
&TrafficMirrorFilterRuleId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 255
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorFilterRuleId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>d60e987f-73fb-4dc8-b9f3-8c9d625a0a58</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorFilterRuleId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTrafficMirrorSession

Deletes the specified Traffic Mirror session.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrafficMirrorSession
&Version=2016-11-15
&TrafficMirrorSessionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorSessionId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a24d3b1f-b124-4c20-92c4-f58c97145050</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorSessionId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTrafficMirrorTarget

Deletes the specified Traffic Mirror target.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrafficMirrorTarget
&Version=2016-11-15
&TrafficMirrorTargetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorTargetId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>1ec8cd60-0dea-4a95-a2f7-dd3a73dc582f</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorTargetId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTransitGateway

Deletes the specified transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGateway
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>f774c376-42e9-4779-8ee9-884c22059d2d</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayClientVpnAttachment

Deletes a Transit Gateway attachment for a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayClientVpnAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 306
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DeleteTransitGatewayClientVpnAttachment is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>4f93c81a-46eb-4162-923d-e3524c64666e</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteTransitGatewayConnect

Deletes the specified Connect attachment.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayConnect
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>fc4e6335-d8ef-4544-86ff-b0b3a0eb6e11</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayConnectPeer

Deletes the specified Connect peer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayConnectPeer
&Version=2016-11-15
&TransitGatewayConnectPeerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayConnectPeerID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>ac9087de-0912-4215-9b2c-23c16902adcf</RequestID>
</Response>
```

`400` `InvalidTransitGatewayConnectPeerID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayMeteringPolicy

Deletes a transit gateway metering policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayMeteringPolicy
&Version=2016-11-15
&TransitGatewayMeteringPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMeteringPolicyIdMalformedException</Code>
      <Message>The transit-gateway-metering-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6a86b1c2-8180-4556-aa4b-118e096acc57</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMeteringPolicyIdMalformedException`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayMeteringPolicyEntry

Deletes an entry from a transit gateway metering policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayMeteringPolicyEntry
&Version=2016-11-15
&TransitGatewayMeteringPolicyId=example
&PolicyRuleNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMeteringPolicyIdMalformedException</Code>
      <Message>The transit-gateway-metering-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f9bd315b-1873-4fc0-9f7d-bf763cde1efd</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMeteringPolicyIdMalformedException`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayMulticastDomain

Deletes the specified transit gateway multicast domain.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayMulticastDomain
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>970e2b3d-cd1d-4757-b0f6-cfa2e0f18cdd</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayPeeringAttachment

Deletes a transit gateway peering attachment.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayPeeringAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>5ef9a6a2-f3e3-457f-a004-8a64223b6977</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayPolicyTable

Deletes the specified transit gateway policy table.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayPolicyTable
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>19a22486-bf40-43f1-9db7-6eef5cefe528</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayPolicyTableEntry

Deletes the specified transit gateway policy table entry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayPolicyTableEntry
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
&PolicyRuleNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>14600c39-178d-4680-8951-7648ea17fe12</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayPrefixListReference

Deletes a reference (route) to a prefix list in a specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayPrefixListReference
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>59f69263-7ed8-4493-8cd3-131e0906db8c</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayRoute

Deletes the specified route from the specified transit gateway route table.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRoute
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&DestinationCidrBlock=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for destinationCidrBlock. A destination is a CIDR block</Message>
    </Error>
  </Errors>
  <RequestID>dfb88cb4-c545-4d66-b331-8dbc3ccdb568</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayRouteTable

Deletes the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>41da3208-c546-4119-92d3-6a966c31e205</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayRouteTableAnnouncement

Advertises to the transit gateway that a transit gateway route table is deleted.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRouteTableAnnouncement
&Version=2016-11-15
&TransitGatewayRouteTableAnnouncementId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayRouteTableAnnouncementId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>5330b40e-aaa0-4d27-a0b0-05b8fe74cae2</RequestID>
</Response>
```

`400` `InvalidTransitGatewayRouteTableAnnouncementId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteTransitGatewayVpcAttachment

Deletes the specified VPC attachment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>89767062-5869-4cc2-8a88-f87f9f48a5fb</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteVerifiedAccessEndpoint

Delete an Amazon Web Services Verified Access endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVerifiedAccessEndpoint
&Version=2016-11-15
&VerifiedAccessEndpointId=example
&ClientToken=d46f766f-2902-4438-b496-b2559a38750c
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessEndpointId.NotFound</Code>
      <Message>The verified-access-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>8c528e5b-eee3-412f-8462-72f692b20b87</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVerifiedAccessGroup

Delete an Amazon Web Services Verified Access group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVerifiedAccessGroup
&Version=2016-11-15
&VerifiedAccessGroupId=example
&ClientToken=902a4413-6bd3-4a67-8bd4-dd37fde10943
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessGroupId.NotFound</Code>
      <Message>The verified-access-group ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>09d96d34-9e78-4f4b-b7a2-356805cb73d9</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessGroupId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVerifiedAccessInstance

Delete an Amazon Web Services Verified Access instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVerifiedAccessInstance
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&ClientToken=700dd373-c29b-4723-8819-c04a1490101e
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>4fcc51b9-ec38-4f8d-83e6-14ccf2672869</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVerifiedAccessTrustProvider

Delete an Amazon Web Services Verified Access trust provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVerifiedAccessTrustProvider
&Version=2016-11-15
&VerifiedAccessTrustProviderId=example
&ClientToken=9f743196-689f-4c1b-af52-b2e844b65087
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 287
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessTrustProviderId.NotFound</Code>
      <Message>VerifiedAccessTrustProvider example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>0d6fbeb1-f33a-4b32-a751-002db75d41a8</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessTrustProviderId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVolume

Deletes the specified EBS volume.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVolume
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>The volume ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>90ea042e-cf7c-4bb3-9d63-a00cec5e8b3d</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteVpc

Deletes the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>093241af-df8e-4135-9ab4-a90ab3970832</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#12-deletevpc) for a successful call.

### DeleteVpcBlockPublicAccessExclusion

Delete a VPC Block Public Access (BPA) exclusion.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcBlockPublicAccessExclusion
&Version=2016-11-15
&ExclusionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 314
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcBlockPublicAccessExclusionId.NotFound</Code>
      <Message>The vpc-block-public-access-exclusion ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>075e6d70-a3ac-490e-90f5-a6b5b539b8b0</RequestID>
</Response>
```

`400` `InvalidVpcBlockPublicAccessExclusionId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVpcEncryptionControl

Deletes a VPC Encryption Control configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEncryptionControl
&Version=2016-11-15
&VpcEncryptionControlId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEncryptionControlId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>a71bf67f-78ad-4818-8381-8be297dee784</RequestID>
</Response>
```

`400` `InvalidVpcEncryptionControlId.Malformed`: the placeholder values failed the operation's input validation.

### DeleteVpcEndpointConnectionNotifications

Deletes the specified VPC endpoint connection notifications.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpointConnectionNotifications
&Version=2016-11-15
&ConnectionNotificationId.1=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DeleteVpcEndpointConnectionNotifications is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>47963a55-3239-4726-8080-649d00902978</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteVpcEndpointServiceConfigurations

Deletes the specified VPC endpoint service configurations.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpointServiceConfigurations
&Version=2016-11-15
&ServiceId.1=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 441
date: Thu, 31 Dec 2026 20:14:18 GMT

<DeleteVpcEndpointServiceConfigurationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <error>
        <code>InvalidVpcEndpointServiceId.Malformed</code>
        <message>Invalid id: &quot;example&quot;</message>
      </error>
      <resourceId>example</resourceId>
    </item>
  </unsuccessful>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteVpcEndpoints

Deletes the specified VPC endpoints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 409
date: Thu, 31 Dec 2026 20:14:18 GMT

<DeleteVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <error>
        <code>InvalidVpcEndpoint.NotFound</code>
        <message>user 000000000000 does not own a resource example</message>
      </error>
      <resourceId>example</resourceId>
    </item>
  </unsuccessful>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteVpcPeeringConnection

Deletes a VPC peering connection.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcPeeringConnection
&Version=2016-11-15
&VpcPeeringConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcPeeringConnectionID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>fe10d468-3d04-47e8-acfa-536bb10eac22</RequestID>
</Response>
```

`400` `InvalidVpcPeeringConnectionID.Malformed`: the placeholder values failed the operation's input validation.

### DeleteVpnConcentrator

Deletes the specified VPN concentrator.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnConcentrator
&Version=2016-11-15
&VpnConcentratorId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 283
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConcentratorID.NotFound</Code>
      <Message>The vpn-concentrator ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>9c1a6d15-1f92-49c5-ac98-c8519a8808ad</RequestID>
</Response>
```

`400` `InvalidVpnConcentratorID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVpnConnection

Deletes the specified VPN connection.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnConnection
&Version=2016-11-15
&VpnConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionID.NotFound</Code>
      <Message>The vpnConnection ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>ae3ad090-57ab-4315-84a7-b22201a5d561</RequestID>
</Response>
```

`400` `InvalidVpnConnectionID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVpnConnectionRoute

Deletes the specified static route associated with a VPN connection between an existing virtual private gateway and a VPN customer gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnConnectionRoute
&Version=2016-11-15
&DestinationCidrBlock=example
&VpnConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter destinationCidrBlock is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>918f9f86-2e5e-4cb0-8bd9-100826ce20c6</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteVpnGateway

Deletes the specified virtual private gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnGateway
&Version=2016-11-15
&VpnGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnGatewayID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>e67feae6-c2db-424a-adbc-d060dd93a4a0</RequestID>
</Response>
```

`400` `InvalidVpnGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### DeprovisionByoipCidr

Releases the specified address range that you provisioned for use with your Amazon Web Services resources through bring your own IP addresses (BYOIP) and deletes the corresponding address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeprovisionByoipCidr
&Version=2016-11-15
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The CIDR (example) is not valid.</Message>
    </Error>
  </Errors>
  <RequestID>6f05ce30-f944-4dd6-b347-005b70cfdffe</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeprovisionIpamByoasn

Deprovisions your Autonomous System Number (ASN) from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeprovisionIpamByoasn
&Version=2016-11-15
&IpamId=example
&Asn=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>ad962bb6-e4ae-4d02-bb69-b5728aae3856</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### DeprovisionIpamPoolCidr

Deprovision a CIDR provisioned from an IPAM pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeprovisionIpamPoolCidr
&Version=2016-11-15
&IpamPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>15560640-fbbb-47a6-8f0f-1b6ed83c9159</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### DeprovisionPublicIpv4PoolCidr

Deprovision a CIDR from a public IPv4 pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeprovisionPublicIpv4PoolCidr
&Version=2016-11-15
&PoolId=example
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 296
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter cidr is invalid. This is not a valid IPv4 CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>e7e37179-47b4-4a0e-89dc-1cc38cd9cba7</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeregisterImage

Deregisters the specified AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterImage
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>1c659f18-1f11-4202-810b-9b9831f26d55</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DeregisterInstanceEventNotificationAttributes

Deregisters tag keys to prevent tags that have the specified tag keys from being included in scheduled event notifications for resources in the Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterInstanceEventNotificationAttributes
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the InstanceTagAttribute parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>b8d8e84b-fab3-44b0-8c56-637341b49c37</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DeregisterTransitGatewayMulticastGroupMembers

Deregisters the specified members (network interfaces) from the transit gateway multicast group.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterTransitGatewayMulticastGroupMembers
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter TransitGatewayMulticastDomainId</Message>
    </Error>
  </Errors>
  <RequestID>5bc490e9-1311-4969-b8ca-0194309d51aa</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DeregisterTransitGatewayMulticastGroupSources

Deregisters the specified sources (network interfaces) from the transit gateway multicast group.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterTransitGatewayMulticastGroupSources
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter TransitGatewayMulticastDomainId</Message>
    </Error>
  </Errors>
  <RequestID>ac468057-3bdd-479e-9f57-63be4c2e47c8</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeAccountAttributes

Describes attributes of your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountAttributes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1187
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAccountAttributesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <accountAttributeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <attributeName>default-vpc</attributeName>
      <attributeValueSet>
        <item>
          <attributeValue>vpc-0000002cf1a8dcdaf</attributeValue>
        </item>
      </attributeValueSet>
    </item>
… (43 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAccountVpcEncryptionControl

Describes the account-level VPC Encryption Control configuration for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountVpcEncryptionControl
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 826
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAccountVpcEncryptionControlResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <accountVpcEncryptionControl xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>default-state</state>
    <mode>unmanaged</mode>
    <exclusions>
      <internetGateway>disabled</internetGateway>
      <egressOnlyInternetGateway>disabled</egressOnlyInternetGateway>
      <natGateway>disabled</natGateway>
      <virtualPrivateGateway>disabled</virtualPrivateGateway>
      <vpcPeering>disabled</vpcPeering>
… (10 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAddressTransfers

Describes an Elastic IP address transfer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAddressTransfers
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAddressTransfersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <addressTransferSet></addressTransferSet>
  <requestId>34ffed8f-1157-4efb-a6ac-eece9750fd71</requestId>
</DescribeAddressTransfersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAddresses

Describes the specified Elastic IP addresses or all of your Elastic IP addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAddresses
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 444
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAddressesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <addressesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <allocationId>eipalloc-0000002cf33ba84f9</allocationId>
      <domain>vpc</domain>
      <publicIpv4Pool>amazon</publicIpv4Pool>
      <networkBorderGroup>us-east-1</networkBorderGroup>
      <publicIp>3.0.0.3</publicIp>
    </item>
  </addressesSet>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAddressesAttribute

Describes the attributes of the specified Elastic IP addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAddressesAttribute
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 205
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAddressesAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <addressSet></addressSet>
  <requestId>229efd89-b1ef-4545-8703-0397eb2018b6</requestId>
</DescribeAddressesAttributeResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAggregateIdFormat

Describes the longer ID format settings for all resource types in a specific Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAggregateIdFormat
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4108
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAggregateIdFormatResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <useLongIdsAggregated>true</useLongIdsAggregated>
  <statusSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <deadline>2018-08-13T00:00:00.000Z</deadline>
      <resource>bundle</resource>
      <useLongIds>true</useLongIds>
    </item>
    <item>
      <deadline>2018-08-13T00:00:00.000Z</deadline>
… (151 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApplicationStatus

Describes the aggregated application health status for the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplicationStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1295
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeApplicationStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <applicationStatusesResponseType xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <instanceSet>
      <item>
        <instanceId>i-01ee634e8350c7614</instanceId>
        <availabilityZone>us-east-1a</availabilityZone>
        <availabilityZoneId>use1-az1</availabilityZoneId>
        <applicationStatus>
          <status>not-applicable</status>
          <statusTimeStamp>2026-12-31T20:13:52.991Z</statusTimeStamp>
… (34 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApplicationStatusCheckAssociations

Describes the associations for one or more application status checks.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplicationStatusCheckAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeApplicationStatusCheckAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationSet></associationSet>
  <tagSet></tagSet>
  <requestId>16604dd4-6b39-44d8-9760-6ba73abce401</requestId>
</DescribeApplicationStatusCheckAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApplicationStatusChecks

Describes application status checks, including configuration details such as protocol, port, path, thresholds, and associations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplicationStatusChecks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 944
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeApplicationStatusChecksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <applicationStatusCheckSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <applicationStatusCheckId>asc-01a09d51c78a48b72</applicationStatusCheckId>
      <aggregation>included</aggregation>
      <healthCheckPathSet></healthCheckPathSet>
      <protocol>http</protocol>
      <port>1</port>
      <path>/</path>
      <deviceIndex>0</deviceIndex>
… (15 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAvailabilityZones

Describes the Availability Zones, Local Zones, and Wavelength Zones that are available to you.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAvailabilityZones
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 3469
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAvailabilityZonesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <availabilityZoneInfo>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <optInStatus>opt-in-not-required</optInStatus>
      <messageSet></messageSet>
      <regionName>us-east-1</regionName>
      <zoneName>us-east-1a</zoneName>
      <zoneId>use1-az1</zoneId>
      <groupName>us-east-1-zg-1</groupName>
      <networkBorderGroup>us-east-1</networkBorderGroup>
… (127 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAwsNetworkPerformanceMetricSubscriptions

Describes the current Infrastructure Performance metric subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAwsNetworkPerformanceMetricSubscriptions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeAwsNetworkPerformanceMetricSubscriptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subscriptionSet></subscriptionSet>
  <requestId>c45418e7-5311-4c69-b547-5eb007567533</requestId>
</DescribeAwsNetworkPerformanceMetricSubscriptionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeBundleTasks

Describes the specified bundle tasks or all of your bundle tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeBundleTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 215
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeBundleTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <bundleInstanceTasksSet></bundleInstanceTasksSet>
  <requestId>5db83923-c42e-4b1a-97d7-2fba7fa2b4c0</requestId>
</DescribeBundleTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeByoipCidrs

Describes the IP address ranges that were provisioned for use with Amazon Web Services resources through through bring your own IP addresses (BYOIP).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeByoipCidrs
&Version=2016-11-15
&MaxResults=1
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeByoipCidrsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <byoipCidrSet></byoipCidrSet>
  <requestId>b3c172fc-7333-4bdc-9118-9d7c62f7a764</requestId>
</DescribeByoipCidrsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityBlockExtensionHistory

Describes the events for the specified Capacity Block extension during the specified time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityBlockExtensionHistory
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 304
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DescribeCapacityBlockExtensionHistory is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>c3d682ac-c751-4046-a76d-31060cec4401</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeCapacityBlockExtensionOfferings

Describes Capacity Block extension offerings available for purchase in the Amazon Web Services Region that you're currently using.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityBlockExtensionOfferings
&Version=2016-11-15
&CapacityBlockExtensionDurationHours=1
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>18c952cd-9432-472d-bf9c-1a085789d163</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeCapacityBlockOfferings

Describes Capacity Block offerings available for purchase in the Amazon Web Services Region that you're currently using.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityBlockOfferings
&Version=2016-11-15
&CapacityDurationHours=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 342
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>CapacityDurationHours must be a multiple of 24 up to 336 hours (14 days), or a multiple of 168 up to 4368 hours (182 days); got 1</Message>
    </Error>
  </Errors>
  <RequestID>2d1da85f-8cf7-4f70-b262-54a530d3b67e</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeCapacityBlockStatus

Describes the availability of capacity for the specified Capacity blocks, or all of your Capacity Blocks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityBlockStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 231
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityBlockStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityBlockStatusSet></capacityBlockStatusSet>
  <requestId>caa1d6e3-b796-44be-87f3-cdc3feee5aa7</requestId>
</DescribeCapacityBlockStatusResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityBlocks

Describes details about Capacity Blocks in the Amazon Web Services Region that you're currently using.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityBlocks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityBlocksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityBlockSet></capacityBlockSet>
  <requestId>7a42380f-3b78-4b84-b3b8-4da8b3720b51</requestId>
</DescribeCapacityBlocksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityManagerDataExports

Describes one or more Capacity Manager data export configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityManagerDataExports
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityManagerDataExportsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityManagerDataExportSet></capacityManagerDataExportSet>
  <requestId>8e6be1bc-11c0-4c92-9072-b953c7619a77</requestId>
</DescribeCapacityManagerDataExportsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservationBillingRequests

Describes a request to assign the billing of the unused capacity of a Capacity Reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservationBillingRequests
&Version=2016-11-15
&Role=odcr-owner
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityReservationBillingRequestsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityReservationBillingRequestSet></capacityReservationBillingRequestSet>
  <requestId>9d802b80-87b4-448a-8734-450670bcbc94</requestId>
</DescribeCapacityReservationBillingRequestsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservationCancellationQuotes

Describes one or more Capacity Reservation cancellation quotes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservationCancellationQuotes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 301
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityReservationCancellationQuotesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityReservationCancellationQuoteSet></capacityReservationCancellationQuoteSet>
  <requestId>de27e347-767e-4a77-8837-95c3585f487f</requestId>
</DescribeCapacityReservationCancellationQuotesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservationDateChangeQuotes

Describes one or more Capacity Reservation date change quotes that you generated by using the CreateCapacityReservationDateChangeQuote operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservationDateChangeQuotes
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 310
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DescribeCapacityReservationDateChangeQuotes is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>d4998f94-d29f-4165-9132-08a74bc9cb52</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeCapacityReservationFleets

Describes one or more Capacity Reservation Fleets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservationFleets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityReservationFleetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityReservationFleetSet></capacityReservationFleetSet>
  <requestId>a534640b-d41d-4732-87c2-af06e7f25b04</requestId>
</DescribeCapacityReservationFleetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservationTopology

Describes a tree-based hierarchy that represents the physical host placement of your pending or active Capacity Reservations within an Availability Zone or Local Zone.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservationTopology
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityReservationTopologyResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityReservationSet></capacityReservationSet>
  <requestId>ecb8ca3f-488a-4f8f-839a-22e9b1dfd80b</requestId>
</DescribeCapacityReservationTopologyResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservations

Describes one or more of your Capacity Reservations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCapacityReservationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityReservationSet></capacityReservationSet>
  <requestId>2ae80690-506c-4cc1-99c7-1de1f9f76b67</requestId>
</DescribeCapacityReservationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCarrierGateways

Describes one or more of your carrier gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCarrierGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 213
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCarrierGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <carrierGatewaySet></carrierGatewaySet>
  <requestId>462abd4b-239c-47b0-80a9-d31674f35a52</requestId>
</DescribeCarrierGatewaysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeClassicLinkInstances

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClassicLinkInstances
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 213
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeClassicLinkInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instancesSet></instancesSet>
  <requestId>78072ea8-bedc-42ea-ac83-c31f69cc66fd</requestId>
</DescribeClassicLinkInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeClientVpnAuthorizationRules

Describes the authorization rules for a specified Client VPN endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClientVpnAuthorizationRules
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>13f7fd83-9b7e-4fbc-ac92-ad23c1a6f6de</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeClientVpnConnections

Describes active client connections and connections that have been terminated within the last 60 minutes for the specified Client VPN endpoint.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClientVpnConnections
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>767e4436-7426-403d-94f6-bdefc79a7fd9</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeClientVpnEndpoints

Describes one or more Client VPN endpoints in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClientVpnEndpoints
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 219
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeClientVpnEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <clientVpnEndpoint></clientVpnEndpoint>
  <requestId>93359400-2d82-4f50-858e-0e6ba6400097</requestId>
</DescribeClientVpnEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeClientVpnRoutes

Describes the routes for the specified Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClientVpnRoutes
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e8eaac95-419f-48dc-aeaa-96dcce138ebf</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeClientVpnTargetNetworks

Describes the target networks associated with the specified Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeClientVpnTargetNetworks
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e9e498a5-9577-4dfd-8999-2bfc9aa59c98</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCoipPools

Describes the specified customer-owned address pools or all of your customer-owned address pools.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCoipPools
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCoipPoolsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <coipPoolSet></coipPoolSet>
  <requestId>412ce3c1-fb71-464f-8fb5-4bf4ae6538df</requestId>
</DescribeCoipPoolsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeConversionTasks

Describes the specified conversion tasks or all your conversion tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeConversionTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeConversionTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <conversionTasks></conversionTasks>
  <requestId>6d3acb82-03f5-421d-ac3b-9ae5f0ddd11f</requestId>
</DescribeConversionTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCustomerGateways

Describes one or more of your VPN customer gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCustomerGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 467
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeCustomerGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <customerGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <tagSet></tagSet>
      <customerGatewayId>cgw-0000002cf33cb9c26</customerGatewayId>
      <state>available</state>
      <type>ipsec.1</type>
      <bgpAsn>65000</bgpAsn>
      <certificatePinning>false</certificatePinning>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeclarativePoliciesReports

Describes the metadata of an account status report, including the status of the report.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDeclarativePoliciesReports
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 219
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeDeclarativePoliciesReportsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reportSet></reportSet>
  <requestId>8f62c6e9-c880-4a0c-bf43-9138311883ae</requestId>
</DescribeDeclarativePoliciesReportsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDhcpOptions

Describes your DHCP option sets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDhcpOptions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 627
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <dhcpOptionsSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <tagSet></tagSet>
      <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
      <dhcpConfigurationSet>
        <item>
          <key>domain-name</key>
          <valueSet>
… (19 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEgressOnlyInternetGateways

Describes your egress-only internet gateways.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEgressOnlyInternetGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeEgressOnlyInternetGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <egressOnlyInternetGatewaySet></egressOnlyInternetGatewaySet>
  <requestId>0b1273bd-aa82-4d18-ac14-2948a37cc7a1</requestId>
</DescribeEgressOnlyInternetGatewaysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeElasticGpus

Amazon Elastic Graphics reached end of life on January 8, 2024.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeElasticGpus
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>UnsupportedOperation</Code>
      <Message>The functionality you requested is not available in this region.</Message>
    </Error>
  </Errors>
  <RequestID>dbbaf31a-5ba3-4459-9138-e61d916cd867</RequestID>
</Response>
```

`400` `UnsupportedOperation`.

### DescribeExportImageTasks

Describes the specified export image tasks or all of your export image tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeExportImageTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeExportImageTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <exportImageTaskSet></exportImageTaskSet>
  <requestId>46efb1f8-a7d6-4cfa-8151-948df0f6f85c</requestId>
</DescribeExportImageTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeExportTasks

Describes the specified export instance tasks or all of your export instance tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeExportTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeExportTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <exportTaskSet></exportTaskSet>
  <requestId>6f64a71c-2308-4f5d-8d82-df7010806e47</requestId>
</DescribeExportTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFastLaunchImages

Describe details for Windows AMIs that are configured for Windows fast launch.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFastLaunchImages
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeFastLaunchImagesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <fastLaunchImageSet></fastLaunchImageSet>
  <requestId>1bf8af90-6f14-4c43-9842-0b3bbc1c03de</requestId>
</DescribeFastLaunchImagesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFastSnapshotRestores

Describes the state of fast snapshot restores for your snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFastSnapshotRestores
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeFastSnapshotRestoresResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <fastSnapshotRestoreSet></fastSnapshotRestoreSet>
  <requestId>b3477615-7184-4937-9986-d0d4d880f5da</requestId>
</DescribeFastSnapshotRestoresResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFleetHistory

Describes the events for the specified EC2 Fleet during the specified time.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFleetHistory
&Version=2016-11-15
&FleetId=example
&StartTime=2026-11-16T12%3A11%3A32Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFleetId.Malformed</Code>
      <Message>The fleet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>4ee98a91-1a2a-411f-a286-5897eea16d80</RequestID>
</Response>
```

`400` `InvalidFleetId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeFleetInstances

Describes the running instances for the specified EC2 Fleet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFleetInstances
&Version=2016-11-15
&FleetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFleetId.Malformed</Code>
      <Message>The fleet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c0d09b0c-012b-4fa6-9af9-dc2def886593</RequestID>
</Response>
```

`400` `InvalidFleetId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeFleets

Describes the specified EC2 Fleet or all of your EC2 Fleets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFleets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 177
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeFleetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <fleetSet></fleetSet>
  <requestId>ea5eefc1-d0e8-4606-97ba-bde879a9d57b</requestId>
</DescribeFleetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFlowLogs

Describes one or more flow logs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFlowLogs
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <flowLogSet></flowLogSet>
  <requestId>1aa9d8a1-3692-408a-bedb-c976d4363294</requestId>
</DescribeFlowLogsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFpgaImageAttribute

Describes the specified attribute of the specified Amazon FPGA Image (AFI).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFpgaImageAttribute
&Version=2016-11-15
&FpgaImageId=example
&Attribute=description
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFpgaImageID.Malformed</Code>
      <Message>Image ID &apos;example&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>15b0b477-bc35-4d9f-9d99-a445225737ab</RequestID>
</Response>
```

`400` `InvalidFpgaImageID.Malformed`: the placeholder values failed the operation's input validation.

### DescribeFpgaImages

Describes the Amazon FPGA Images (AFIs) available to you.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFpgaImages
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 2830
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeFpgaImagesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <fpgaImageSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <fpgaImageId>afi-0000002cf31cd2a49</fpgaImageId>
      <fpgaImageGlobalId>agfi-0000002cf31dd42a2</fpgaImageGlobalId>
      <name>cl_hello_world</name>
      <description>Amazon FPGA Developer Kit hello-world example AFI</description>
      <shellVersion>0x04261818</shellVersion>
      <pciId>
        <DeviceId>0xf000</DeviceId>
… (87 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeHostReservationOfferings

Describes the Dedicated Host reservations that are available to purchase.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeHostReservationOfferings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 117742
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeHostReservationOfferingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <nextToken>6563322d313a396234376333636166326634653766633a6d38612030303331353336303030205061727469616c557066726f6e74</nextToken>
  <offeringSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <duration>31536000</duration>
      <hourlyPrice>0.000</hourlyPrice>
      <instanceFamily>a1</instanceFamily>
      <offeringId>hro-0000005e08d4dcdaf</offeringId>
      <paymentOption>AllUpfront</paymentOption>
      <upfrontPrice>8760.000</upfrontPrice>
… (3996 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeHostReservations

Describes reservations that are associated with Dedicated Hosts in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeHostReservations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeHostReservationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <hostReservationSet></hostReservationSet>
  <requestId>3346281f-2ac1-4905-aba5-ff419ff105db</requestId>
</DescribeHostReservationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeHosts

Describes the specified Dedicated Hosts or all your Dedicated Hosts.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeHosts
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeHostsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <hostSet></hostSet>
  <requestId>56466325-0800-4be1-bd47-e8ba31e9a317</requestId>
</DescribeHostsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIamInstanceProfileAssociations

Describes your IAM instance profile associations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIamInstanceProfileAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIamInstanceProfileAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <iamInstanceProfileAssociationSet></iamInstanceProfileAssociationSet>
  <requestId>abab2610-f04a-41cf-8e14-7da78dde90ab</requestId>
</DescribeIamInstanceProfileAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIdFormat

Describes the ID format settings for your resources on a per-Region basis, for example, to view which resource types are enabled for longer IDs.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIdFormat
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4041
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIdFormatResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <statusSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <deadline>2018-08-13T00:00:00.000Z</deadline>
      <resource>bundle</resource>
      <useLongIds>true</useLongIds>
    </item>
    <item>
      <deadline>2018-08-13T00:00:00.000Z</deadline>
      <resource>conversion-task</resource>
… (150 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIdentityIdFormat

Describes the ID format settings for resources for the specified IAM user, IAM role, or root user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIdentityIdFormat
&Version=2016-11-15
&PrincipalArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTargetArn.Unknown</Code>
      <Message>Invalid TargetArn: arn:aws:ec2:us-east-1:000000000000:example/example</Message>
    </Error>
  </Errors>
  <RequestID>e2352289-be4c-4a20-88e6-d7182fe00990</RequestID>
</Response>
```

`400` `InvalidTargetArn.Unknown`.

### DescribeImageAttribute

Describes the specified attribute of the specified AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImageAttribute
&Version=2016-11-15
&Attribute=description
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c12e5a9d-61a0-40ab-bede-9dafecd34f4f</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DescribeImageReferences

Describes your Amazon Web Services resources that are referencing the specified images.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImageReferences
&Version=2016-11-15
&ImageId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>Either IncludeAllResourceTypes or ResourceTypes must be specified</Message>
    </Error>
  </Errors>
  <RequestID>b1464098-da8d-4891-a45b-b375ecfebe84</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeImageUsageReportEntries

Describes the entries in image usage reports, showing how your images are used across other Amazon Web Services accounts.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImageUsageReportEntries
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeImageUsageReportEntriesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageUsageReportEntrySet></imageUsageReportEntrySet>
  <requestId>dc8a5f1a-f0f7-4ec9-b18e-79e6da016d81</requestId>
</DescribeImageUsageReportEntriesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeImageUsageReports

Describes the configuration and status of image usage reports, filtered by report IDs or image IDs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImageUsageReports
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 221
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeImageUsageReportsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageUsageReportSet></imageUsageReportSet>
  <requestId>a69b3f33-0227-4a88-be80-b4c6c24b62a5</requestId>
</DescribeImageUsageReportsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeImages

Describes the specified images (AMIs, AKIs, and ARIs) available to you or all of the images available to you.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImages
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 564388
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeImagesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imagesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <platformDetails>Linux/UNIX</platformDetails>
      <usageOperation>RunInstances</usageOperation>
      <blockDeviceMapping>
        <item>
          <ebs>
            <deleteOnTermination>true</deleteOnTermination>
            <snapshotId>snap-0000002cf1bea2f6a</snapshotId>
… (15361 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeImportImageTasks

Displays details about an import virtual machine or import snapshot tasks that are already created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImportImageTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeImportImageTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <importImageTaskSet></importImageTaskSet>
  <requestId>9cf9e37f-5a6c-4777-b0d2-7a7c2f8571ee</requestId>
</DescribeImportImageTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeImportSnapshotTasks

Describes your import snapshot tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeImportSnapshotTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 229
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeImportSnapshotTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <importSnapshotTaskSet></importSnapshotTaskSet>
  <requestId>bd5e78f7-8bd0-4d56-802b-246e5252c011</requestId>
</DescribeImportSnapshotTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceAttribute

Describes the specified attribute of the specified instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceAttribute
&Version=2016-11-15
&InstanceId=example
&Attribute=instanceType
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter instanceId is invalid. Expected: &apos;i-...&apos;.</Message>
    </Error>
  </Errors>
  <RequestID>59bea717-c05a-4592-8923-14860eb75921</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeInstanceConnectEndpoints

Describes the specified EC2 Instance Connect Endpoints or all EC2 Instance Connect Endpoints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceConnectEndpoints
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceConnectEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceConnectEndpointSet></instanceConnectEndpointSet>
  <requestId>fda1eafc-43ab-498a-a20b-02207ffd5161</requestId>
</DescribeInstanceConnectEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceCreditSpecifications

Describes the credit option for CPU usage of the specified burstable performance instances.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceCreditSpecifications
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 495
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceCreditSpecificationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceCreditSpecificationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-01ee634e8350c7614</instanceId>
      <cpuCredits>unlimited</cpuCredits>
    </item>
    <item>
      <instanceId>i-01ee635d372a1250d</instanceId>
      <cpuCredits>unlimited</cpuCredits>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceEventNotificationAttributes

Describes the tag keys that are registered to appear in scheduled event notifications for resources in the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceEventNotificationAttributes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 404
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceEventNotificationAttributesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceTagAttribute xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <instanceTagKeySet></instanceTagKeySet>
    <includeAllTagsOfInstance>false</includeAllTagsOfInstance>
  </instanceTagAttribute>
  <requestId>de96361e-653e-4086-950f-001f17006b09</requestId>
</DescribeInstanceEventNotificationAttributesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceEventWindows

Describes the specified event windows or all event windows.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceEventWindows
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceEventWindowsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceEventWindowSet></instanceEventWindowSet>
  <requestId>527ab84e-0f52-497b-bc2d-7efbf3492afe</requestId>
</DescribeInstanceEventWindowsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceImageMetadata

Describes the AMI that was used to launch an instance, even if the AMI is deprecated, deregistered, made private (no longer public or shared with your account), or not allowed.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceImageMetadata
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1524
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceImageMetadataResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceImageMetadataSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-01ee634e8350c7614</instanceId>
      <instanceType>t3.micro</instanceType>
      <launchTime>2026-12-31T20:13:52.991Z</launchTime>
      <availabilityZone>us-east-1a</availabilityZone>
      <zoneId>use1-az1</zoneId>
      <instanceState>
        <code>48</code>
… (48 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceSqlHaHistoryStates

Describes the historical SQL Server High Availability states for Amazon EC2 instances that are enabled for Amazon EC2 High Availability for SQL Server monitoring.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceSqlHaHistoryStates
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 223
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceSqlHaHistoryStatesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceSet></instanceSet>
  <requestId>6eb0caed-12d4-449f-97d7-0dd41c32a526</requestId>
</DescribeInstanceSqlHaHistoryStatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceSqlHaStates

Describes the SQL Server High Availability states for Amazon EC2 instances that are enabled for Amazon EC2 High Availability for SQL Server monitoring.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceSqlHaStates
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceSqlHaStatesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceSet></instanceSet>
  <requestId>e9ca3370-818b-4e34-b630-7b91a2fa0072</requestId>
</DescribeInstanceSqlHaStatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceStatus

Describes the status of the specified instances or all of your instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 211
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceStatusSet></instanceStatusSet>
  <requestId>7253561f-565d-41bf-88fa-738be0c9c645</requestId>
</DescribeInstanceStatusResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceTopology

Describes a tree-based hierarchy that represents the physical host placement of your EC2 instances within an Availability Zone or Local Zone.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceTopology
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 203
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceTopologyResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceSet></instanceSet>
  <requestId>02cf5e63-1663-4f59-9100-adeb6d819386</requestId>
</DescribeInstanceTopologyResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceTypeOfferings

Lists the instance types that are offered for the specified location.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceTypeOfferings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 119072
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceTypeOfferingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceTypeOfferingSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceType>a1.2xlarge</instanceType>
      <locationType>region</locationType>
      <location>us-east-1</location>
    </item>
    <item>
      <instanceType>a1.4xlarge</instanceType>
      <locationType>region</locationType>
… (4996 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceTypes

Describes the specified instance types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceTypes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 401962
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstanceTypesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceTypeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceType>a1.2xlarge</instanceType>
      <currentGeneration>false</currentGeneration>
      <freeTierEligible>false</freeTierEligible>
      <supportedUsageClasses>
        <item>on-demand</item>
        <item>spot</item>
      </supportedUsageClasses>
… (13124 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstances

Describes the specified instances or all instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 6284
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-0000009c41b8dcdaf</reservationId>
      <ownerId>000000000000</ownerId>
      <requesterId>000000000000</requesterId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
… (192 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#6-describeinstances) for a successful call.

### DescribeInternetGateways

Describes your internet gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInternetGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 696
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeInternetGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <internetGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <attachmentSet>
        <item>
          <state>available</state>
          <vpcId>vpc-0000002cf1a8dcdaf</vpcId>
        </item>
      </attachmentSet>
      <internetGatewayId>igw-0000002cf1bddf10d</internetGatewayId>
… (14 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamByoasn

Describes your Autonomous System Numbers (ASNs), their provisioning statuses, and the BYOIP CIDRs with which they are associated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamByoasn
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 187
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamByoasnResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <byoasnSet></byoasnSet>
  <requestId>8d1bb6fc-2349-442d-a3d5-cff382608d51</requestId>
</DescribeIpamByoasnResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamExternalResourceVerificationTokens

Describe verification tokens.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamExternalResourceVerificationTokens
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 305
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamExternalResourceVerificationTokensResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamExternalResourceVerificationTokenSet></ipamExternalResourceVerificationTokenSet>
  <requestId>29eb4ada-b831-490f-942c-77f91760bee7</requestId>
</DescribeIpamExternalResourceVerificationTokensResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamInternetRegistryAssociations

Describes one or more IPAM internet registry associations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamInternetRegistryAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 281
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamInternetRegistryAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamInternetRegistryAssociationSet></ipamInternetRegistryAssociationSet>
  <requestId>710fa679-db95-4060-b60e-3a543bef345d</requestId>
</DescribeIpamInternetRegistryAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamPolicies

Describes one or more IPAM policies.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamPolicies
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 199
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamPoliciesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPolicySet></ipamPolicySet>
  <requestId>58e96241-fe06-4f2c-90c6-e4c8aeff4270</requestId>
</DescribeIpamPoliciesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamPoolAllocations

Describes IPAM pool allocations.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamPoolAllocations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 229
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamPoolAllocationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPoolAllocationSet></ipamPoolAllocationSet>
  <requestId>50b84786-2f6f-42b4-8ba2-c3eba8194db4</requestId>
</DescribeIpamPoolAllocationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamPools

Get information about your IPAM pools.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamPools
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamPoolsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPoolSet></ipamPoolSet>
  <requestId>ddb5239b-744a-4c1c-a499-fdcfb91c6eb2</requestId>
</DescribeIpamPoolsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamPrefixListResolverTargets

Describes one or more IPAM prefix list resolver Targets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamPrefixListResolverTargets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamPrefixListResolverTargetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPrefixListResolverTargetSet></ipamPrefixListResolverTargetSet>
  <requestId>3d55f7ec-1d0c-4fd3-9a07-2a0949385451</requestId>
</DescribeIpamPrefixListResolverTargetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamPrefixListResolvers

Describes one or more IPAM prefix list resolvers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamPrefixListResolvers
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamPrefixListResolversResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPrefixListResolverSet></ipamPrefixListResolverSet>
  <requestId>22bbb88d-a795-443b-89c3-c776b2548a51</requestId>
</DescribeIpamPrefixListResolversResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamResourceDiscoveries

Describes IPAM resource discoveries.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamResourceDiscoveries
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1406
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamResourceDiscoveriesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamResourceDiscoverySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <ipamResourceDiscoveryId>ipam-res-disco-0000002cf341ec1f4</ipamResourceDiscoveryId>
      <ipamResourceDiscoveryArn>arn:aws:ec2::000000000000:ipam-resource-discovery/ipam-res-disco-0000002cf341ec1f4</ipamResourceDiscoveryArn>
      <ipamResourceDiscoveryRegion>us-east-1</ipamResourceDiscoveryRegion>
      <operatingRegionSet>
        <item>
          <regionName>us-east-1</regionName>
… (25 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamResourceDiscoveryAssociations

Describes resource discovery association with an Amazon VPC IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamResourceDiscoveryAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1025
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamResourceDiscoveryAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamResourceDiscoveryAssociationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <ipamResourceDiscoveryAssociationId>ipam-res-disco-assoc-0000002cf3429eacc</ipamResourceDiscoveryAssociationId>
      <ipamResourceDiscoveryAssociationArn>arn:aws:ec2::000000000000:ipam-resource-discovery-association/ipam-res-disco-assoc-0000002cf3429eacc</ipamResourceDiscoveryAssociationArn>
      <ipamResourceDiscoveryId>ipam-res-disco-0000002cf341ec1f4</ipamResourceDiscoveryId>
      <ipamId>ipam-0000002cf33eef76c</ipamId>
      <ipamArn>arn:aws:ec2::000000000000:ipam/ipam-0000002cf33eef76c</ipamArn>
      <ipamRegion>us-east-1</ipamRegion>
… (8 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpamScopes

Get information about your IPAM scopes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpamScopes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1110
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamScopesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamScopeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <ipamScopeId>ipam-scope-0000002cf33f8d41f</ipamScopeId>
      <ipamScopeArn>arn:aws:ec2::000000000000:ipam-scope/ipam-scope-0000002cf33f8d41f</ipamScopeArn>
      <ipamArn>arn:aws:ec2::000000000000:ipam/ipam-0000002cf33eef76c</ipamArn>
      <ipamRegion>us-east-1</ipamRegion>
      <ipamScopeType>public</ipamScopeType>
      <isDefault>true</isDefault>
… (19 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpams

Get information about your IPAM pools.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpams
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1099
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpamsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <ipamId>ipam-0000002cf33eef76c</ipamId>
      <ipamArn>arn:aws:ec2::000000000000:ipam/ipam-0000002cf33eef76c</ipamArn>
      <ipamRegion>us-east-1</ipamRegion>
      <publicDefaultScopeId>ipam-scope-0000002cf33f8d41f</publicDefaultScopeId>
      <privateDefaultScopeId>ipam-scope-0000002cf340f1336</privateDefaultScopeId>
      <scopeCount>2</scopeCount>
… (17 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIpv6Pools

Describes your IPv6 address pools.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIpv6Pools
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeIpv6PoolsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6PoolSet></ipv6PoolSet>
  <requestId>f8798aa5-7884-4e66-bfa4-1d7665b5abcd</requestId>
</DescribeIpv6PoolsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeKeyPairs

Describes the specified key pairs or all of your key pairs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeKeyPairs
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 488
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeKeyPairsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <keySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <keyPairId>key-0000002cf344a3fa4</keyPairId>
      <keyType>rsa</keyType>
      <tagSet></tagSet>
      <createTime>2026-12-31T20:14:18.181Z</createTime>
      <keyName>example</keyName>
      <keyFingerprint>32:a1:ac:9f:fe:1e:7f:37:7f:30:f2:b9:b3:98:90:5f:a7:9d:0e:42</keyFingerprint>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLaunchTemplateVersions

Describes one or more versions of a specified launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLaunchTemplateVersions
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 347
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter LaunchTemplateId or the parameter LaunchTemplateName, or name the version $Latest or $Default</Message>
    </Error>
  </Errors>
  <RequestID>851c6dc6-c596-440d-af1a-8afe0f600692</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeLaunchTemplates

Describes one or more launch templates.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLaunchTemplates
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLaunchTemplatesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplates></launchTemplates>
  <requestId>62639cba-67f5-4de4-a016-5c32a59e188f</requestId>
</DescribeLaunchTemplatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGatewayRouteTableVirtualInterfaceGroupAssociations

Describes the associations between virtual interface groups and local gateway route tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGatewayRouteTableVirtualInterfaceGroupAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 373
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewayRouteTableVirtualInterfaceGroupAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewayRouteTableVirtualInterfaceGroupAssociationSet></localGatewayRouteTableVirtualInterfaceGroupAssociationSet>
  <requestId>c1c3a1d0-3aea-4d82-a942-c0ba0b5d14b9</requestId>
</DescribeLocalGatewayRouteTableVirtualInterfaceGroupAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGatewayRouteTableVpcAssociations

Describes the specified associations between VPCs and local gateway route tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGatewayRouteTableVpcAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 301
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewayRouteTableVpcAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewayRouteTableVpcAssociationSet></localGatewayRouteTableVpcAssociationSet>
  <requestId>06dcc4e3-2360-4742-85f8-c6f2342d88dd</requestId>
</DescribeLocalGatewayRouteTableVpcAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGatewayRouteTables

Describes one or more local gateway route tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGatewayRouteTables
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewayRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewayRouteTableSet></localGatewayRouteTableSet>
  <requestId>f709109c-d1d8-44b3-98be-e5db5907ec8e</requestId>
</DescribeLocalGatewayRouteTablesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGatewayVirtualInterfaceGroups

Describes the specified local gateway virtual interface groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGatewayVirtualInterfaceGroups
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewayVirtualInterfaceGroupsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewayVirtualInterfaceGroupSet></localGatewayVirtualInterfaceGroupSet>
  <requestId>452d9c1c-0067-4688-ba6d-21c3d0ecdf18</requestId>
</DescribeLocalGatewayVirtualInterfaceGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGatewayVirtualInterfaces

Describes the specified local gateway virtual interfaces.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGatewayVirtualInterfaces
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewayVirtualInterfacesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewayVirtualInterfaceSet></localGatewayVirtualInterfaceSet>
  <requestId>7a95b45a-10c6-461d-af10-196830ada70c</requestId>
</DescribeLocalGatewayVirtualInterfacesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLocalGateways

Describes one or more local gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLocalGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 205
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLocalGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <localGatewaySet></localGatewaySet>
  <requestId>65002ea4-b6d0-4246-a8c8-725fad626cfa</requestId>
</DescribeLocalGatewaysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLockedSnapshots

Describes the lock status for a snapshot.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLockedSnapshots
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 201
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeLockedSnapshotsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <snapshotSet></snapshotSet>
  <requestId>c862f0bb-0947-4de2-b8c5-a3290419bbab</requestId>
</DescribeLockedSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeMacHosts

Describes the specified EC2 Mac Dedicated Host or all of your EC2 Mac Dedicated Hosts.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMacHosts
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeMacHostsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <macHostSet></macHostSet>
  <requestId>12dcc1b4-3cef-417c-9010-ee23d865b570</requestId>
</DescribeMacHostsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeMacModificationTasks

Describes a System Integrity Protection (SIP) modification task or volume ownership delegation task for an Amazon EC2 Mac instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMacModificationTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeMacModificationTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <macModificationTaskSet></macModificationTaskSet>
  <requestId>16884665-b41a-4d15-8aaf-09c41abf35d4</requestId>
</DescribeMacModificationTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeManagedPrefixLists

Describes your managed prefix lists and any Amazon Web Services-managed prefix lists.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeManagedPrefixLists
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 5385
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeManagedPrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <prefixListId>pl-00151341a192ac652</prefixListId>
      <addressFamily>IPv4</addressFamily>
      <state>create-complete</state>
      <prefixListArn>arn:aws:ec2:us-east-1:aws:prefix-list/pl-00151341a192ac652</prefixListArn>
      <prefixListName>com.amazonaws.us-east-1.route53-healthchecks</prefixListName>
      <tagSet></tagSet>
      <ownerId>AWS</ownerId>
… (139 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeMovingAddresses

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMovingAddresses
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 290
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DescribeMovingAddresses is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>226dbe74-0e0b-4bbb-ac59-49f0c9feec76</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeNatGateways

Describes your NAT gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNatGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNatGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <natGatewaySet></natGatewaySet>
  <requestId>585ae3f6-351e-4374-9b53-3180f2622dd9</requestId>
</DescribeNatGatewaysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkAcls

Describes your network ACLs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkAcls
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 2171
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkAclsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkAclSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <associationSet>
        <item>
          <networkAclAssociationId>aclassoc-0000002cf1afeab3c</networkAclAssociationId>
          <networkAclId>acl-0000002cf1abc81ec</networkAclId>
          <subnetId>subnet-0000002cf1aed32e1</subnetId>
        </item>
        <item>
… (64 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInsightsAccessScopeAnalyses

Describes the specified Network Access Scope analyses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsAccessScopeAnalyses
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInsightsAccessScopeAnalysesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAccessScopeAnalysisSet></networkInsightsAccessScopeAnalysisSet>
  <requestId>92254b64-4cb0-440f-aafc-64c89f64164e</requestId>
</DescribeNetworkInsightsAccessScopeAnalysesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInsightsAccessScopes

Describes the specified Network Access Scopes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsAccessScopes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 672
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInsightsAccessScopesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAccessScopeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <networkInsightsAccessScopeId>nis-0000002cf345d2047</networkInsightsAccessScopeId>
      <networkInsightsAccessScopeArn>arn:aws:ec2:us-east-1:000000000000:network-insights-access-scope/nis-0000002cf345d2047</networkInsightsAccessScopeArn>
      <createdDate>2026-12-31T20:14:18.213Z</createdDate>
      <updatedDate>2026-12-31T20:14:18.213Z</updatedDate>
      <tagSet></tagSet>
    </item>
  </networkInsightsAccessScopeSet>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInsightsAnalyses

Describes one or more of your network insights analyses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsAnalyses
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInsightsAnalysesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysisSet></networkInsightsAnalysisSet>
  <requestId>745b2ae1-488c-4c4a-a2c7-444c25dc13f4</requestId>
</DescribeNetworkInsightsAnalysesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInsightsPaths

Describes one or more of your paths.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsPaths
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInsightsPathsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsPathSet></networkInsightsPathSet>
  <requestId>21686bea-b9d6-416a-85f9-6b5d5d56ec02</requestId>
</DescribeNetworkInsightsPathsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInterfaceAttribute

Describes a network interface attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInterfaceAttribute
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>b3189ae9-9c93-4a49-bd17-bbd783d3c78e</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### DescribeNetworkInterfacePermissions

Describes the permissions for your network interfaces.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInterfacePermissions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInterfacePermissionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInterfacePermissions></networkInterfacePermissions>
  <requestId>898f5019-7f2d-4dc4-b30f-5115786d1a97</requestId>
</DescribeNetworkInterfacePermissionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNetworkInterfaces

Describes the specified network interfaces or all your network interfaces.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInterfaces
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 221
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeNetworkInterfacesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInterfaceSet></networkInterfaceSet>
  <requestId>ee5ca9ab-5f7f-4e79-bfc1-5e427665d684</requestId>
</DescribeNetworkInterfacesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeOutpostLags

Describes the Outposts link aggregation groups (LAGs).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOutpostLags
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeOutpostLagsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <outpostLagSet></outpostLagSet>
  <requestId>5f6fccfb-ab19-4c52-9d45-f65f93d094bb</requestId>
</DescribeOutpostLagsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribePlacementGroups

Describes the specified placement groups or all of your placement groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePlacementGroups
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 213
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribePlacementGroupsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <placementGroupSet></placementGroupSet>
  <requestId>4570763e-f713-442f-bba7-26bc37ba2b9d</requestId>
</DescribePlacementGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribePrefixLists

Describes available Amazon Web Services services in a prefix list format, which includes the prefix list name and prefix list ID of the service and the IP address range for the service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePrefixLists
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1784
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribePrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <cidrSet>
        <item>198.18.8.0/23</item>
        <item>198.18.10.0/23</item>
        <item>198.18.12.0/23</item>
        <item>198.18.14.0/23</item>
      </cidrSet>
      <prefixListId>pl-02cd2c6b</prefixListId>
… (55 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribePrincipalIdFormat

Describes the ID format settings for the root user and all IAM roles and IAM users that have explicitly specified a longer ID (17-character ID) preference.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePrincipalIdFormat
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4142
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribePrincipalIdFormatResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <principalSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <arn>arn:aws:iam::000000000000:root</arn>
      <statusSet>
        <item>
          <deadline>2018-08-13T00:00:00.000Z</deadline>
          <resource>bundle</resource>
          <useLongIds>true</useLongIds>
        </item>
… (155 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribePublicIpv4Pools

Describes the specified IPv4 address pools.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePublicIpv4Pools
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 556
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribePublicIpv4PoolsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <publicIpv4PoolSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <poolId>ipv4pool-ec2-0000002cf346f0558</poolId>
      <description></description>
      <poolAddressRangeSet></poolAddressRangeSet>
      <totalAddressCount>0</totalAddressCount>
      <totalAvailableAddressCount>0</totalAvailableAddressCount>
      <networkBorderGroup>us-east-1</networkBorderGroup>
      <tagSet></tagSet>
… (4 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRegions

Describes the Regions that are enabled for your account, or all Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRegions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 3957
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeRegionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <regionInfo>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <optInStatus>opt-in-not-required</optInStatus>
      <geographySet>
        <item>
          <name>Japan</name>
        </item>
      </geographySet>
      <regionName>ap-northeast-1</regionName>
… (165 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReplaceRootVolumeTasks

Describes a root volume replacement task.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReplaceRootVolumeTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 241
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeReplaceRootVolumeTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <replaceRootVolumeTaskSet></replaceRootVolumeTaskSet>
  <requestId>38373e48-e47c-4d52-b830-ebd6a2474b52</requestId>
</DescribeReplaceRootVolumeTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedInstances

Describes one or more of the Reserved Instances that you purchased.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedInstances
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 223
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeReservedInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservedInstancesSet></reservedInstancesSet>
  <requestId>5d9ea169-cb2e-4bc5-ac61-20caa492a022</requestId>
</DescribeReservedInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedInstancesListings

Describes your account's Reserved Instance listings in the Reserved Instance Marketplace.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedInstancesListings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 255
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeReservedInstancesListingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservedInstancesListingsSet></reservedInstancesListingsSet>
  <requestId>fee141c5-4cd9-4556-ad11-503eae508c97</requestId>
</DescribeReservedInstancesListingsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedInstancesModifications

Describes the modifications made to your Reserved Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedInstancesModifications
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 305
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DescribeReservedInstancesModifications is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>2d93467e-c519-46bd-b2b4-ad077d92f82b</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeReservedInstancesOfferings

Describes Reserved Instance offerings that are available for purchase.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedInstancesOfferings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 83644
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeReservedInstancesOfferingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <nextToken>6563322d313a316364343336636162376161663636663a3365393437323766643537353166376623313030</nextToken>
  <reservedInstancesOfferingsSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <currencyCode>USD</currencyCode>
      <instanceTenancy>default</instanceTenancy>
      <marketplace>false</marketplace>
      <offeringClass>convertible</offeringClass>
      <offeringType>All Upfront</offeringType>
      <pricingDetailsSet></pricingDetailsSet>
… (1596 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRouteServerEndpoints

Describes one or more route server endpoints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteServerEndpoints
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeRouteServerEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeServerEndpointSet></routeServerEndpointSet>
  <requestId>bd7883bc-5983-46ff-9546-16f7c474f349</requestId>
</DescribeRouteServerEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRouteServerPeers

Describes one or more route server peers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteServerPeers
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeRouteServerPeersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeServerPeerSet></routeServerPeerSet>
  <requestId>529a13d0-a04a-4af8-80c1-e3a9fcbe32f7</requestId>
</DescribeRouteServerPeersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRouteServers

Describes one or more route servers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteServers
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 491
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeRouteServersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeServerSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <routeServerId>rs-0000002cf347818d8</routeServerId>
      <amazonSideAsn>1</amazonSideAsn>
      <state>available</state>
      <tagSet></tagSet>
      <persistRoutesState>disabled</persistRoutesState>
      <snsNotificationsEnabled>false</snsNotificationsEnabled>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRouteTables

Describes your route tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteTables
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1017
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTableSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <associationSet>
        <item>
          <main>true</main>
          <routeTableAssociationId>rtbassoc-0000002cf1adea2ea</routeTableAssociationId>
          <routeTableId>rtb-0000002cf1ac8749b</routeTableId>
          <associationState>
            <state>associated</state>
… (26 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScheduledInstanceAvailability

Finds available schedules that meet the specified criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScheduledInstanceAvailability
&Version=2016-11-15
&FirstSlotStartTimeRange.EarliestTime=2026-11-16T12%3A11%3A33Z
&FirstSlotStartTimeRange.LatestTime=2026-11-16T12%3A11%3A33Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 281
date: Thu, 31 Dec 2026 20:14:18 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the Recurrence parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>34b4ce57-50e3-4dd1-b549-d321e77a441d</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeScheduledInstances

Describes the specified Scheduled Instances or all your Scheduled Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScheduledInstances
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 225
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeScheduledInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <scheduledInstanceSet></scheduledInstanceSet>
  <requestId>b8127d70-29b5-4c44-a86d-5da2b0a7b38c</requestId>
</DescribeScheduledInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecondaryInterfaces

Describes one or more of your secondary interfaces.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecondaryInterfaces
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 229
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecondaryInterfacesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <secondaryInterfaceSet></secondaryInterfaceSet>
  <requestId>227fb6b4-b38b-4e8f-905d-6167bde10cf9</requestId>
</DescribeSecondaryInterfacesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecondaryNetworks

Describes one or more secondary networks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecondaryNetworks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 221
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecondaryNetworksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <secondaryNetworkSet></secondaryNetworkSet>
  <requestId>ca0c5fd3-60dc-4f82-9d0a-e6c4ae8f598c</requestId>
</DescribeSecondaryNetworksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecondarySubnets

Describes one or more of your secondary subnets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecondarySubnets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecondarySubnetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <secondarySubnetSet></secondarySubnetSet>
  <requestId>a3ab3712-08d8-49c7-93b2-3e9c9ee63ea6</requestId>
</DescribeSecondarySubnetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecurityGroupReferences

Describes the VPCs on the other side of a VPC peering or Transit Gateway connection that are referencing the security groups you've specified in this request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroupReferences
&Version=2016-11-15
&GroupId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidGroupId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b49273db-c22a-41d5-976f-23a26c34c27c</RequestID>
</Response>
```

`400` `InvalidGroupId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeSecurityGroupRules

Describes one or more of your security group rules.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroupRules
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1612
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecurityGroupRulesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-0000002cf1bbc85ac</securityGroupRuleId>
      <groupId>sg-0000002cf1ba94f64</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>true</isEgress>
      <ipProtocol>-1</ipProtocol>
      <fromPort>-1</fromPort>
      <toPort>-1</toPort>
… (34 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecurityGroupVpcAssociations

Describes security group VPC associations made with AssociateSecurityGroupVpc .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroupVpcAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecurityGroupVpcAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <securityGroupVpcAssociationSet></securityGroupVpcAssociationSet>
  <requestId>9a75305c-1f46-4c1a-a26f-4cb2ee4e32a4</requestId>
</DescribeSecurityGroupVpcAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSecurityGroups

Describes the specified security groups or all of your security groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroups
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1587
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSecurityGroupsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <securityGroupInfo>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <groupId>sg-0000002cf1ba94f64</groupId>
      <ipPermissionsEgress>
        <item>
          <ipProtocol>-1</ipProtocol>
          <groups></groups>
          <ipRanges>
            <item>
… (52 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServiceLinkVirtualInterfaces

Describes the Outpost service link virtual interfaces.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServiceLinkVirtualInterfaces
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeServiceLinkVirtualInterfacesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serviceLinkVirtualInterfaceSet></serviceLinkVirtualInterfaceSet>
  <requestId>2684d4a1-1f5f-475c-bb6e-a1c5cc8ce2ff</requestId>
</DescribeServiceLinkVirtualInterfacesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSnapshotAttribute

Describes the specified attribute of the specified snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshotAttribute
&Version=2016-11-15
&Attribute=productCodes
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSnapshotID.Malformed</Code>
      <Message>Value ( example ) for parameter SNAPSHOT is invalid. </Message>
    </Error>
  </Errors>
  <RequestID>24d8da64-88cb-4f51-aaf2-22374f810f03</RequestID>
</Response>
```

`400` `InvalidSnapshotID.Malformed`: the placeholder values failed the operation's input validation.

### DescribeSnapshotTierStatus

Describes the storage tier status of one or more Amazon EBS snapshots.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshotTierStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 227
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSnapshotTierStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <snapshotTierStatusSet></snapshotTierStatusSet>
  <requestId>ba1189fb-bb83-4d4f-bd32-1f9cd9199f31</requestId>
</DescribeSnapshotTierStatusResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSnapshots

Describes the specified EBS snapshots available to you or all of the EBS snapshots available to you.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshots
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 202917
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSnapshotsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <snapshotSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerAlias>amazon</ownerAlias>
      <storageTier>standard</storageTier>
      <transferType>standard</transferType>
      <completionTime>2023-07-19T18:12:21.000Z</completionTime>
      <fullSnapshotSizeInBytes>8589934592</fullSnapshotSizeInBytes>
      <snapshotId>snap-0000002cf1bea2f6a</snapshotId>
      <volumeId>vol-ffffffff</volumeId>
… (5595 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSpotDatafeedSubscription

Describes the data feed for Spot Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotDatafeedSubscription
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotDatafeed.NotFound</Code>
      <Message>Spot datafeed subscription does not exist.</Message>
    </Error>
  </Errors>
  <RequestID>f44c90da-f427-48de-b2ee-0ce99334cceb</RequestID>
</Response>
```

`400` `InvalidSpotDatafeed.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeSpotFleetInstances

Describes the running instances for the specified Spot Fleet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotFleetInstances
&Version=2016-11-15
&SpotFleetRequestId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotFleetRequestId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>444fc545-e4b1-400e-b36c-f2846874d1c5</RequestID>
</Response>
```

`400` `InvalidSpotFleetRequestId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeSpotFleetRequestHistory

Describes the events for the specified Spot Fleet request during the specified time.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotFleetRequestHistory
&Version=2016-11-15
&SpotFleetRequestId=example
&StartTime=2026-11-24T01%3A44%3A45Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotFleetRequestId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>7339b3e3-b2c7-4e5d-8234-67838b38655a</RequestID>
</Response>
```

`400` `InvalidSpotFleetRequestId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeSpotFleetRequests

Describes your Spot Fleet requests.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotFleetRequests
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSpotFleetRequestsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <spotFleetRequestConfigSet></spotFleetRequestConfigSet>
  <requestId>282f86fd-7349-4d54-9c15-d3f9a8749d4c</requestId>
</DescribeSpotFleetRequestsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSpotInstanceRequests

Describes the specified Spot Instance requests.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotInstanceRequests
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSpotInstanceRequestsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <spotInstanceRequestSet></spotInstanceRequestSet>
  <requestId>9e196a45-1923-4f94-a046-6c05b36f7241</requestId>
</DescribeSpotInstanceRequestsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSpotPriceHistory

Describes the Spot price history.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSpotPriceHistory
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 283958
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSpotPriceHistoryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <nextToken>6563322d313a613063663739653038326332363161313a6563322d7370682d317c623835626564323631343333396233647c32303831387c32303831387c31303030</nextToken>
  <spotPriceHistorySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <availabilityZone>us-east-1a</availabilityZone>
      <availabilityZoneId>use1-az1</availabilityZoneId>
      <instanceType>a1.2xlarge</instanceType>
      <productDescription>Linux/UNIX</productDescription>
      <spotPrice>0.104200</spotPrice>
      <timestamp>2026-12-31T00:00:00.000Z</timestamp>
… (7996 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeStaleSecurityGroups

Describes the stale security group rules for security groups referenced across a VPC peering connection, transit gateway connection, or with a security group VPC association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStaleSecurityGroups
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>example is not found for user.</Message>
    </Error>
  </Errors>
  <RequestID>d393a2a2-0952-4b00-9ed5-8c67050b257f</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStoreImageTasks

Describes the progress of the AMI store tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStoreImageTasks
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 225
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeStoreImageTasksResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <storeImageTaskResultSet></storeImageTaskResultSet>
  <requestId>6f62d16c-e5fe-4929-980b-a44fee458915</requestId>
</DescribeStoreImageTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSubnets

Describes your subnets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSubnets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 7380
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeSubnetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subnetSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <availabilityZoneId>use1-az1</availabilityZoneId>
      <mapCustomerOwnedIpOnLaunch>false</mapCustomerOwnedIpOnLaunch>
      <ownerId>000000000000</ownerId>
      <assignIpv6AddressOnCreation>false</assignIpv6AddressOnCreation>
      <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
      <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-0000002cf1aed32e1</subnetArn>
      <enableDns64>false</enableDns64>
… (163 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTags

Describes the specified tags for your EC2 resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 689
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTagsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <tagSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <key>aws:autoscaling:groupName</key>
      <resourceId>i-01ee634e8350c7614</resourceId>
      <resourceType>instance</resourceType>
      <value>docs-demo-asg</value>
    </item>
    <item>
      <key>aws:ec2launchtemplate:id</key>
… (13 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrafficMirrorFilterRules

Describe traffic mirror filters that determine the traffic that is mirrored.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficMirrorFilterRules
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTrafficMirrorFilterRulesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <trafficMirrorFilterRuleSet></trafficMirrorFilterRuleSet>
  <requestId>670ce7d5-545c-426b-813e-e55e6777b80a</requestId>
</DescribeTrafficMirrorFilterRulesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrafficMirrorFilters

Describes one or more Traffic Mirror filters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficMirrorFilters
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 506
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTrafficMirrorFiltersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <trafficMirrorFilterSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <trafficMirrorFilterId>tmf-0000002cf34aec74f</trafficMirrorFilterId>
      <ingressFilterRuleSet></ingressFilterRuleSet>
      <egressFilterRuleSet></egressFilterRuleSet>
      <networkServiceSet></networkServiceSet>
      <tagSet></tagSet>
    </item>
  </trafficMirrorFilterSet>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrafficMirrorSessions

Describes one or more Traffic Mirror sessions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficMirrorSessions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 237
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTrafficMirrorSessionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <trafficMirrorSessionSet></trafficMirrorSessionSet>
  <requestId>5b7e216b-f2fa-4d0c-b2c9-2b81aad9f8bb</requestId>
</DescribeTrafficMirrorSessionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrafficMirrorTargets

Information about one or more Traffic Mirror targets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficMirrorTargets
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTrafficMirrorTargetsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <trafficMirrorTargetSet></trafficMirrorTargetSet>
  <requestId>532fb598-f3b0-43b8-a9c0-4b9f7b402076</requestId>
</DescribeTrafficMirrorTargetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayAttachments

Describes one or more attachments between resources and transit gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayAttachments
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayAttachments></transitGatewayAttachments>
  <requestId>0aeb92a8-546b-4c6e-9712-60a4836562b9</requestId>
</DescribeTransitGatewayAttachmentsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayConnectPeers

Describes one or more Connect peers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayConnectPeers
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayConnectPeersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayConnectPeerSet></transitGatewayConnectPeerSet>
  <requestId>13efa01a-a596-4845-9d92-e3d27a7c9d9b</requestId>
</DescribeTransitGatewayConnectPeersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayConnects

Describes one or more Connect attachments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayConnects
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 241
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayConnectsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayConnectSet></transitGatewayConnectSet>
  <requestId>760a1445-6458-4455-bed5-7d5a5c6ea10f</requestId>
</DescribeTransitGatewayConnectsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayMeteringPolicies

Describes one or more transit gateway metering policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayMeteringPolicies
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayMeteringPoliciesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayMeteringPolicies></transitGatewayMeteringPolicies>
  <requestId>46ca0318-ea48-492c-b013-ad6d8bb37c8f</requestId>
</DescribeTransitGatewayMeteringPoliciesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayMulticastDomains

Describes one or more transit gateway multicast domains.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayMulticastDomains
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayMulticastDomainsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayMulticastDomains></transitGatewayMulticastDomains>
  <requestId>cbcda70a-0222-47f5-a80a-d71350cee2d0</requestId>
</DescribeTransitGatewayMulticastDomainsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayPeeringAttachments

Describes your transit gateway peering attachments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayPeeringAttachments
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 277
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayPeeringAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayPeeringAttachments></transitGatewayPeeringAttachments>
  <requestId>fff0f123-3dbd-4e6d-9d71-df1234956c14</requestId>
</DescribeTransitGatewayPeeringAttachmentsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayPolicyTables

Describes one or more transit gateway route policy tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayPolicyTables
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayPolicyTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayPolicyTables></transitGatewayPolicyTables>
  <requestId>00ca8ab5-229f-4cd2-9cba-ed1f0994a3ef</requestId>
</DescribeTransitGatewayPolicyTablesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayRouteTableAnnouncements

Describes one or more transit gateway route table advertisements.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayRouteTableAnnouncements
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayRouteTableAnnouncementsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTableAnnouncements></transitGatewayRouteTableAnnouncements>
  <requestId>8e4128ed-070e-4adc-ba94-298740048543</requestId>
</DescribeTransitGatewayRouteTableAnnouncementsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayRouteTables

Describes one or more transit gateway route tables.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayRouteTables
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 674
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTables>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayRouteTableId>tgw-rtb-0000002cf34ce7d12</transitGatewayRouteTableId>
      <transitGatewayId>tgw-0000002cf34bd040b</transitGatewayId>
      <state>available</state>
      <defaultAssociationRouteTable>true</defaultAssociationRouteTable>
      <defaultPropagationRouteTable>true</defaultPropagationRouteTable>
      <creationTime>2026-12-31T20:14:18.276Z</creationTime>
      <tagSet></tagSet>
… (4 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGatewayVpcAttachments

Describes one or more VPC attachments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayVpcAttachments
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewayVpcAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachments></transitGatewayVpcAttachments>
  <requestId>ae5f0320-277d-461f-b0c0-a1dd38aee067</requestId>
</DescribeTransitGatewayVpcAttachmentsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTransitGateways

Describes one or more transit gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1273
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeTransitGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayId>tgw-0000002cf34bd040b</transitGatewayId>
      <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-0000002cf34bd040b</transitGatewayArn>
      <state>available</state>
      <ownerId>000000000000</ownerId>
      <creationTime>2026-12-31T20:14:18.276Z</creationTime>
      <options>
        <amazonSideAsn>64512</amazonSideAsn>
… (18 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrunkInterfaceAssociations

Describes one or more network interface trunk associations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrunkInterfaceAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>OperationNotPermitted</Code>
      <Message>User 000000000000 is not permitted to perform this operation</Message>
    </Error>
  </Errors>
  <RequestID>0db8a656-74b3-4799-bcca-703d5d00b287</RequestID>
</Response>
```

`400` `OperationNotPermitted`.

### DescribeVerifiedAccessEndpoints

Describes the specified Amazon Web Services Verified Access endpoints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVerifiedAccessEndpoints
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeVerifiedAccessEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <verifiedAccessEndpointSet></verifiedAccessEndpointSet>
  <requestId>f306a010-dfa4-4de9-a9b6-43188b7d5eb5</requestId>
</DescribeVerifiedAccessEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVerifiedAccessGroups

Describes the specified Verified Access groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201418Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVerifiedAccessGroups
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:18 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DescribeVerifiedAccessGroups is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>3edee14e-013b-4189-8024-511057bcc0ce</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeVerifiedAccessInstanceLoggingConfigurations

Describes the specified Amazon Web Services Verified Access instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVerifiedAccessInstanceLoggingConfigurations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 646
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeVerifiedAccessInstanceLoggingConfigurationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <loggingConfigurationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <verifiedAccessInstanceId>vai-0000002cf34d949ea</verifiedAccessInstanceId>
      <accessLogs>
        <s3>
          <enabled>false</enabled>
        </s3>
        <cloudWatchLogs>
          <enabled>false</enabled>
… (10 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVerifiedAccessInstances

Describes the specified Amazon Web Services Verified Access instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVerifiedAccessInstances
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 715
date: Thu, 31 Dec 2026 20:14:18 GMT

<DescribeVerifiedAccessInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <verifiedAccessInstanceSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <verifiedAccessInstanceId>vai-0000002cf34d949ea</verifiedAccessInstanceId>
      <verifiedAccessTrustProviderSet></verifiedAccessTrustProviderSet>
      <creationTime>2026-12-31T20:14:18.313231Z</creationTime>
      <lastUpdatedTime>2026-12-31T20:14:18.313231Z</lastUpdatedTime>
      <tagSet></tagSet>
      <fipsEnabled>false</fipsEnabled>
      <verifiedAccessInstanceTransitGatewayAttachmentSet></verifiedAccessInstanceTransitGatewayAttachmentSet>
… (4 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVerifiedAccessTrustProviders

Describes the specified Amazon Web Services Verified Access trust providers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVerifiedAccessTrustProviders
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVerifiedAccessTrustProvidersResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <verifiedAccessTrustProviderSet></verifiedAccessTrustProviderSet>
  <requestId>72adcbf4-4937-4e90-bba4-d721ff047df5</requestId>
</DescribeVerifiedAccessTrustProvidersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVolumeAttribute

Describes the specified attribute of the specified volume.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVolumeAttribute
&Version=2016-11-15
&Attribute=autoEnableIO
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter volumeId is invalid. Expected: &apos;vol-...&apos;.</Message>
    </Error>
  </Errors>
  <RequestID>bb5b979f-6061-4c56-9987-024d234d50e4</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeVolumeStatus

Describes the status of the specified volumes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVolumeStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 203
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVolumeStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <volumeStatusSet></volumeStatusSet>
  <requestId>78d719f7-e392-46e3-9bae-f7315eef1148</requestId>
</DescribeVolumeStatusResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVolumes

Describes the specified EBS volumes or all of your EBS volumes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVolumes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVolumesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <volumeSet></volumeSet>
  <requestId>e48e5617-28c7-4b59-9678-f0509e404f70</requestId>
</DescribeVolumesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVolumesModifications

Describes the most recent volume modification request for the specified EBS volumes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVolumesModifications
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 231
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVolumesModificationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <volumeModificationSet></volumeModificationSet>
  <requestId>9ecc6f42-7278-4045-9cda-ec6bd9fa8970</requestId>
</DescribeVolumesModificationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcAttribute

Describes the specified attribute of the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcAttribute
&Version=2016-11-15
&Attribute=enableDnsSupport
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>86c8bced-c651-4988-a0fb-6666c767201b</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeVpcBlockPublicAccessExclusions

Describe VPC Block Public Access (BPA) exclusions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcBlockPublicAccessExclusions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcBlockPublicAccessExclusionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcBlockPublicAccessExclusionSet></vpcBlockPublicAccessExclusionSet>
  <requestId>5e1a9eb3-8c8c-4072-83f3-b1a6ab203465</requestId>
</DescribeVpcBlockPublicAccessExclusionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcBlockPublicAccessOptions

Describe VPC Block Public Access (BPA) options.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcBlockPublicAccessOptions
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 538
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcBlockPublicAccessOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcBlockPublicAccessOptions xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <awsAccountId>000000000000</awsAccountId>
    <awsRegion>us-east-1</awsRegion>
    <state>default-state</state>
    <internetGatewayBlockMode>off</internetGatewayBlockMode>
    <managedBy>account</managedBy>
    <exclusionsAllowed>allowed</exclusionsAllowed>
  </vpcBlockPublicAccessOptions>
  <requestId>4e6e5086-f661-4af2-b3d0-5c99b613bf65</requestId>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcClassicLink

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcClassicLink
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 349
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcClassicLinkResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <classicLinkEnabled>false</classicLinkEnabled>
      <tagSet></tagSet>
      <vpcId>vpc-0000002cf1a8dcdaf</vpcId>
    </item>
  </vpcSet>
  <requestId>caf9333e-5ca7-4bfb-9bb5-4206c67a051c</requestId>
</DescribeVpcClassicLinkResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcClassicLinkDnsSupport

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcClassicLinkDnsSupport
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 358
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcClassicLinkDnsSupportResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcs>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <classicLinkDnsSupported>false</classicLinkDnsSupported>
      <vpcId>vpc-0000002cf1a8dcdaf</vpcId>
    </item>
  </vpcs>
  <requestId>867bd8b2-f64c-4b42-86e6-7f27beaa5973</requestId>
</DescribeVpcClassicLinkDnsSupportResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEncryptionControls

Describes one or more VPC Encryption Control configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEncryptionControls
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 237
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEncryptionControlsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEncryptionControlSet></vpcEncryptionControlSet>
  <requestId>823f4771-dc83-4ffe-8eed-60e4126d2c50</requestId>
</DescribeVpcEncryptionControlsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpointAssociations

Describes the VPC resources, VPC endpoint services, Amazon Lattice services, or service networks associated with the VPC endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpointAssociationSet></vpcEndpointAssociationSet>
  <requestId>e43a74cf-5052-4316-8ee9-f2f06f744605</requestId>
</DescribeVpcEndpointAssociationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpointConnectionNotifications

Describes the connection notifications for VPC endpoints and VPC endpoint services.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointConnectionNotifications
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointConnectionNotificationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <connectionNotificationSet></connectionNotificationSet>
  <requestId>9a130575-a60d-49d8-ae72-9aa3a93e4daf</requestId>
</DescribeVpcEndpointConnectionNotificationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpointConnections

Describes the VPC endpoint connections to your VPC endpoint services, including any endpoints that are pending your acceptance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointConnections
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 241
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointConnectionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpointConnectionSet></vpcEndpointConnectionSet>
  <requestId>f8dfa724-6aa3-486f-920c-f69d9d9b57ab</requestId>
</DescribeVpcEndpointConnectionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpointServiceConfigurations

Describes the VPC endpoint service configurations in your account (your services).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointServiceConfigurations
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointServiceConfigurationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serviceConfigurationSet></serviceConfigurationSet>
  <requestId>8a875484-1b7b-4936-9f47-74655127dc7c</requestId>
</DescribeVpcEndpointServiceConfigurationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpointServicePermissions

Describes the principals (service consumers) that are permitted to discover your VPC endpoint service.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointServicePermissions
&Version=2016-11-15
&ServiceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9c160871-6f77-4670-9b65-1bc43a9615ec</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### DescribeVpcEndpointServices

Describes available services to which you can create a VPC endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpointServices
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 294793
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointServicesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serviceNameSet>
    <item>api.aws.us-east-1.cassandra-streams</item>
    <item>aws.api.global.codecatalyst</item>
    <item>aws.api.us-east-1.emr-service-cell01</item>
    <item>aws.api.us-east-1.kafka-api</item>
    <item>aws.api.us-east-1.kafka-api-fips</item>
    <item>com.amazonaws.us-east-1.access-analyzer</item>
    <item>com.amazonaws.us-east-1.account</item>
    <item>com.amazonaws.us-east-1.acm-pca</item>
… (10829 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcEndpoints

Describes your VPC endpoints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpoints
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 201
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpointSet></vpcEndpointSet>
  <requestId>c47d2a4e-6184-40ab-b810-0253b9a305c2</requestId>
</DescribeVpcEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcPeeringConnections

Describes your VPC peering connections.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcPeeringConnections
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 237
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcPeeringConnectionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcPeeringConnectionSet></vpcPeeringConnectionSet>
  <requestId>152c77ae-3e05-465c-878d-30f8722ad0bc</requestId>
</DescribeVpcPeeringConnectionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpcs

Describes your VPCs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcs
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 849
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpcsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <ownerId>000000000000</ownerId>
      <instanceTenancy>default</instanceTenancy>
      <cidrBlockAssociationSet>
        <item>
          <associationId>vpc-cidr-assoc-0000002cf1a9965f4</associationId>
          <cidrBlock>172.31.0.0/16</cidrBlock>
          <cidrBlockState>
… (17 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpnConcentrators

Describes one or more of your VPN concentrators.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpnConcentrators
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 217
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpnConcentratorsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnConcentratorSet></vpnConcentratorSet>
  <requestId>958ef414-9e12-49b2-9e9f-e3efe1aba049</requestId>
</DescribeVpnConcentratorsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpnConnections

Describes one or more of your VPN connections.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpnConnections
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 209
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpnConnectionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnConnectionSet></vpnConnectionSet>
  <requestId>bab38d09-8da5-459e-818a-546ddbfcc4ee</requestId>
</DescribeVpnConnectionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeVpnGateways

Describes one or more of your virtual private gateways.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpnGateways
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 432
date: Thu, 31 Dec 2026 20:14:19 GMT

<DescribeVpnGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <amazonSideAsn>64512</amazonSideAsn>
      <tagSet></tagSet>
      <vpnGatewayId>vgw-0000002cf34efabe8</vpnGatewayId>
      <state>available</state>
      <type>ipsec.1</type>
      <attachments></attachments>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DetachClassicLinkVpc

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachClassicLinkVpc
&Version=2016-11-15
&InstanceId=example
&VpcId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 287
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DetachClassicLinkVpc is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>bd3a899d-fa80-4c8e-b379-02fc2054a384</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DetachImageWatermark

Removes a watermark from the specified AMI.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachImageWatermark
&Version=2016-11-15
&ImageId=example
&WatermarkKey=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>664cbd62-6e61-4bb4-a2e3-595e2be6cfca</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DetachInternetGateway

Detaches an internet gateway from a VPC, disabling connectivity between the internet and the VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInternetGateway
&Version=2016-11-15
&InternetGatewayId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 282
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInternetGatewayID.NotFound</Code>
      <Message>The internetGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>6299455c-404e-44b9-bd35-17fe96f66295</RequestID>
</Response>
```

`400` `InvalidInternetGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachNetworkInterface

Detaches a network interface from an instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachNetworkInterface
&Version=2016-11-15
&AttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceAttachmentId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>de9ed9af-21dc-4be5-a845-c975b9d49672</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceAttachmentId.Malformed`: the placeholder values failed the operation's input validation.

### DetachVerifiedAccessTrustProvider

Detaches the specified Amazon Web Services Verified Access trust provider from the specified Amazon Web Services Verified Access instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachVerifiedAccessTrustProvider
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&VerifiedAccessTrustProviderId=example
&ClientToken=418f71b6-ab79-414c-aec2-3a8e18c640b9
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>fa9e3884-d91a-40c2-9191-fec2347eda25</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachVolume

Detaches an EBS volume from an instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachVolume
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>The volume ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>75855ca4-bb87-41b5-aeb4-37c67b5dfcb8</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### DetachVpnGateway

Detaches a virtual private gateway from a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachVpnGateway
&Version=2016-11-15
&VpcId=example
&VpnGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnGatewayID.NotFound</Code>
      <Message>The vpnGateway ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a4ea68f5-4edb-4a04-a6f9-7fb4c44beb7e</RequestID>
</Response>
```

`400` `InvalidVpnGatewayID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableAddressTransfer

Disables Elastic IP address transfer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableAddressTransfer
&Version=2016-11-15
&AllocationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAllocationID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>145ba0bd-4ba9-487c-9bb4-e7cc0076e45d</RequestID>
</Response>
```

`400` `InvalidAllocationID.Malformed`: the placeholder values failed the operation's input validation.

### DisableAllowedImagesSettings

Disables Allowed AMIs for your account in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableAllowedImagesSettings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:19 GMT

<DisableAllowedImagesSettingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <allowedImagesSettingsState>disabled</allowedImagesSettingsState>
  <requestId>08b41fb4-6f3c-4d66-96fb-00cafe82cf7e</requestId>
</DisableAllowedImagesSettingsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableApplicationStatusCheckSuppression

Disables suppression of application status checks for the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableApplicationStatusCheckSuppression
&Version=2016-11-15
&ClientToken=59563157-a29a-4778-8bab-b9ed62a22d77
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter InstanceId</Message>
    </Error>
  </Errors>
  <RequestID>45c57fc6-4c87-4f3c-8acc-02b9c710152c</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisableAwsNetworkPerformanceMetricSubscription

Disables Infrastructure Performance metric subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableAwsNetworkPerformanceMetricSubscription
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter Source</Message>
    </Error>
  </Errors>
  <RequestID>6e9cf24a-2651-47b1-93dc-e69ba10b1fb4</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisableCapacityManager

Disables EC2 Capacity Manager for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableCapacityManager
&Version=2016-11-15
&ClientToken=75726804-3d13-4b22-8ae7-c4555da66b39
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>CapacityManager.Disabled</Code>
      <Message>Capacity Manager isn&apos;t enabled for this account.</Message>
    </Error>
  </Errors>
  <RequestID>a4fa32f2-3617-42f4-897d-226b6f026480</RequestID>
</Response>
```

`400` `CapacityManager.Disabled`.

### DisableEbsEncryptionByDefault

Disables EBS encryption by default for your account in the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableEbsEncryptionByDefault
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 240
date: Thu, 31 Dec 2026 20:14:19 GMT

<DisableEbsEncryptionByDefaultResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ebsEncryptionByDefault>false</ebsEncryptionByDefault>
  <requestId>99f1b91b-186a-47fa-9fcf-44e8b2b9a3c8</requestId>
</DisableEbsEncryptionByDefaultResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableFastLaunch

Discontinue Windows fast launch for a Windows AMI, and clean up existing pre-provisioned snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableFastLaunch
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>90590404-6d53-4e4e-bbdd-19e7d69b7209</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DisableFastSnapshotRestores

Disables fast snapshot restores for the specified snapshots in the specified Availability Zones.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableFastSnapshotRestores
&Version=2016-11-15
&SourceSnapshotId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>AvailabilityZone or AvailabilityZoneId must be specified in the request, but not both.</Message>
    </Error>
  </Errors>
  <RequestID>f297a7cf-147a-48f3-9125-dd6e2f06b5f6</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisableImage

Sets the AMI state to disabled and removes all launch permissions from the AMI.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableImage
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f4aa4409-65f2-4b12-bfd5-1b1312c69b7b</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DisableImageBlockPublicAccess

Disables block public access for AMIs at the account level in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableImageBlockPublicAccess
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 254
date: Thu, 31 Dec 2026 20:14:19 GMT

<DisableImageBlockPublicAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageBlockPublicAccessState>unblocked</imageBlockPublicAccessState>
  <requestId>aba42d61-0c2a-47c4-96ac-f1b2bada2681</requestId>
</DisableImageBlockPublicAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableImageDeprecation

Cancels the deprecation of the specified AMI.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableImageDeprecation
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b988ddc2-2112-46bf-8013-482da2988f25</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### DisableImageDeregistrationProtection

Disables deregistration protection for an AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableImageDeregistrationProtection
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 303
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DisableImageDeregistrationProtection is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>5375a008-d57a-4bf5-b5ab-ccd7de0679d7</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableInstanceSqlHaStandbyDetections

Disable Amazon EC2 instances running in an SQL Server High Availability cluster from SQL Server High Availability instance standby detection monitoring.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableInstanceSqlHaStandbyDetections
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f91a4205-84e0-4672-bfaf-08369d424ae6</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### DisableIpamOrganizationAdminAccount

Disable the IPAM account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableIpamOrganizationAdminAccount
&Version=2016-11-15
&DelegatedAdminAccountId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DisableIpamOrganizationAdminAccount is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>9ca748c2-d3b5-4342-a6f5-70da4cc3f8c0</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableIpamPolicy

Disables an IPAM policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableIpamPolicy
&Version=2016-11-15
&IpamPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a8337ec4-8893-4e83-96f7-f8290fd58149</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### DisableRouteServerPropagation

Disables route propagation from a route server to a specified route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableRouteServerPropagation
&Version=2016-11-15
&RouteServerId=example
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>77234d68-f802-4cf5-850c-c37888986439</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### DisableSerialConsoleAccess

Disables access to the EC2 serial console of all instances for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableSerialConsoleAccess
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 242
date: Thu, 31 Dec 2026 20:14:19 GMT

<DisableSerialConsoleAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serialConsoleAccessEnabled>false</serialConsoleAccessEnabled>
  <requestId>0dea5a78-03f0-4e01-9d64-f44c3de4212d</requestId>
</DisableSerialConsoleAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableSnapshotBlockPublicAccess

Disables the block public access for snapshots setting at the account level for the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableSnapshotBlockPublicAccess
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 216
date: Thu, 31 Dec 2026 20:14:19 GMT

<DisableSnapshotBlockPublicAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <state>unblocked</state>
  <requestId>7e3b9045-9819-4874-ab51-92078ea1f6c8</requestId>
</DisableSnapshotBlockPublicAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableTransitGatewayRouteTablePropagation

Disables the specified resource attachment from propagating routes to the specified propagation route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableTransitGatewayRouteTablePropagation
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>d040acf7-81b6-4e81-b5cf-f5228e4b1b1f</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### DisableVgwRoutePropagation

Disables a virtual private gateway (VGW) from propagating routes to a specified route table of a VPC.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableVgwRoutePropagation
&Version=2016-11-15
&GatewayId=example
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnGatewayID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>5b2450be-cfb5-4cd7-b7f9-b7e59ca71123</RequestID>
</Response>
```

`400` `InvalidVpnGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### DisableVpcClassicLink

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableVpcClassicLink
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>c7692b8f-dbab-4edd-adab-66b2ebe3125f</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableVpcClassicLinkDnsSupport

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableVpcClassicLinkDnsSupport
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DisableVpcClassicLinkDnsSupport is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>55129857-2caf-46cd-ac31-3b4f1212b053</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisassociateAddress

Disassociates an Elastic IP address from the instance or network interface it's associated with.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateAddress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter associationId</Message>
    </Error>
  </Errors>
  <RequestID>152f1233-60e4-4334-b8f9-b47413cdf958</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisassociateApplicationStatusCheck

Disassociates an application status check from instances or tags .

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateApplicationStatusCheck
&Version=2016-11-15
&ApplicationStatusCheckId=example
&ClientToken=bef91c74-c640-4363-8225-be5c60b3e533
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>You must specify either TargetTagAssociations or InstanceIds</Message>
    </Error>
  </Errors>
  <RequestID>1b678a37-b7ca-447a-9dc8-76ccc0eac2eb</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisassociateCapacityReservationBillingOwner

Cancels a pending request to assign billing of the unused capacity of a Capacity Reservation to a consumer account, or revokes a request that has already been accepted.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateCapacityReservationBillingOwner
&Version=2016-11-15
&CapacityReservationId=example
&UnusedReservationBillingOwnerId=100000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>69e09a00-1fd1-43ae-abb0-1407ba5f40cf</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateClientVpnTargetNetwork

Disassociates a target network from the specified Client VPN endpoint.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateClientVpnTargetNetwork
&Version=2016-11-15
&ClientVpnEndpointId=example
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>deac082b-37db-43aa-b6a6-acee33fa7c49</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateEnclaveCertificateIamRole

Disassociates an IAM role from an Certificate Manager (ACM) certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 212
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateEnclaveCertificateIamRole
&Version=2016-11-15
&CertificateArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RoleArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCertificateArn.Malformed</Code>
      <Message>The request must contain a valid certificate arn</Message>
    </Error>
  </Errors>
  <RequestID>f26fa152-5418-4ea3-a10d-5cfcc95eda0b</RequestID>
</Response>
```

`400` `InvalidCertificateArn.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateIamInstanceProfile

Disassociates an IAM instance profile from a running or stopped instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateIamInstanceProfile
&Version=2016-11-15
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 232
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid Id: example</Message>
    </Error>
  </Errors>
  <RequestID>588b153d-43ac-4443-a205-4b49a08dffe3</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DisassociateInstanceEventWindow

Disassociates one or more targets from an event window.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateInstanceEventWindow
&Version=2016-11-15
&InstanceEventWindowId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the AssociationTarget parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>a6b7a108-ea12-498a-9519-a38b4d1b5534</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DisassociateIpamByoasn

Remove the association between your Autonomous System Number (ASN) and your BYOIP CIDR.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateIpamByoasn
&Version=2016-11-15
&Asn=example
&Cidr=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation DisassociateIpamByoasn is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>6b1cc76b-ea2b-43ee-aa7a-3c850e99eaa4</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisassociateIpamResourceDiscovery

Disassociates a resource discovery from an Amazon VPC IPAM.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateIpamResourceDiscovery
&Version=2016-11-15
&IpamResourceDiscoveryAssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryAssociationId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>6cc208d2-07af-47ea-974d-d11dbe0b95e4</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateNatGatewayAddress

Disassociates secondary Elastic IP addresses (EIPs) from a public NAT gateway.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateNatGatewayAddress
&Version=2016-11-15
&NatGatewayId=example
&AssociationId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 242
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NatGatewayMalformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>d6c4221e-8f68-4577-9361-47807763e01f</RequestID>
</Response>
```

`400` `NatGatewayMalformed`: the placeholder values failed the operation's input validation.

### DisassociateRouteServer

Disassociates a route server from a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteServer
&Version=2016-11-15
&RouteServerId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>70cd8823-eddc-4f75-970d-dcb519b95474</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateRouteTable

Disassociates a subnet or gateway from a route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteTable
&Version=2016-11-15
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAssociationID.NotFound</Code>
      <Message>The association ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>5f49fb90-c3ff-4439-bf8e-58618f5f5caf</RequestID>
</Response>
```

`400` `InvalidAssociationID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateSecurityGroupVpc

Disassociates a security group from a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateSecurityGroupVpc
&Version=2016-11-15
&GroupId=example
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcId.Malformed</Code>
      <Message>The vpc ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>7181a967-1969-45c0-b841-b9bfa5e22421</RequestID>
</Response>
```

`400` `InvalidVpcId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateSubnetCidrBlock

Disassociates a CIDR block from a subnet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateSubnetCidrBlock
&Version=2016-11-15
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 312
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetCidrBlockAssociationID.NotFound</Code>
      <Message>The subnet CIDR block with association ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>dfc52172-b1c9-403c-a6ee-adeabf7da8bf</RequestID>
</Response>
```

`400` `InvalidSubnetCidrBlockAssociationID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateTransitGatewayMulticastDomain

Disassociates the specified subnets from the transit gateway multicast domain.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 162
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTransitGatewayMulticastDomain
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
&TransitGatewayAttachmentId=example
&SubnetIds.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>7edb9ee9-257e-4d70-8772-2785c125bd3b</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateTransitGatewayPolicyTable

Removes the association between an an attachment and a policy table.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTransitGatewayPolicyTable
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>1cb1929c-67eb-43aa-afb7-a5d58551a419</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateTransitGatewayRouteTable

Disassociates a resource attachment from a transit gateway route table.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>2a6db335-40b5-4834-9507-59ef326c04c6</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### DisassociateTrunkInterface

Removes an association between a branch network interface with a trunk network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTrunkInterface
&Version=2016-11-15
&AssociationId=example
&ClientToken=d4249906-ac1f-451d-b2e3-65d06da133ed
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>OperationNotPermitted</Code>
      <Message>User 000000000000 is not permitted to perform this operation</Message>
    </Error>
  </Errors>
  <RequestID>54c7b185-1674-4cff-8a79-52e47dd24af0</RequestID>
</Response>
```

`400` `OperationNotPermitted`.

### DisassociateVpcCidrBlock

Disassociates a CIDR block from a VPC.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateVpcCidrBlock
&Version=2016-11-15
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 301
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcCidrBlockAssociationID.NotFound</Code>
      <Message>The vpc CIDR block association ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>f8a88f48-914b-472b-874e-710d90f88a4b</RequestID>
</Response>
```

`400` `InvalidVpcCidrBlockAssociationID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableAddressTransfer

Enables Elastic IP address transfer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableAddressTransfer
&Version=2016-11-15
&AllocationId=example
&TransferAccountId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 327
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for transferAccountId. It must be an Amazon Web Services account ID of 12 digits</Message>
    </Error>
  </Errors>
  <RequestID>a01cb3ba-ac60-4a30-95ce-7c48c9128ccb</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### EnableAllowedImagesSettings

Enables Allowed AMIs for your account in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableAllowedImagesSettings
&Version=2016-11-15
&AllowedImagesSettingsState=enabled
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableAllowedImagesSettingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <allowedImagesSettingsState>enabled</allowedImagesSettingsState>
  <requestId>418321e2-cece-4e41-9782-619e15b36d60</requestId>
</EnableAllowedImagesSettingsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableApplicationStatusCheckSuppression

Suppresses application status checks for the specified instances.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableApplicationStatusCheckSuppression
&Version=2016-11-15
&ClientToken=2793c412-1931-4111-9fda-00b5ef8a109f
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter InstanceId</Message>
    </Error>
  </Errors>
  <RequestID>18870ae9-5293-4883-a677-89c461f53f20</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### EnableAwsNetworkPerformanceMetricSubscription

Enables Infrastructure Performance subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableAwsNetworkPerformanceMetricSubscription
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter Source</Message>
    </Error>
  </Errors>
  <RequestID>722ea299-534d-4013-9651-fb7be7e4f7ff</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### EnableCapacityManager

Enables EC2 Capacity Manager for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableCapacityManager
&Version=2016-11-15
&ClientToken=85b57171-f55b-4fb1-993b-e4e7dd8b5aeb
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableCapacityManagerResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityManagerStatus>enabled</capacityManagerStatus>
  <organizationsAccess>false</organizationsAccess>
  <requestId>90db516c-1ab4-4787-8b73-fa47181f9222</requestId>
</EnableCapacityManagerResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableEbsEncryptionByDefault

Enables EBS encryption by default for your account in the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableEbsEncryptionByDefault
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 237
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableEbsEncryptionByDefaultResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ebsEncryptionByDefault>true</ebsEncryptionByDefault>
  <requestId>bfce35c3-4e0c-48f0-bff6-c4ef096a0f6c</requestId>
</EnableEbsEncryptionByDefaultResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableFastLaunch

When you enable Windows fast launch for a Windows AMI, images are pre-provisioned, using snapshots to launch instances up to 65% faster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableFastLaunch
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9b2940b0-16e1-40fc-86d4-d9dcc2d5e5e7</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### EnableFastSnapshotRestores

Enables fast snapshot restores for the specified snapshots in the specified Availability Zones.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableFastSnapshotRestores
&Version=2016-11-15
&SourceSnapshotId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>AvailabilityZone or AvailabilityZoneId must be specified in the request, but not both.</Message>
    </Error>
  </Errors>
  <RequestID>b9b01b22-d957-43a0-bc3d-41ec7dd4d790</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### EnableImage

Re-enables a disabled AMI.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableImage
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>03e076c5-d890-4a9e-a188-929fca93002d</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### EnableImageBlockPublicAccess

Enables block public access for AMIs at the account level in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableImageBlockPublicAccess
&Version=2016-11-15
&ImageBlockPublicAccessState=block-new-sharing
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableImageBlockPublicAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageBlockPublicAccessState>block-new-sharing</imageBlockPublicAccessState>
  <requestId>d7f6cc53-ff30-4c0e-be55-31c43a1fff86</requestId>
</EnableImageBlockPublicAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableImageDeprecation

Enables deprecation of the specified AMI at the specified date and time.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableImageDeprecation
&Version=2016-11-15
&ImageId=example
&DeprecateAt=2026-11-24T01%3A44%3A46Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>66de2b1d-198b-415b-a7e0-775b2b5b877d</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### EnableImageDeregistrationProtection

Enables deregistration protection for an AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableImageDeregistrationProtection
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation EnableImageDeregistrationProtection is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>26763478-2f08-4ab4-98e8-c9e912ec1115</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableInstanceSqlHaStandbyDetections

Enable Amazon EC2 instances running in an SQL Server High Availability cluster for SQL Server High Availability instance standby detection monitoring.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableInstanceSqlHaStandbyDetections
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5b7659d0-8776-497f-8f1e-01e34de43a0c</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### EnableIpamInternetRegistryAssociation

Enables Resource Public Key Infrastructure (RPKI) on an existing IPAM internet registry association by providing BGP Public Key Infrastructure (BPKI) certificate details.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 255
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableIpamInternetRegistryAssociation
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
&RpkiVersion=example
&ServiceUri=example
&ChildHandle=example
&ParentHandle=example
&ParentBpkiTa=example
&ClientToken=0a3b8832-f30a-4f4c-bb3b-b01f6a4a25ea
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 304
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation EnableIpamInternetRegistryAssociation is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>c12f5e38-f8c3-4e0a-a3d3-56439423d586</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableIpamOrganizationAdminAccount

Enable an Organizations member account as the IPAM admin account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableIpamOrganizationAdminAccount
&Version=2016-11-15
&DelegatedAdminAccountId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 301
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation EnableIpamOrganizationAdminAccount is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>6e4ee059-52ce-41e0-a23d-9a6ee438ad8b</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableIpamPolicy

Enables an IPAM policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableIpamPolicy
&Version=2016-11-15
&IpamPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>85a05eb6-6572-4c38-89ed-c0325a715b6c</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### EnableReachabilityAnalyzerOrganizationSharing

Establishes a trust relationship between Reachability Analyzer and Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableReachabilityAnalyzerOrganizationSharing
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableReachabilityAnalyzerOrganizationSharingResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <returnValue>true</returnValue>
  <requestId>54120359-ab5c-4f68-94c1-bcade905949a</requestId>
</EnableReachabilityAnalyzerOrganizationSharingResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableRouteServerPropagation

Defines which route tables the route server can update with routes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableRouteServerPropagation
&Version=2016-11-15
&RouteServerId=example
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>7bd3d452-8b22-498c-9013-2c79b8bbef80</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### EnableSerialConsoleAccess

Enables access to the EC2 serial console of all instances for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableSerialConsoleAccess
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 239
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableSerialConsoleAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serialConsoleAccessEnabled>true</serialConsoleAccessEnabled>
  <requestId>adcabccd-814a-4d9c-9a03-d767cf284e4d</requestId>
</EnableSerialConsoleAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableSnapshotBlockPublicAccess

Enables or modifies the block public access for snapshots setting at the account level for the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableSnapshotBlockPublicAccess
&Version=2016-11-15
&State=block-all-sharing
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 222
date: Thu, 31 Dec 2026 20:14:19 GMT

<EnableSnapshotBlockPublicAccessResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <state>block-all-sharing</state>
  <requestId>dc66c7ec-6410-4d33-ab80-ca0931e54cae</requestId>
</EnableSnapshotBlockPublicAccessResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableTransitGatewayRouteTablePropagation

Enables the specified attachment to propagate routes to the specified propagation route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableTransitGatewayRouteTablePropagation
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>950e7b23-1667-46c8-a043-5732baf9b00e</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### EnableVgwRoutePropagation

Enables a virtual private gateway (VGW) to propagate routes to the specified route table of a VPC.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableVgwRoutePropagation
&Version=2016-11-15
&GatewayId=example
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnGatewayID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>31a75d67-d890-471d-8987-ecee00e07c95</RequestID>
</Response>
```

`400` `InvalidVpnGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### EnableVolumeIO

Enables I/O operations for a volume that had I/O operations disabled because the data on the volume was potentially inconsistent.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableVolumeIO
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter volumeId is invalid. Expected: &apos;vol-...&apos;.</Message>
    </Error>
  </Errors>
  <RequestID>ea5b9fef-bbf1-480e-864c-74c96abb3ea0</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### EnableVpcClassicLink

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableVpcClassicLink
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 287
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation EnableVpcClassicLink is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>63a82d58-247e-431d-876b-b1c719975267</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableVpcClassicLinkDnsSupport

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableVpcClassicLinkDnsSupport
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation EnableVpcClassicLinkDnsSupport is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>74035341-1e41-4d8c-9af5-aebfbf294d75</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ExportClientVpnClientCertificateRevocationList

Downloads the client certificate revocation list for the specified Client VPN endpoint.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportClientVpnClientCertificateRevocationList
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>4d2b3b82-5d39-426c-921b-2af18a7e41aa</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportClientVpnClientConfiguration

Downloads the contents of the Client VPN endpoint configuration file for the specified Client VPN endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportClientVpnClientConfiguration
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>3b70d2bc-ac54-4ddf-8166-859f3e043e26</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportImage

Exports an Amazon Machine Image (AMI) to a VM file.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportImage
&Version=2016-11-15
&ClientToken=c8624c70-5982-436c-9bde-a31eae9baa92
&DiskImageFormat=VMDK
&ImageId=example
&S3ExportLocation.S3Bucket=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameter</Code>
      <Message>The service role vmimport provided does not exist or does not have sufficient permissions.</Message>
    </Error>
  </Errors>
  <RequestID>b6251787-0ca2-4ffe-a8cf-a589f7014978</RequestID>
</Response>
```

`400` `InvalidParameter`: the placeholder values failed the operation's input validation.

### ExportTransitGatewayRoutes

Exports routes from the specified transit gateway route table to the specified S3 bucket.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportTransitGatewayRoutes
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&S3Bucket=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>3e763428-aeb7-40c2-ad5d-804aca54e780</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### ExportVerifiedAccessInstanceClientConfiguration

Exports the client configuration for a Verified Access instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportVerifiedAccessInstanceClientConfiguration
&Version=2016-11-15
&VerifiedAccessInstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>627e7db3-7264-4c56-a994-3d0583c76a07</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetActiveVpnTunnelStatus

Returns the currently negotiated security parameters for an active VPN tunnel, including IKE version, DH groups, encryption algorithms, and integrity algorithms.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetActiveVpnTunnelStatus
&Version=2016-11-15
&VpnConnectionId=example
&VpnTunnelOutsideIpAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionID.NotFound</Code>
      <Message>The vpn-connection ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>7f9d4a6f-fdb6-477b-9b1d-8a3c9e19bbbe</RequestID>
</Response>
```

`400` `InvalidVpnConnectionID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAllowedImagesSettings

Gets the current state of the Allowed AMIs setting and the list of Allowed AMIs criteria at the account level in the specified Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAllowedImagesSettings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetAllowedImagesSettingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <state>enabled</state>
  <imageCriterionSet></imageCriterionSet>
  <managedBy>account</managedBy>
  <requestId>b1b18c53-bc59-4dc3-bf30-a87cbef001b1</requestId>
</GetAllowedImagesSettingsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAssociatedEnclaveCertificateIamRoles

Returns the IAM roles that are associated with the specified ACM (ACM) certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAssociatedEnclaveCertificateIamRoles
&Version=2016-11-15
&CertificateArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCertificateArn.Malformed</Code>
      <Message>The request must contain a valid certificate arn</Message>
    </Error>
  </Errors>
  <RequestID>e08c6ff6-3881-445a-93e1-9aaf6a17aeaf</RequestID>
</Response>
```

`400` `InvalidCertificateArn.Malformed`: the placeholder values failed the operation's input validation.

### GetAssociatedIpv6PoolCidrs

Gets information about the IPv6 CIDR block associations for a specified IPv6 address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAssociatedIpv6PoolCidrs
&Version=2016-11-15
&PoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpv6PoolID.Malformed</Code>
      <Message>The ipv6pool-ec2 ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>426ded04-25c6-4ff5-910c-281ef5573c3c</RequestID>
</Response>
```

`400` `InvalidIpv6PoolID.Malformed`: the placeholder values failed the operation's input validation.

### GetAwsNetworkPerformanceData

Gets network performance data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAwsNetworkPerformanceData
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter StartTime</Message>
    </Error>
  </Errors>
  <RequestID>8df8998f-33ae-4296-8a4d-f408192777a0</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### GetCapacityManagerAttributes

Retrieves the current configuration and status of EC2 Capacity Manager for your account, including enablement status, Organizations access settings, and data ingestion status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCapacityManagerAttributes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 386
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetCapacityManagerAttributesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityManagerStatus>enabled</capacityManagerStatus>
  <organizationsAccess>false</organizationsAccess>
  <dataExportCount>0</dataExportCount>
  <ingestionStatus>initial-ingestion-in-progress</ingestionStatus>
  <requestId>dce5f95a-10fa-4634-ae85-8b7bd50f2b19</requestId>
</GetCapacityManagerAttributesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetCapacityManagerMetricData

Retrieves capacity usage metrics for your EC2 resources.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCapacityManagerMetricData
&Version=2016-11-15
&MetricName.1=reservation-total-capacity-hrs-vcpu
&StartTime=2026-11-16T12%3A11%3A33Z
&EndTime=2026-11-16T12%3A11%3A33Z
&Period=3600
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>EndTime must be later than StartTime</Message>
    </Error>
  </Errors>
  <RequestID>09d3977b-e775-47e4-9799-2600addd091e</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### GetCapacityManagerMetricDimensions

Retrieves the available dimension values for capacity metrics within a specified time range.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 203
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCapacityManagerMetricDimensions
&Version=2016-11-15
&GroupBy.1=resource-region
&StartTime=2026-11-16T12%3A11%3A33Z
&EndTime=2026-11-16T12%3A11%3A33Z
&MetricName.1=reservation-total-capacity-hrs-vcpu
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>EndTime must be later than StartTime</Message>
    </Error>
  </Errors>
  <RequestID>365db31d-1c04-4d8d-b845-bbfebfb737fe</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### GetCapacityManagerMonitoredTagKeys

Retrieves the tag keys that are currently being monitored by EC2 Capacity Manager.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCapacityManagerMonitoredTagKeys
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 249
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetCapacityManagerMonitoredTagKeysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <capacityManagerTagKeySet></capacityManagerTagKeySet>
  <requestId>595fa373-f9b1-4836-b026-53966ec65ae7</requestId>
</GetCapacityManagerMonitoredTagKeysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetCapacityReservationUsage

Gets usage information about a Capacity Reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCapacityReservationUsage
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>71906774-1e19-469b-9d3f-671f1959f5b7</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### GetClientVpnEndpointAuthorizationPolicy

Describes the authorization policy for a Client VPN endpoint.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetClientVpnEndpointAuthorizationPolicy
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>80e3e28b-ced6-4234-8ef3-65832c20c966</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCoipPoolUsage

Describes the allocations from the specified customer-owned address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCoipPoolUsage
&Version=2016-11-15
&PoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpv4PoolCoipId.Malformed</Code>
      <Message>The coip-pool ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6a75ce4f-514b-44eb-b75e-89974def04ea</RequestID>
</Response>
```

`400` `InvalidIpv4PoolCoipId.Malformed`: the placeholder values failed the operation's input validation.

### GetConsoleOutput

Gets the console output for the specified instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetConsoleOutput
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>a2e49838-93ac-4f55-81c6-afbcd8104e54</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetConsoleScreenshot

Retrieve a JPG-format screenshot of a running instance to help with troubleshooting.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetConsoleScreenshot
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>e62e80fd-cbdd-4a79-afc9-107e55592bb1</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetDeclarativePoliciesReportSummary

Retrieves a summary of the account status report.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDeclarativePoliciesReportSummary
&Version=2016-11-15
&ReportId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 304
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidDeclarativePoliciesReportId.NotFound</Code>
      <Message>The declarative-policies-report ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>f5b3a3ca-f86f-4f27-b848-d6252cd1cf55</RequestID>
</Response>
```

`400` `InvalidDeclarativePoliciesReportId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDefaultCreditSpecification

Describes the default credit option for CPU usage of a burstable performance instance family.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDefaultCreditSpecification
&Version=2016-11-15
&InstanceFamily=t2
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 373
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetDefaultCreditSpecificationResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceFamilyCreditSpecification xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <instanceFamily>t2</instanceFamily>
    <cpuCredits>standard</cpuCredits>
  </instanceFamilyCreditSpecification>
  <requestId>0a6a679f-89d5-450f-9e02-4ef47a151846</requestId>
</GetDefaultCreditSpecificationResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetEbsDefaultKmsKeyId

Describes the default KMS key for EBS encryption by default for your account in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEbsDefaultKmsKeyId
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetEbsDefaultKmsKeyId is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>99f03868-e268-4e29-bc61-cd99f0856fce</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetEbsEncryptionByDefault

Describes whether EBS encryption by default is enabled for your account in the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEbsEncryptionByDefault
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 231
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetEbsEncryptionByDefaultResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ebsEncryptionByDefault>true</ebsEncryptionByDefault>
  <requestId>813c3c15-706c-4e91-931f-072943c636a4</requestId>
</GetEbsEncryptionByDefaultResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetEnabledIpamPolicy

Gets the enabled IPAM policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEnabledIpamPolicy
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 212
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetEnabledIpamPolicyResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipamPolicyEnabled>false</ipamPolicyEnabled>
  <requestId>35d72a9e-7d78-4f3d-b822-5eccb7a411ab</requestId>
</GetEnabledIpamPolicyResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetFlowLogsIntegrationTemplate

Generates a CloudFormation template that streamlines and automates the integration of VPC flow logs with Amazon Athena.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetFlowLogsIntegrationTemplate
&Version=2016-11-15
&FlowLogId=example
&ConfigDeliveryS3DestinationArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the IntegrateServices parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>afba7ee3-039f-4771-bdac-cdb04ae4e4d7</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### GetGroupsForCapacityReservation

Lists the resource groups to which a Capacity Reservation has been added.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGroupsForCapacityReservation
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>140b4005-9733-469b-a510-ea61a70583d8</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### GetHostReservationPurchasePreview

Preview a reservation purchase with configurations that match those of your Dedicated Host.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHostReservationPurchasePreview
&Version=2016-11-15
&HostIdSet.1=example
&OfferingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidHostId.Malformed</Code>
      <Message>The specified Dedicated host IDs [&apos;example&apos;] are not valid.</Message>
    </Error>
  </Errors>
  <RequestID>48bfabdc-d588-476f-83fd-96c0f0a6992a</RequestID>
</Response>
```

`400` `InvalidHostId.Malformed`: the placeholder values failed the operation's input validation.

### GetImageAncestry

Retrieves the ancestry chain of the specified AMI, tracing its lineage back to the root AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetImageAncestry
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>4e1c9ccd-b9bc-44e7-96d0-57ba905db928</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### GetImageBlockPublicAccessState

Gets the current state of block public access for AMIs at the account level in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetImageBlockPublicAccessState
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetImageBlockPublicAccessStateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageBlockPublicAccessState>block-new-sharing</imageBlockPublicAccessState>
  <managedBy>account</managedBy>
  <requestId>5c850797-4f03-4797-bbe4-8cec9841d4af</requestId>
</GetImageBlockPublicAccessStateResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInstanceMetadataDefaults

Gets the default instance metadata service (IMDS) settings that are set at the account level in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceMetadataDefaults
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetInstanceMetadataDefaultsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <accountLevel xmlns="http://ec2.amazonaws.com/doc/2016-11-15"></accountLevel>
  <requestId>42a49591-b779-4ea0-88a0-0937483b3c70</requestId>
</GetInstanceMetadataDefaultsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInstanceTpmEkPub

Gets the public endorsement key associated with the Nitro Trusted Platform Module (NitroTPM) for the specified instance.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceTpmEkPub
&Version=2016-11-15
&InstanceId=example
&KeyType=rsa-2048
&KeyFormat=der
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>905d4733-e8be-44d5-a316-bf4dded2fe85</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetInstanceTypesFromInstanceRequirements

Returns a list of instance types with the specified instance attributes.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 189
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceTypesFromInstanceRequirements
&Version=2016-11-15
&ArchitectureType.1=i386
&VirtualizationType.1=hvm
&InstanceRequirements.VCpuCount.Min=1
&InstanceRequirements.MemoryMiB.Min=1
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 543
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetInstanceTypesFromInstanceRequirementsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instanceTypeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceType>c1.medium</instanceType>
    </item>
    <item>
      <instanceType>c3.large</instanceType>
    </item>
    <item>
      <instanceType>m1.medium</instanceType>
… (10 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInstanceUefiData

A binary representation of the UEFI variable store.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceUefiData
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>412e4cc8-9217-4186-9314-cd10b6b2e493</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamAddressHistory

Retrieve historical information about a CIDR within an IPAM scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamAddressHistory
&Version=2016-11-15
&Cidr=example
&IpamScopeId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamAddressHistory is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>e5caccac-c309-4d27-8cd3-939ca4570912</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamDiscoveredAccounts

Gets IPAM discovered accounts.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamDiscoveredAccounts
&Version=2016-11-15
&IpamResourceDiscoveryId=example
&DiscoveryRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>10b6b194-2ba9-47c4-9df0-73601b7e3617</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamDiscoveredPublicAddresses

Gets the public IP addresses that have been discovered by IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamDiscoveredPublicAddresses
&Version=2016-11-15
&IpamResourceDiscoveryId=example
&AddressRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>026b6843-388e-4aaa-97c8-170a9445342f</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamDiscoveredResourceCidrs

Returns the resource CIDRs that are monitored as part of a resource discovery.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamDiscoveredResourceCidrs
&Version=2016-11-15
&IpamResourceDiscoveryId=example
&ResourceRegion=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamDiscoveredResourceCidrs is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>bf185aa2-f211-4b62-9ec7-e688aeb1e92a</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamDiscoveredRoutes

Retrieves Border Gateway Protocol (BGP) routes discovered by IPAM resource discovery for a specified Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamDiscoveredRoutes
&Version=2016-11-15
&IpamResourceDiscoveryId=example
&ResourceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>0b52b02d-ee18-4517-9692-74c267945591</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamInternetRegistryAssociationAsns

Retrieves Autonomous System Numbers (ASNs) registered with an internet registry for an IPAM internet registry association.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamInternetRegistryAssociationAsns
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamInternetRegistryAssociationId.Malformed</Code>
      <Message>The ipam-internet-registry-association ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>eed3bdd5-c75e-43b9-9777-be2080fd8125</RequestID>
</Response>
```

`400` `InvalidIpamInternetRegistryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamInternetRegistryAssociationCidrs

Retrieves IP address CIDRs registered with an internet registry for an IPAM internet registry association.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamInternetRegistryAssociationCidrs
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 316
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamInternetRegistryAssociationId.Malformed</Code>
      <Message>The ipam-internet-registry-association ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5428b051-1370-4911-8eba-e894dfe86ff3</RequestID>
</Response>
```

`400` `InvalidIpamInternetRegistryAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamPolicyAllocationRules

Gets the allocation rules for an IPAM policy.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPolicyAllocationRules
&Version=2016-11-15
&IpamPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>70b93a2d-603f-49b3-82b7-8007baf0f673</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamPolicyOrganizationTargets

Gets the Amazon Web Services Organizations targets for an IPAM policy.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPolicyOrganizationTargets
&Version=2016-11-15
&IpamPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>53146ef4-601c-425e-81cb-113047e99db4</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamPoolAllocations

Get a list of all the CIDR allocations in an IPAM pool.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPoolAllocations
&Version=2016-11-15
&IpamPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b8908149-79b4-4724-a586-573dff4a17fe</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamPoolCidrs

Get the CIDRs provisioned to an IPAM pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPoolCidrs
&Version=2016-11-15
&IpamPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>528b684c-a900-479d-910b-d9548833501c</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamPrefixListResolverRules

Retrieves the CIDR selection rules for an IPAM prefix list resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPrefixListResolverRules
&Version=2016-11-15
&IpamPrefixListResolverId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamPrefixListResolverRules is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>3a1d207e-c84b-42f7-90a2-a25928f63162</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamPrefixListResolverVersionEntries

Retrieves the CIDR entries for a specific version of an IPAM prefix list resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPrefixListResolverVersionEntries
&Version=2016-11-15
&IpamPrefixListResolverId=example
&IpamPrefixListResolverVersion=1
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 306
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamPrefixListResolverVersionEntries is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>1eddc80c-ee0a-4dd0-8790-2f21f72fd8b8</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamPrefixListResolverVersions

Retrieves version information for an IPAM prefix list resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamPrefixListResolverVersions
&Version=2016-11-15
&IpamPrefixListResolverId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 300
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamPrefixListResolverVersions is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>62ed8cf2-a9e3-4928-855e-43a23be6e306</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamResourceCidrs

Returns resource CIDRs managed by IPAM in a given scope.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamResourceCidrs
&Version=2016-11-15
&IpamScopeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamScopeId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>f4240c8f-7f8e-4dfe-95e0-4664a3772557</RequestID>
</Response>
```

`400` `InvalidIpamScopeId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamRouteOriginAuthorizations

Retrieves the current Route Origin Authorizations (ROAs) published to the RPKI for an IPAM internet registry association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamRouteOriginAuthorizations
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 299
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamRouteOriginAuthorizations is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>81c2bc69-5b9b-46bb-b330-9f890d799210</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamRouteProtectionFindings

Retrieves route protection findings for an IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamRouteProtectionFindings
&Version=2016-11-15
&IpamId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>24a05e1b-e224-4ee6-9d8c-66a933e8d55d</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### GetIpamRoutingPolicyRegistrationDeltas

Retrieves the history of routing policy registration changes for an IPAM internet registry association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamRoutingPolicyRegistrationDeltas
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 305
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamRoutingPolicyRegistrationDeltas is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>70055fe3-9530-445f-a7c9-dc414bcf8edc</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIpamRoutingPolicyRegistrations

Retrieves routing policy registrations for an IPAM internet registry association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetIpamRoutingPolicyRegistrations
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 300
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation GetIpamRoutingPolicyRegistrations is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>98146e41-e03a-4ce0-bcfc-69e53bf54ef5</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetLaunchTemplateData

Retrieves the configuration data of the specified instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetLaunchTemplateData
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>d4fa1d33-8573-4689-8acc-ff968fb861a6</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetManagedPrefixListAssociations

Gets information about the resources that are associated with the specified managed prefix list.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetManagedPrefixListAssociations
&Version=2016-11-15
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9ab0c5b0-4058-4044-8b24-70ca65e64654</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### GetManagedPrefixListEntries

Gets information about the entries for a specified managed prefix list.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetManagedPrefixListEntries
&Version=2016-11-15
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b89b1e76-e09b-4ebc-9e34-efe8f752fa4b</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### GetManagedResourceVisibility

Retrieves the managed resource visibility configuration for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetManagedResourceVisibility
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 303
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetManagedResourceVisibilityResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <visibility xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <defaultVisibility>visible</defaultVisibility>
  </visibility>
  <requestId>14499ade-b604-40c9-8893-44477cb687ea</requestId>
</GetManagedResourceVisibilityResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetNetworkInsightsAccessScopeAnalysisFindings

Gets the findings for the specified Network Access Scope analysis.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetNetworkInsightsAccessScopeAnalysisFindings
&Version=2016-11-15
&NetworkInsightsAccessScopeAnalysisId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAccessScopeAnalysisId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>02b1796d-0f9b-4fd7-822d-b7b09575bbad</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### GetNetworkInsightsAccessScopeContent

Gets the content for the specified Network Access Scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetNetworkInsightsAccessScopeContent
&Version=2016-11-15
&NetworkInsightsAccessScopeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAccessScopeId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>95c002f6-8f01-4d1f-bb9d-e217dc3f0d6a</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### GetPasswordData

Retrieves the encrypted administrator password for a running Windows instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPasswordData
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>44f5a1f2-8388-4307-b618-203b701628e7</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### GetReservedInstancesExchangeQuote

Returns a quote and exchange information for exchanging one or more specified Convertible Reserved Instances for a new Convertible Reserved Instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetReservedInstancesExchangeQuote
&Version=2016-11-15
&ReservedInstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidReservedInstancesID.NotFound</Code>
      <Message>The reserved-instances ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>96f2bc7b-16c6-495e-b580-a644a68dace1</RequestID>
</Response>
```

`400` `InvalidReservedInstancesID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRouteServerAssociations

Gets information about the associations for the specified route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRouteServerAssociations
&Version=2016-11-15
&RouteServerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>3612b401-36dd-4dbb-a2c1-31940dbef0ef</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### GetRouteServerPropagations

Gets information about the route propagations for the specified route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRouteServerPropagations
&Version=2016-11-15
&RouteServerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>6fb78f7b-de88-46ed-8398-792b667584a9</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### GetRouteServerRoutingDatabase

Gets the routing database for the specified route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRouteServerRoutingDatabase
&Version=2016-11-15
&RouteServerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteServerId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>a54243b3-cfe7-418a-bec5-de3c451500d5</RequestID>
</Response>
```

`400` `InvalidRouteServerId.Malformed`: the placeholder values failed the operation's input validation.

### GetSecurityGroupsForVpc

Gets security groups that can be associated by the Amazon Web Services account making the request with network interfaces in the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSecurityGroupsForVpc
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcId.Malformed</Code>
      <Message>The vpc ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5e18e0e1-9e9b-4676-b5dd-3d0ab12187c5</RequestID>
</Response>
```

`400` `InvalidVpcId.Malformed`: the placeholder values failed the operation's input validation.

### GetSerialConsoleAccessStatus

Retrieves the access status of your account to the EC2 serial console of all instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSerialConsoleAccessStatus
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 275
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetSerialConsoleAccessStatusResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <serialConsoleAccessEnabled>true</serialConsoleAccessEnabled>
  <managedBy>account</managedBy>
  <requestId>a148c5df-dba9-4866-b5bc-a7d79412d9cb</requestId>
</GetSerialConsoleAccessStatusResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetSnapshotBlockPublicAccessState

Gets the current state of block public access for snapshots setting for the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSnapshotBlockPublicAccessState
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetSnapshotBlockPublicAccessStateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <state>block-all-sharing</state>
  <managedBy>account</managedBy>
  <requestId>cea3fdb8-2ea0-46bc-81b3-6e3093611f3b</requestId>
</GetSnapshotBlockPublicAccessStateResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetSpotPlacementScores

Calculates the Spot placement score for a Region or Availability Zone based on the specified target capacity and compute requirements.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSpotPlacementScores
&Version=2016-11-15
&TargetCapacity=1
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 850
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetSpotPlacementScoresResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <spotPlacementScoreSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <region>af-south-1</region>
      <score>10</score>
    </item>
    <item>
      <region>ap-east-1</region>
      <score>10</score>
    </item>
… (35 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetSubnetCidrReservations

Gets information about the subnet CIDR reservations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSubnetCidrReservations
&Version=2016-11-15
&SubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnetID.NotFound</Code>
      <Message>The subnet ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>7fe6188e-4a57-47da-ac5e-fa673c98bcdb</RequestID>
</Response>
```

`400` `InvalidSubnetID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTransitGatewayAttachmentPropagations

Lists the route tables to which the specified resource attachment propagates routes.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayAttachmentPropagations
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>ef2c8cc3-fe4e-430b-8740-b39525dd5c08</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayMeteringPolicyEntries

Retrieves the entries for a transit gateway metering policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayMeteringPolicyEntries
&Version=2016-11-15
&TransitGatewayMeteringPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMeteringPolicyIdMalformedException</Code>
      <Message>The transit-gateway-metering-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>01e9778c-e55d-480a-af2a-0c6921601e1e</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMeteringPolicyIdMalformedException`: the placeholder values failed the operation's input validation.

### GetTransitGatewayMulticastDomainAssociations

Gets information about the associations for the transit gateway multicast domain.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayMulticastDomainAssociations
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>775c36c8-80c0-4f9c-aaa6-04c8b71116cc</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayPolicyTableAssociations

Gets a list of the transit gateway policy table associations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayPolicyTableAssociations
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>48a94262-3961-4fd0-8e6e-d4fc2437d011</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayPolicyTableEntries

Returns a list of transit gateway policy table entries.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayPolicyTableEntries
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>96f51290-20e3-4bef-b70f-8325be2d3b40</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayPrefixListReferences

Gets information about the prefix list references in a specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayPrefixListReferences
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>83730b5b-2807-4a8f-ad89-243bf182d8e4</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayRouteTableAssociations

Gets information about the associations for the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayRouteTableAssociations
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>6abc2c22-a179-4be5-b89d-a80fd5e028eb</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### GetTransitGatewayRouteTablePropagations

Gets information about the route table propagations for the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayRouteTablePropagations
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>556f2e1b-cc83-4847-b6e7-06d732f44134</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### GetVerifiedAccessEndpointPolicy

Get the Verified Access policy associated with the endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVerifiedAccessEndpointPolicy
&Version=2016-11-15
&VerifiedAccessEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessEndpointId.NotFound</Code>
      <Message>The verified-access-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>03578fc9-c37a-4547-8b7b-4ebc0faf621c</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVerifiedAccessEndpointTargets

Gets the targets for the specified network CIDR endpoint for Verified Access.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVerifiedAccessEndpointTargets
&Version=2016-11-15
&VerifiedAccessEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessEndpointId.NotFound</Code>
      <Message>The verified-access-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>40c38ccb-6abe-4d6b-b13c-50c392c48239</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVerifiedAccessGroupPolicy

Shows the contents of the Verified Access policy associated with the group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVerifiedAccessGroupPolicy
&Version=2016-11-15
&VerifiedAccessGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessGroupId.NotFound</Code>
      <Message>The verified-access-group ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>143b86a6-c060-4db7-a562-64cf48d7a9fd</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessGroupId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpcResourcesBlockingEncryptionEnforcement

Gets information about resources in a VPC that are blocking encryption enforcement.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVpcResourcesBlockingEncryptionEnforcement
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>d998e2fa-4a43-4152-bf15-323cd399c825</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpnConnectionDeviceSampleConfiguration

Download an Amazon Web Services-provided sample configuration file to be used with the customer gateway device specified for your Site-to-Site VPN connection.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVpnConnectionDeviceSampleConfiguration
&Version=2016-11-15
&VpnConnectionId=example
&VpnConnectionDeviceTypeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 351
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter vpnConnectionDeviceTypeId is invalid. Expected: a device identifier reported by GetVpnConnectionDeviceTypes.</Message>
    </Error>
  </Errors>
  <RequestID>9ac21abb-6407-46ed-8a7d-b4ecb3cd1fef</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### GetVpnConnectionDeviceTypes

Obtain a list of customer gateway devices for which sample configuration files can be provided.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVpnConnectionDeviceTypes
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 5948
date: Thu, 31 Dec 2026 20:14:19 GMT

<GetVpnConnectionDeviceTypesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnConnectionDeviceTypeSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <vpnConnectionDeviceTypeId>6edf2732</vpnConnectionDeviceTypeId>
      <vendor>AXGate</vendor>
      <platform>NF</platform>
      <software>aos 3.2+</software>
    </item>
    <item>
      <vpnConnectionDeviceTypeId>6a442cdf</vpnConnectionDeviceTypeId>
… (205 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetVpnTunnelReplacementStatus

Get details of available tunnel endpoint maintenance.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetVpnTunnelReplacementStatus
&Version=2016-11-15
&VpnConnectionId=example
&VpnTunnelOutsideIpAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionId</Code>
      <Message>The specified VpnConnection (example) for owner (000000000000) does not exist</Message>
    </Error>
  </Errors>
  <RequestID>e70f2964-2dc4-415c-86ac-e6c2ec0dd2aa</RequestID>
</Response>
```

`400` `InvalidVpnConnectionId`: the placeholder values failed the operation's input validation.

### ImportClientVpnClientCertificateRevocationList

Uploads a client certificate revocation list to the specified Client VPN endpoint.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportClientVpnClientCertificateRevocationList
&Version=2016-11-15
&ClientVpnEndpointId=example
&CertificateRevocationList=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>79258867-98ae-4b1f-8665-f49284b7a7a5</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ImportImage

To import your virtual machines (VMs) with a console-based experience, you can use the Import virtual machine images to Amazon Web Services template in the Migration Hub Orchestrator console .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportImage
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 266
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>diskContainers must name at least one disk image to import</Message>
    </Error>
  </Errors>
  <RequestID>8a3518b8-b300-475b-ba6c-9abb8a2152fe</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ImportInstance

We recommend that you use the ImportImage API instead.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportInstance
&Version=2016-11-15
&Platform=Windows
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 281
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ImportInstance is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>87009b9d-d58c-4cd6-a981-8ae83a1d4f97</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ImportKeyPair

Imports the public key from an RSA or ED25519 key pair that you created using a third-party tool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportKeyPair
&Version=2016-11-15
&KeyName=example
&PublicKeyMaterial=ZXhhbXBsZQ%3D%3D
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 254
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidKey.Format</Code>
      <Message>Key is not in valid OpenSSH public key format</Message>
    </Error>
  </Errors>
  <RequestID>4515f683-cdd8-465d-ba48-89961d71fd2a</RequestID>
</Response>
```

`400` `InvalidKey.Format`: the placeholder values failed the operation's input validation.

### ImportSnapshot

Imports a disk into an EBS snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportSnapshot
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>diskContainer must name the disk image to import</Message>
    </Error>
  </Errors>
  <RequestID>506e4825-3b26-46c1-b699-f7df40ffcf3d</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ImportVolume

This API action supports only single-volume VMs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportVolume
&Version=2016-11-15
&Image.Format=VMDK
&Image.Bytes=1
&Image.ImportManifestUrl=example
&Volume.Size=1
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ImportVolume is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>244fd41a-97bf-4187-9cf5-20fb6a06312a</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListImagesInRecycleBin

Lists one or more AMIs that are currently in the Recycle Bin.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListImagesInRecycleBin
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Thu, 31 Dec 2026 20:14:19 GMT

<ListImagesInRecycleBinResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <imageSet></imageSet>
  <requestId>88dc5b03-cc06-47e2-ad7b-601511ec8834</requestId>
</ListImagesInRecycleBinResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSnapshotsInRecycleBin

Lists one or more snapshots that are currently in the Recycle Bin.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSnapshotsInRecycleBin
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 205
date: Thu, 31 Dec 2026 20:14:19 GMT

<ListSnapshotsInRecycleBinResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <snapshotSet></snapshotSet>
  <requestId>8de38c26-4050-48b8-9963-c9ab55cbe619</requestId>
</ListSnapshotsInRecycleBinResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListVolumesInRecycleBin

Lists one or more volumes that are currently in the Recycle Bin.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListVolumesInRecycleBin
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Thu, 31 Dec 2026 20:14:19 GMT

<ListVolumesInRecycleBinResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <volumeSet></volumeSet>
  <requestId>396a9d4e-cb4e-480b-91c9-f5dce1264542</requestId>
</ListVolumesInRecycleBinResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### LockSnapshot

Locks an Amazon EBS snapshot in either governance or compliance mode to protect it against accidental or malicious deletions for a specific duration.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=LockSnapshot
&Version=2016-11-15
&SnapshotId=example
&LockMode=compliance
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>You must specify either ExpirationDate or LockDuration in the request, but not both.</Message>
    </Error>
  </Errors>
  <RequestID>3a1114ad-a0a5-4aaf-82e1-a1780e23628b</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyAccountVpcEncryptionControl

Modifies the account-level VPC Encryption Control configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyAccountVpcEncryptionControl
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 822
date: Thu, 31 Dec 2026 20:14:19 GMT

<ModifyAccountVpcEncryptionControlResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <accountVpcEncryptionControl xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>default-state</state>
    <mode>unmanaged</mode>
    <exclusions>
      <internetGateway>disabled</internetGateway>
      <egressOnlyInternetGateway>disabled</egressOnlyInternetGateway>
      <natGateway>disabled</natGateway>
      <virtualPrivateGateway>disabled</virtualPrivateGateway>
      <vpcPeering>disabled</vpcPeering>
… (10 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ModifyAddressAttribute

Modifies an attribute of the specified Elastic IP address.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyAddressAttribute
&Version=2016-11-15
&AllocationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter DomainName</Message>
    </Error>
  </Errors>
  <RequestID>d1bc0714-51b6-4dea-8aae-f67c3d46dbeb</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyApplicationStatusCheck

Modifies an existing application status check.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyApplicationStatusCheck
&Version=2016-11-15
&ApplicationStatusCheckId=example
&ClientToken=7a49f0df-329a-442a-b2b2-a69d94a8e192
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidApplicationStatusCheckId.Malformed</Code>
      <Message>The application-status-check ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>55460b8b-12fe-4fd4-946d-9a1b0ccfaa46</RequestID>
</Response>
```

`400` `InvalidApplicationStatusCheckId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyAvailabilityZoneGroup

Changes the opt-in status of the specified zone group for your account.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyAvailabilityZoneGroup
&Version=2016-11-15
&GroupName=example
&OptInStatus=opted-in
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 255
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAZGroup.NotFound</Code>
      <Message>Invalid Availability Zone group provided</Message>
    </Error>
  </Errors>
  <RequestID>2a37fc09-7667-4ec7-91fd-dec365faed91</RequestID>
</Response>
```

`400` `InvalidAZGroup.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCapacityReservation

Modifies a Capacity Reservation's capacity, instance eligibility, and the conditions under which it is to be released.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCapacityReservation
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>5391da30-f2ed-467c-a74b-b63b5cf7aa33</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyCapacityReservationFleet

Modifies a Capacity Reservation Fleet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCapacityReservationFleet
&Version=2016-11-15
&CapacityReservationFleetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 297
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationFleetId.Malformed</Code>
      <Message>Capacity Reservation Fleet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>e428c436-2f55-4cbb-ab0e-a6ddaec905b5</RequestID>
</Response>
```

`400` `InvalidCapacityReservationFleetId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyClientVpnEndpoint

Modifies the specified Client VPN endpoint.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyClientVpnEndpoint
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>17f53a35-7ebb-4373-b3af-401f1623ca49</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyClientVpnEndpointAuthorizationPolicy

Creates or updates the authorization policy for a Client VPN endpoint.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyClientVpnEndpointAuthorizationPolicy
&Version=2016-11-15
&ClientVpnEndpointId=example
&ClientToken=c122770e-2349-4df8-9bc4-9ba2c1b977a2
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidClientVpnEndpointId.NotFound</Code>
      <Message>Endpoint example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>ce001501-3806-4af5-be10-7a7ed84226f7</RequestID>
</Response>
```

`400` `InvalidClientVpnEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDefaultCreditSpecification

Modifies the default credit option for CPU usage of burstable performance instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDefaultCreditSpecification
&Version=2016-11-15
&InstanceFamily=t2
&CpuCredits=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 319
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The CpuCredits parameter requires a value of either Standard or Unlimited. Change the value and try again.</Message>
    </Error>
  </Errors>
  <RequestID>18e4feb4-9543-473e-ad9a-bd8a5775b397</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyEbsDefaultKmsKeyId

Changes the default KMS key for EBS encryption by default for your account in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyEbsDefaultKmsKeyId
&Version=2016-11-15
&KmsKeyId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyEbsDefaultKmsKeyId is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>2b903fc9-349c-472b-8877-ba3bd7ec27c3</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyFleet

Modifies the specified EC2 Fleet.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyFleet
&Version=2016-11-15
&FleetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFleetId.Malformed</Code>
      <Message>The fleet ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>1038cbff-f576-4dec-abab-c2b5230857eb</RequestID>
</Response>
```

`400` `InvalidFleetId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyFpgaImageAttribute

Modifies the specified attribute of the specified Amazon FPGA Image (AFI).

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyFpgaImageAttribute
&Version=2016-11-15
&FpgaImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFpgaImageID.Malformed</Code>
      <Message>Image ID &apos;example&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>b7f2c6ff-7dd2-4404-8859-e67b6a627654</RequestID>
</Response>
```

`400` `InvalidFpgaImageID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyHosts

Modify the auto-placement setting of a Dedicated Host.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyHosts
&Version=2016-11-15
&HostId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 323
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter autoPlacement, hostRecovery, hostMaintenance, instanceType or instanceFamily</Message>
    </Error>
  </Errors>
  <RequestID>03acae1c-7bc9-491e-a082-78a227901e43</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyIdFormat

Modifies the ID format for the specified resource on a per-Region basis.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIdFormat
&Version=2016-11-15
&Resource=example
&UseLongIds=false
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 281
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyIdFormat is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>89fba396-cdf3-4c20-ab51-681e20f48e6c</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyIdentityIdFormat

Modifies the ID format of a resource for a specified IAM user, IAM role, or the root user for an account; or all IAM users, IAM roles, and the root user for an account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIdentityIdFormat
&Version=2016-11-15
&Resource=example
&UseLongIds=false
&PrincipalArn=arn%3Aaws%3Aec2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 285
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTargetArn.Unknown</Code>
      <Message>Invalid TargetArn: arn:aws:ec2:us-east-1:000000000000:example/example</Message>
    </Error>
  </Errors>
  <RequestID>1defddd9-556f-4632-92ff-638ff2e3de6f</RequestID>
</Response>
```

`400` `InvalidTargetArn.Unknown`.

### ModifyImageAttribute

Modifies the specified attribute of the specified AMI.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyImageAttribute
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>adcc7467-71ea-4895-bf91-cbe285042c12</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyInstanceAttribute

Modifies the specified attribute of the specified instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceAttribute
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>9d15c987-540a-46cc-8c91-dff16dc78121</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyInstanceCapacityReservationAttributes

Modifies the Capacity Reservation settings for a stopped instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceCapacityReservationAttributes
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 303
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the CapacityReservationSpecification parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>1a4e9bb6-e234-4928-adea-516bfcd1172f</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyInstanceConnectEndpoint

Modifies the specified EC2 Instance Connect Endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceConnectEndpoint
&Version=2016-11-15
&InstanceConnectEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 265
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceConnectEndpointId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>67c446df-c74e-4375-87ba-24fc22eb74a8</RequestID>
</Response>
```

`400` `InvalidInstanceConnectEndpointId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceCpuOptions

By default, all vCPUs for the instance type are active when you launch an instance.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceCpuOptions
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 314
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain at least one of the parameters CoreCount, ThreadsPerCore and NestedVirtualization</Message>
    </Error>
  </Errors>
  <RequestID>aeb6d2c9-6341-46a4-8339-8b9029b2fb31</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyInstanceCreditSpecification

Modifies the credit option for CPU usage on a running or stopped burstable performance instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceCreditSpecification
&Version=2016-11-15
&InstanceCreditSpecification.1.InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>c0da5f4e-8c47-40cc-a468-260c78a62cfe</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceEventStartTime

Modifies the start time for a scheduled Amazon EC2 instance event.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceEventStartTime
&Version=2016-11-15
&InstanceId=example
&InstanceEventId=example
&NotBefore=2026-11-24T01%3A44%3A47Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>965237fe-0da0-4635-9f01-3ec17c5dc502</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceEventWindow

Modifies the specified event window.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceEventWindow
&Version=2016-11-15
&InstanceEventWindowId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 261
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceEventWindowId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>2943accc-51ab-4d9c-8aa7-f23a77f4e797</RequestID>
</Response>
```

`400` `InvalidInstanceEventWindowId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceMaintenanceOptions

Modifies the recovery behavior of your instance to disable simplified automatic recovery or set the recovery behavior to default.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceMaintenanceOptions
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>ba103616-133e-4e48-9f11-67c6e4355b44</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceMetadataDefaults

Modifies the default instance metadata service (IMDS) settings at the account level in the specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceMetadataDefaults
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 344
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must name a setting to modify: httpTokens, httpPutResponseHopLimit, httpEndpoint, instanceMetadataTags or httpTokensEnforced</Message>
    </Error>
  </Errors>
  <RequestID>34881c2f-f3cc-4149-a17e-ddcc012b0e21</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyInstanceMetadataOptions

Modify the instance metadata parameters on a running or stopped instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceMetadataOptions
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>b2571758-4a81-4d5f-a022-c88643075847</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstanceNetworkPerformanceOptions

Change the configuration of the network performance options for an existing instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstanceNetworkPerformanceOptions
&Version=2016-11-15
&InstanceId=example
&BandwidthWeighting=default
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>799ccc57-5892-4706-9697-8704eaa61d7c</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyInstancePlacement

Modifies the placement attributes for a specified instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyInstancePlacement
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain at least one of the parameters affinity, hostId, tenancy or groupName</Message>
    </Error>
  </Errors>
  <RequestID>d8508af2-0d75-4366-b8a3-53b931db0eda</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyIpam

Modify the configurations of an IPAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpam
&Version=2016-11-15
&IpamId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>77b14fb8-64be-4373-8029-9ecba550c27e</RequestID>
</Response>
```

`400` `InvalidIpamId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamPolicyAllocationRules

Modifies the allocation rules in an IPAM policy.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamPolicyAllocationRules
&Version=2016-11-15
&IpamPolicyId=example
&Locale=example
&ResourceType=alb
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 272
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPolicyId.Malformed</Code>
      <Message>The ipam-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a71d6d1e-f391-45c3-b35f-e5244161c80a</RequestID>
</Response>
```

`400` `InvalidIpamPolicyId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamPool

Modify the configurations of an IPAM pool.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamPool
&Version=2016-11-15
&IpamPoolId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>0a586e50-fc59-4f97-8bc4-8cffdf1989bd</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamPoolAllocation

Modifies the description of an IPAM pool allocation.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamPoolAllocation
&Version=2016-11-15
&IpamPoolAllocationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolAllocationId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>32880b09-1db9-48f0-9b59-ca9e2e2bed74</RequestID>
</Response>
```

`400` `InvalidIpamPoolAllocationId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamPrefixListResolver

Modifies an IPAM prefix list resolver.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamPrefixListResolver
&Version=2016-11-15
&IpamPrefixListResolverId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 299
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPrefixListResolverId.NotFound</Code>
      <Message>The ipam-prefix-list-resolver ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>0f2ada8c-8605-4135-969e-acc007add057</RequestID>
</Response>
```

`400` `InvalidIpamPrefixListResolverId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyIpamPrefixListResolverTarget

Modifies an IPAM prefix list resolver target.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamPrefixListResolverTarget
&Version=2016-11-15
&IpamPrefixListResolverTargetId=example
&ClientToken=54a34eeb-5100-465e-a217-12ad24cf70fd
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 312
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPrefixListResolverTargetId.NotFound</Code>
      <Message>The ipam-prefix-list-resolver-target ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>51de1914-4229-4512-a8b3-441ba7012d71</RequestID>
</Response>
```

`400` `InvalidIpamPrefixListResolverTargetId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyIpamResourceCidr

Modify a resource CIDR.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamResourceCidr
&Version=2016-11-15
&ResourceId=example
&ResourceCidr=example
&ResourceRegion=example
&CurrentIpamScopeId=example
&Monitored=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamScopeId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>ca58b847-ded5-4437-93d7-e68e0f561bac</RequestID>
</Response>
```

`400` `InvalidIpamScopeId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamResourceDiscovery

Modifies a resource discovery.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamResourceDiscovery
&Version=2016-11-15
&IpamResourceDiscoveryId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamResourceDiscoveryId.Malformed</Code>
      <Message>The ipam-resource-discovery ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>30920f07-4ceb-473e-9c8a-5b77d11d04d8</RequestID>
</Response>
```

`400` `InvalidIpamResourceDiscoveryId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyIpamRoutingPolicyRegistration

Modifies an existing routing policy registration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamRoutingPolicyRegistration
&Version=2016-11-15
&IpamInternetRegistryAssociationId=example
&Cidr=example
&Asn.1=example
&ClientToken=03e59d78-3c6f-44e4-8a1a-88ea1d7c908b
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter cidr is invalid. This is not a valid CIDR block.</Message>
    </Error>
  </Errors>
  <RequestID>34c749e5-8276-45e2-95f3-de241e06c684</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyIpamScope

Modify an IPAM scope.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpamScope
&Version=2016-11-15
&IpamScopeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamScopeId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>6595c51a-306b-4acb-9ae7-4b4bc31412e5</RequestID>
</Response>
```

`400` `InvalidIpamScopeId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyLaunchTemplate

Modifies a launch template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLaunchTemplate
&Version=2016-11-15
&ClientToken=ac685b96-1653-4d2f-9e21-090b1b80864c
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 306
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter LaunchTemplateId or the parameter LaunchTemplateName</Message>
    </Error>
  </Errors>
  <RequestID>7c38749b-799c-4122-a232-7a5b9478b820</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyLocalGatewayRoute

Modifies the specified local gateway route.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLocalGatewayRoute
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>f7112f63-04b3-40cd-a8ec-f8a638ef7ff0</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyManagedPrefixList

Modifies the specified managed prefix list.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyManagedPrefixList
&Version=2016-11-15
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>1694904f-c1ba-4b7a-a563-7c9595582282</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyManagedResourceVisibility

Modifies the managed resource visibility configuration for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyManagedResourceVisibility
&Version=2016-11-15
&DefaultVisibility=hidden
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 308
date: Thu, 31 Dec 2026 20:14:19 GMT

<ModifyManagedResourceVisibilityResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <visibility xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <defaultVisibility>hidden</defaultVisibility>
  </visibility>
  <requestId>f62c88a0-32f8-448a-bdfb-87bb15192bdb</requestId>
</ModifyManagedResourceVisibilityResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ModifyNetworkInterfaceAttribute

Modifies the specified network interface attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyNetworkInterfaceAttribute
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>96de7b5b-8faf-4b58-a384-13bc7d7a5bdf</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyPrivateDnsNameOptions

Modifies the options for instance hostnames for the specified instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyPrivateDnsNameOptions
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>UnknownResource</Code>
      <Message>User (000000000000) does not own a resource example .</Message>
    </Error>
  </Errors>
  <RequestID>acecfb7c-c88a-4a91-bc75-0de1d7c41616</RequestID>
</Response>
```

`400` `UnknownResource`.

### ModifyPublicIpDnsNameOptions

Modify public hostname options for a network interface.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyPublicIpDnsNameOptions
&Version=2016-11-15
&NetworkInterfaceId=example
&HostnameType=public-dual-stack-dns-name
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The network-interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>9a682036-5ac7-4e6b-b1f5-8f704271bc08</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyReservedInstances

Modifies the configuration of your Reserved Instances, such as the Availability Zone, instance count, or instance type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReservedInstances
&Version=2016-11-15
&ReservedInstancesId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 220
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>TargetReservedInstancesConfigurationSet</Message>
    </Error>
  </Errors>
  <RequestID>619d3b3b-1779-42df-a8e8-a6ede7b6b695</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyRouteServer

Modifies the configuration of an existing route server.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyRouteServer
&Version=2016-11-15
&RouteServerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 310
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter persistRoutes, persistRoutesDuration or snsNotificationsEnabled</Message>
    </Error>
  </Errors>
  <RequestID>6dfeec15-a0ab-442a-905e-19cee433a04e</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifySecurityGroupRules

Modifies the rules of a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySecurityGroupRules
&Version=2016-11-15
&GroupId=example
&SecurityGroupRule.1.SecurityGroupRuleId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidGroupId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>6379d70a-a6c3-42c9-ba57-2121e194489e</RequestID>
</Response>
```

`400` `InvalidGroupId.Malformed`: the placeholder values failed the operation's input validation.

### ModifySnapshotAttribute

Adds or removes permission settings for the specified snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySnapshotAttribute
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter CreateVolumePermission</Message>
    </Error>
  </Errors>
  <RequestID>66df650e-4f98-4386-8605-210f9da7104a</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifySnapshotTier

Archives an Amazon EBS snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySnapshotTier
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 309
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the StorageTier parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>24d832d5-fdc4-4be0-8b7f-8d4302602ca9</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifySpotFleetRequest

Modifies the specified Spot Fleet request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySpotFleetRequest
&Version=2016-11-15
&SpotFleetRequestId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotFleetRequestId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9f2837c2-820f-44fb-955d-c0d6915de519</RequestID>
</Response>
```

`400` `InvalidSpotFleetRequestId.Malformed`: the placeholder values failed the operation's input validation.

### ModifySubnetAttribute

Modifies a subnet attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySubnetAttribute
&Version=2016-11-15
&SubnetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>e27fff68-e41f-4761-bf19-4ade0d4526b9</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyTrafficMirrorFilterNetworkServices

Allows or restricts mirroring network services.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrafficMirrorFilterNetworkServices
&Version=2016-11-15
&TrafficMirrorFilterId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorFilterId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>2ff32729-5342-4e94-8c4f-cf11f65f7a67</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorFilterId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTrafficMirrorFilterRule

Modifies the specified Traffic Mirror rule.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrafficMirrorFilterRule
&Version=2016-11-15
&TrafficMirrorFilterRuleId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 255
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorFilterRuleId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>7cae4ce1-a0f8-4153-9521-43fd2671f3d5</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorFilterRuleId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTrafficMirrorSession

Modifies a Traffic Mirror session.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrafficMirrorSession
&Version=2016-11-15
&TrafficMirrorSessionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTrafficMirrorSessionId.NotFound</Code>
      <Message>example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>1ba1e1db-eb99-4110-ac74-7723db72fe80</RequestID>
</Response>
```

`400` `InvalidTrafficMirrorSessionId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTransitGateway

Modifies the specified transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTransitGateway
&Version=2016-11-15
&TransitGatewayId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayID.Malformed</Code>
      <Message>Invalid Transit Gateway id example.</Message>
    </Error>
  </Errors>
  <RequestID>acdadfdf-ac47-4ddf-bd9c-0650ec145133</RequestID>
</Response>
```

`400` `InvalidTransitGatewayID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyTransitGatewayMeteringPolicy

Modifies a transit gateway metering policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTransitGatewayMeteringPolicy
&Version=2016-11-15
&TransitGatewayMeteringPolicyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMeteringPolicyIdMalformedException</Code>
      <Message>The transit-gateway-metering-policy ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>32013e26-7a81-48db-aed6-b30948731d4c</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMeteringPolicyIdMalformedException`: the placeholder values failed the operation's input validation.

### ModifyTransitGatewayPolicyTableEntry

Modifies the specified transit gateway policy table entry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTransitGatewayPolicyTableEntry
&Version=2016-11-15
&TransitGatewayPolicyTableId=example
&PolicyRuleNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayPolicyTableId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>39091e6f-1d37-49d0-8071-96497eadf48f</RequestID>
</Response>
```

`400` `InvalidTransitGatewayPolicyTableId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyTransitGatewayPrefixListReference

Modifies a reference (route) to a prefix list in a specified transit gateway route table.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTransitGatewayPrefixListReference
&Version=2016-11-15
&TransitGatewayRouteTableId=example
&PrefixListId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>56146f31-cc07-447f-94c0-d57af656a22f</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyTransitGatewayVpcAttachment

Modifies the specified VPC attachment.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>9dacf71f-bd7b-4af1-93e8-cd535bae1200</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVerifiedAccessEndpoint

Modifies the configuration of the specified Amazon Web Services Verified Access endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessEndpoint
&Version=2016-11-15
&VerifiedAccessEndpointId=example
&ClientToken=5c96b413-55dd-4104-b5ed-32e7f9cf191a
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyVerifiedAccessEndpoint is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>f737068f-f85c-4575-be40-7892ad9c3857</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyVerifiedAccessEndpointPolicy

Modifies the specified Amazon Web Services Verified Access endpoint policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessEndpointPolicy
&Version=2016-11-15
&VerifiedAccessEndpointId=example
&ClientToken=7b47ce75-bc1c-4fab-9fdc-7ba2ee27d4bc
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessEndpointId.NotFound</Code>
      <Message>The verified-access-endpoint ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>92d2abf9-9429-4897-b56b-d3c9373434e3</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessEndpointId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVerifiedAccessGroup

Modifies the specified Amazon Web Services Verified Access group configuration.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessGroup
&Version=2016-11-15
&VerifiedAccessGroupId=example
&ClientToken=ba648082-56a7-42ac-9d7d-1df6bc6d4747
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessGroupId.NotFound</Code>
      <Message>The verified-access-group ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>27c72c15-f291-4a2b-80f1-8ae284c880a2</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessGroupId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVerifiedAccessGroupPolicy

Modifies the specified Amazon Web Services Verified Access group policy.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessGroupPolicy
&Version=2016-11-15
&VerifiedAccessGroupId=example
&ClientToken=efdac472-8333-4685-a9a2-3f621b00cf3f
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessGroupId.NotFound</Code>
      <Message>The verified-access-group ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>a018fa0c-1e76-4f8a-ab62-4f7e2da92c3d</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessGroupId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVerifiedAccessInstance

Modifies the configuration of the specified Amazon Web Services Verified Access instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessInstance
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&ClientToken=cd573629-6ed8-4020-863f-3a0bd3612230
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessInstanceId.NotFound</Code>
      <Message>The verified-access-instance ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>d567a4ad-5473-4813-b7e0-ec23e0f255d4</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessInstanceId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVerifiedAccessInstanceLoggingConfiguration

Modifies the logging configuration for the specified Amazon Web Services Verified Access instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessInstanceLoggingConfiguration
&Version=2016-11-15
&VerifiedAccessInstanceId=example
&ClientToken=e05d5761-ff86-406d-844f-2d70d246bcdb
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 281
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the AccessLogs parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>fcf3b4b3-34a2-4005-b270-e5094334b346</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ModifyVerifiedAccessTrustProvider

Modifies the configuration of the specified Amazon Web Services Verified Access trust provider.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVerifiedAccessTrustProvider
&Version=2016-11-15
&VerifiedAccessTrustProviderId=example
&ClientToken=597f8372-2b6b-46df-be93-a53afc12aa31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 287
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVerifiedAccessTrustProviderId.NotFound</Code>
      <Message>VerifiedAccessTrustProvider example does not exist</Message>
    </Error>
  </Errors>
  <RequestID>6be7bcf6-579b-43a0-a578-42a5ad280e28</RequestID>
</Response>
```

`400` `InvalidVerifiedAccessTrustProviderId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVolume

You can modify several parameters of an existing EBS volume, including volume size, volume type, and IOPS capacity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVolume
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 268
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>Value ( example ) for parameter VOLUME is invalid. </Message>
    </Error>
  </Errors>
  <RequestID>3229b11b-8501-43a9-8475-849f410b17e2</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVolumeAttribute

Modifies a volume attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVolumeAttribute
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>c7c51558-d56d-4b33-9cf6-d9ff74072ccc</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyVpcAttribute

Modifies the specified attribute of the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcAttribute
&Version=2016-11-15
&VpcId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 243
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>No attributes specified.</Message>
    </Error>
  </Errors>
  <RequestID>84847613-c821-4c1e-99e3-0f3a34ac060f</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyVpcBlockPublicAccessExclusion

Modify VPC Block Public Access (BPA) exclusions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcBlockPublicAccessExclusion
&Version=2016-11-15
&ExclusionId=example
&InternetGatewayExclusionMode=allow-bidirectional
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 314
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcBlockPublicAccessExclusionId.NotFound</Code>
      <Message>The vpc-block-public-access-exclusion ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>c7203b62-f7ba-498d-8e74-f83553836977</RequestID>
</Response>
```

`400` `InvalidVpcBlockPublicAccessExclusionId.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVpcBlockPublicAccessOptions

Modify VPC Block Public Access (BPA) options.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcBlockPublicAccessOptions
&Version=2016-11-15
&InternetGatewayBlockMode=off
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 606
date: Thu, 31 Dec 2026 20:14:19 GMT

<ModifyVpcBlockPublicAccessOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcBlockPublicAccessOptions xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <awsAccountId>000000000000</awsAccountId>
    <awsRegion>us-east-1</awsRegion>
    <state>update-in-progress</state>
    <internetGatewayBlockMode>off</internetGatewayBlockMode>
    <lastUpdateTimestamp>2026-12-31T20:14:19.488Z</lastUpdateTimestamp>
    <managedBy>account</managedBy>
    <exclusionsAllowed>allowed</exclusionsAllowed>
  </vpcBlockPublicAccessOptions>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ModifyVpcEncryptionControl

Modifies the encryption control configuration for a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEncryptionControl
&Version=2016-11-15
&VpcEncryptionControlId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEncryptionControlId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>f25c3cc2-f4cb-4c07-b95e-c5da85bbcbdb</RequestID>
</Response>
```

`400` `InvalidVpcEncryptionControlId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcEndpoint

Modifies attributes of a specified VPC endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpoint
&Version=2016-11-15
&VpcEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>219b4b39-5fa4-47a0-80de-9cc583bf2a51</RequestID>
</Response>
```

`400` `InvalidVpcEndpointId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcEndpointConnectionNotification

Modifies a connection notification for VPC endpoint or VPC endpoint service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpointConnectionNotification
&Version=2016-11-15
&ConnectionNotificationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 306
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyVpcEndpointConnectionNotification is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>8938273d-588c-4511-9382-f377967d18bb</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyVpcEndpointPayerResponsibility

Modifies the billing account for VPC endpoint usage/charges.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpointPayerResponsibility
&Version=2016-11-15
&VpcEndpointId=example
&PayerResponsibility=vpc-endpoint-account
&Scope=vpc-endpoint-charges
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 253
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b9df4d8c-0405-415e-92d2-d725faed5b1e</RequestID>
</Response>
```

`400` `InvalidVpcEndpointId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcEndpointServiceConfiguration

Modifies the attributes of the specified VPC endpoint service configuration.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpointServiceConfiguration
&Version=2016-11-15
&ServiceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>58a9b4a7-7d78-48fd-9877-057d3cccf65a</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcEndpointServicePayerResponsibility

Modifies the payer responsibility for your VPC endpoint service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpointServicePayerResponsibility
&Version=2016-11-15
&ServiceId=example
&PayerResponsibility=ServiceOwner
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 310
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyVpcEndpointServicePayerResponsibility is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>86e9487b-ac20-4b84-9c34-8bf76305b58d</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyVpcEndpointServicePermissions

Modifies the permissions for your VPC endpoint service.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpointServicePermissions
&Version=2016-11-15
&ServiceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b3583ed6-918c-4084-8f60-7846a1d45405</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcPeeringConnectionOptions

Modifies the VPC peering connection options on one side of a VPC peering connection.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcPeeringConnectionOptions
&Version=2016-11-15
&VpcPeeringConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcPeeringConnectionID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>30a0b534-3bf5-4e43-989d-9c44dc819305</RequestID>
</Response>
```

`400` `InvalidVpcPeeringConnectionID.Malformed`: the placeholder values failed the operation's input validation.

### ModifyVpcTenancy

Modifies the instance tenancy attribute of the specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcTenancy
&Version=2016-11-15
&VpcId=example
&InstanceTenancy=default
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcID.NotFound</Code>
      <Message>The vpc ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>116732e4-72ac-4c9c-a72a-91c991fec1e4</RequestID>
</Response>
```

`400` `InvalidVpcID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVpnConnection

Modifies the customer gateway or the target gateway of an Amazon Web Services Site-to-Site VPN connection.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpnConnection
&Version=2016-11-15
&VpnConnectionId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ModifyVpnConnection is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>3a912617-4d2e-4466-b210-4c4c024e9fdf</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyVpnConnectionOptions

Modifies the connection options for your Site-to-Site VPN connection.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpnConnectionOptions
&Version=2016-11-15
&VpnConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionID.NotFound</Code>
      <Message>The vpnConnection ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>97c89aa5-6b26-47fa-9571-409939d5743c</RequestID>
</Response>
```

`400` `InvalidVpnConnectionID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVpnTunnelCertificate

Modifies the VPN tunnel endpoint certificate.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpnTunnelCertificate
&Version=2016-11-15
&VpnConnectionId=example
&VpnTunnelOutsideIpAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionID.NotFound</Code>
      <Message>The vpn-connection ID &apos;example&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>b0e2b7d1-9b97-407d-bef5-47ef75cd8b52</RequestID>
</Response>
```

`400` `InvalidVpnConnectionID.NotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyVpnTunnelOptions

Modifies the options for a VPN tunnel in an Amazon Web Services Site-to-Site VPN connection.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpnTunnelOptions
&Version=2016-11-15
&VpnConnectionId=example
&VpnTunnelOutsideIpAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 284
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the TunnelOptions parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>a6d84ba2-9c2e-4a90-9a97-97cb8ca731d0</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### MonitorInstances

Enables detailed monitoring for a running instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=MonitorInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter instanceId is invalid. Expected: &apos;i-...&apos;.</Message>
    </Error>
  </Errors>
  <RequestID>b17f64ef-197e-493a-b145-195faf741a1b</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### MoveAddressToVpc

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=MoveAddressToVpc
&Version=2016-11-15
&PublicIp=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 283
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation MoveAddressToVpc is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>2e35e574-b4e1-48c9-b37e-a0d24c6e7afd</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### MoveByoipCidrToIpam

Move a BYOIPv4 CIDR to IPAM from a public IPv4 pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=MoveByoipCidrToIpam
&Version=2016-11-15
&Cidr=example
&IpamPoolId=example
&IpamPoolOwner=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>995e91e9-6d94-466c-be0c-30e4da4815f4</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### MoveCapacityReservationInstances

Move available capacity from a source Capacity Reservation to a destination Capacity Reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 200
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=MoveCapacityReservationInstances
&Version=2016-11-15
&ClientToken=b25dbcf3-36f8-472d-ae6e-c14c02094de9
&SourceCapacityReservationId=example
&DestinationCapacityReservationId=example
&InstanceCount=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>3457a60b-699c-492e-bbcf-6e15e75b258c</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### ProvisionByoipCidr

Provisions an IPv4 or IPv6 address range for use with your Amazon Web Services resources through bring your own IP addresses (BYOIP) and creates a corresponding address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ProvisionByoipCidr
&Version=2016-11-15
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The CIDR (example) is not valid.</Message>
    </Error>
  </Errors>
  <RequestID>d564bd5d-a3cf-42e0-a715-b4b8ecfe3c4b</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ProvisionIpamByoasn

Provisions your Autonomous System Number (ASN) for use in your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ProvisionIpamByoasn
&Version=2016-11-15
&IpamId=example
&Asn=example
&AsnAuthorizationContext.Message=example
&AsnAuthorizationContext.Signature=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ProvisionIpamByoasn is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>d4a50eaa-3b77-435a-9960-0dc7a6312932</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ProvisionIpamPoolCidr

Provision a CIDR to an IPAM pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ProvisionIpamPoolCidr
&Version=2016-11-15
&IpamPoolId=example
&ClientToken=a482e727-203d-4be7-994d-72ba3f320c87
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>The request must contain either a CIDR or Netmask Length.</Message>
    </Error>
  </Errors>
  <RequestID>8b36edbc-6d9f-492e-9446-1a46b3f34157</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ProvisionPublicIpv4PoolCidr

Provision a CIDR to a public IPv4 pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ProvisionPublicIpv4PoolCidr
&Version=2016-11-15
&IpamPoolId=example
&PoolId=example
&NetmaskLength=1
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ProvisionPublicIpv4PoolCidr is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>51fb2f9c-1b3c-42c4-9e40-21749ddc9007</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PurchaseCapacityBlock

Purchase the Capacity Block for use with your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseCapacityBlock
&Version=2016-11-15
&CapacityBlockOfferingId=example
&InstancePlatform=Linux%2FUNIX
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityBlockOfferingIdMalformed</Code>
      <Message>Capacity Block Offering Id &apos;example&apos; is malformed.</Message>
    </Error>
  </Errors>
  <RequestID>24903c6d-88b3-47cb-a248-fc56c429aedc</RequestID>
</Response>
```

`400` `InvalidCapacityBlockOfferingIdMalformed`: the placeholder values failed the operation's input validation.

### PurchaseCapacityBlockExtension

Purchase the Capacity Block extension for use with your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseCapacityBlockExtension
&Version=2016-11-15
&CapacityBlockExtensionOfferingId=example
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>74f45de3-ea66-4374-850e-cf7ffcedc52d</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### PurchaseHostReservation

Purchase a reservation with configurations that match those of your Dedicated Host.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseHostReservation
&Version=2016-11-15
&HostIdSet.1=example
&OfferingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 269
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidHostID.Malformed</Code>
      <Message>The dedicated-host ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>ce190908-307a-4c1e-be66-9d71c304abb4</RequestID>
</Response>
```

`400` `InvalidHostID.Malformed`: the placeholder values failed the operation's input validation.

### PurchaseReservedInstancesOffering

Purchases a Reserved Instance for use with your account.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedInstancesOffering
&Version=2016-11-15
&InstanceCount=1
&ReservedInstancesOfferingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;ReservedInstancesOfferingId&apos; for example.</Message>
    </Error>
  </Errors>
  <RequestID>fdcb0fe0-be56-4199-9add-3bfa06eaa012</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### PurchaseScheduledInstances

You can no longer purchase Scheduled Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseScheduledInstances
&Version=2016-11-15
&ClientToken=8609f2b9-80d5-4b4a-b8b5-99a7859ef3b8
&PurchaseRequest.1.InstanceCount=1
&PurchaseRequest.1.PurchaseToken=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 293
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation PurchaseScheduledInstances is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>63d0f4d1-df59-4176-911a-7d03c95a9cc0</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RebootInstances

Requests a reboot of the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>2f44910a-1fbe-4532-a689-d99091b42c0a</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### RegisterImage

Registers an AMI.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterImage
&Version=2016-11-15
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 270
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterCombination</Code>
      <Message>Either imageLocation or rootDeviceName must be set.</Message>
    </Error>
  </Errors>
  <RequestID>25c72556-c027-433e-afc7-3d868c23ba1b</RequestID>
</Response>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RegisterInstanceEventNotificationAttributes

Registers a set of tag keys to include in scheduled event notifications for your resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterInstanceEventNotificationAttributes
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the InstanceTagAttribute parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>92b08e6e-e28e-4d4f-89d4-dca81cf5a211</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### RegisterTransitGatewayMulticastGroupMembers

Registers members (network interfaces) with the transit gateway multicast group.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterTransitGatewayMulticastGroupMembers
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
&NetworkInterfaceIds.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>fa1be31e-0141-44c7-9efd-87859e2a0e2d</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### RegisterTransitGatewayMulticastGroupSources

Registers sources (network interfaces) with the specified transit gateway multicast group.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterTransitGatewayMulticastGroupSources
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
&NetworkInterfaceIds.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b568a025-d287-4054-8dc4-b1658d48f4ce</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### RejectCapacityReservationBillingOwnership

Rejects a request to assign billing of the available capacity of a shared Capacity Reservation to your account.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectCapacityReservationBillingOwnership
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>47351d8e-1df1-4bff-8f41-9b7d0e029e85</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### RejectTransitGatewayClientVpnAttachment

Rejects a Transit Gateway attachment request for a Client VPN endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectTransitGatewayClientVpnAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>cf631af7-2e9b-4610-89c2-6eab7aaf3034</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### RejectTransitGatewayMulticastDomainAssociations

Rejects a request to associate cross-account subnets with a transit gateway multicast domain.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectTransitGatewayMulticastDomainAssociations
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 314
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation RejectTransitGatewayMulticastDomainAssociations is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>8bfdd607-c0d2-4b0c-955e-8f599f70945d</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RejectTransitGatewayPeeringAttachment

Rejects a transit gateway peering attachment request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectTransitGatewayPeeringAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>40e73486-1cd8-42d0-bbe5-9799dec671b7</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### RejectTransitGatewayVpcAttachment

Rejects a request to attach a VPC to a transit gateway.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 273
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayAttachmentID.Malformed</Code>
      <Message>Invalid Transit Gateway Attachment id.</Message>
    </Error>
  </Errors>
  <RequestID>5abc77b9-da36-4b3b-8951-644f4798e67c</RequestID>
</Response>
```

`400` `InvalidTransitGatewayAttachmentID.Malformed`: the placeholder values failed the operation's input validation.

### RejectVpcEndpointConnections

Rejects VPC endpoint connection requests to your VPC endpoint service.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectVpcEndpointConnections
&Version=2016-11-15
&ServiceId=example
&VpcEndpointId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>d6113b54-cdcf-4cd1-b46c-1b435b08a333</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### RejectVpcPeeringConnection

Rejects a VPC peering connection request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectVpcPeeringConnection
&Version=2016-11-15
&VpcPeeringConnectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcPeeringConnectionID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>5aa26233-e83e-4d93-b384-5c199626236a</RequestID>
</Response>
```

`400` `InvalidVpcPeeringConnectionID.Malformed`: the placeholder values failed the operation's input validation.

### ReleaseAddress

Releases the specified Elastic IP address. [Default VPC] Releasing an Elastic IP address automatically disassociates it from any instance that it's associated with.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReleaseAddress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter allocationId</Message>
    </Error>
  </Errors>
  <RequestID>949d64f9-eccc-45bf-bd4b-ce92c0d5f0c3</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ReleaseHosts

When you no longer want to use an On-Demand Dedicated Host it can be released.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReleaseHosts
&Version=2016-11-15
&HostId.1=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 407
date: Thu, 31 Dec 2026 20:14:19 GMT

<ReleaseHostsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <successful></successful>
  <unsuccessful>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <error>
        <code>Client.InvalidHostID.Malformed</code>
        <message>Invalid id: &quot;example&quot;</message>
      </error>
      <resourceId>example</resourceId>
    </item>
… (3 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ReleaseIpamPoolAllocation

Release an allocation within an IPAM pool.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReleaseIpamPoolAllocation
&Version=2016-11-15
&IpamPoolId=example
&Cidr=example
&IpamPoolAllocationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidIpamPoolId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>77a99d7d-6398-4444-a835-481b1fe1a8b8</RequestID>
</Response>
```

`400` `InvalidIpamPoolId.Malformed`: the placeholder values failed the operation's input validation.

### ReplaceIamInstanceProfileAssociation

Replaces an IAM instance profile for the specified running instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceIamInstanceProfileAssociation
&Version=2016-11-15
&AssociationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 289
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must include the IamInstanceProfile parameter. Add the required parameter and retry the request.</Message>
    </Error>
  </Errors>
  <RequestID>2c2e1dd1-b22d-4eeb-8d4b-8bf6aa1ceefe</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ReplaceImageCriteriaInAllowedImagesSettings

Sets or replaces the criteria for Allowed AMIs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceImageCriteriaInAllowedImagesSettings
&Version=2016-11-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 235
date: Thu, 31 Dec 2026 20:14:19 GMT

<ReplaceImageCriteriaInAllowedImagesSettingsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>ae8ffffc-d4ea-4607-af93-45c87546c105</requestId>
</ReplaceImageCriteriaInAllowedImagesSettingsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ReplaceImageInstanceTypeSpecification

Replaces or removes the instance type specification for an AMI.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceImageInstanceTypeSpecification
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>9b359cb8-7bb8-48b3-b1e4-f14cf608cc89</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### ReplaceNetworkAclAssociation

Changes which network ACL a subnet is associated with.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceNetworkAclAssociation
&Version=2016-11-15
&AssociationId=example
&NetworkAclId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkAclID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>a825df3f-e35f-4178-b8d2-30b8a76c46ef</RequestID>
</Response>
```

`400` `InvalidNetworkAclID.Malformed`: the placeholder values failed the operation's input validation.

### ReplaceNetworkAclEntry

Replaces an entry (rule) in a network ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=example
&RuleNumber=1
&Protocol=example
&RuleAction=allow
&Egress=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkAclID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>aa96e025-ea9c-4e4b-804e-e961ecf0ca12</RequestID>
</Response>
```

`400` `InvalidNetworkAclID.Malformed`: the placeholder values failed the operation's input validation.

### ReplaceRoute

Replaces an existing route within a route table in a VPC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRoute
&Version=2016-11-15
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 327
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter destinationCidrBlock, destinationIpv6CidrBlock or destinationPrefixListId</Message>
    </Error>
  </Errors>
  <RequestID>e54f3603-20d6-40dd-aa74-95a5296fdd5b</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ReplaceRouteTableAssociation

Changes the route table associated with a given subnet, internet gateway, or virtual private gateway in a VPC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRouteTableAssociation
&Version=2016-11-15
&AssociationId=example
&RouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidRouteTableAssociationId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>0ca9a9a9-3d2b-4b2a-899d-2e87b4e52d8c</RequestID>
</Response>
```

`400` `InvalidRouteTableAssociationId.Malformed`: the placeholder values failed the operation's input validation.

### ReplaceTransitGatewayRoute

Replaces the specified route in the specified transit gateway route table.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceTransitGatewayRoute
&Version=2016-11-15
&DestinationCidrBlock=example
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for destinationCidrBlock. A destination is a CIDR block</Message>
    </Error>
  </Errors>
  <RequestID>68085caa-ab0c-4c5c-85aa-0f3fc1f7998a</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ReplaceVpnTunnel

Trigger replacement of specified VPN tunnel.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceVpnTunnel
&Version=2016-11-15
&VpnConnectionId=example
&VpnTunnelOutsideIpAddress=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 291
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpnConnectionId</Code>
      <Message>The specified VpnConnection (example) for owner (000000000000) does not exist</Message>
    </Error>
  </Errors>
  <RequestID>594dd5ba-304e-471a-96a0-ba6124f5134e</RequestID>
</Response>
```

`400` `InvalidVpnConnectionId`: the placeholder values failed the operation's input validation.

### ReportInstanceStatus

Submits feedback about the status of an instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReportInstanceStatus
&Version=2016-11-15
&InstanceId.1=example
&Status=ok
&ReasonCode.1=instance-stuck-in-state
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>8fcb3e37-3c68-4dc0-85be-53e52ae35f6b</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### RequestSpotFleet

Creates a Spot Fleet request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RequestSpotFleet
&Version=2016-11-15
&SpotFleetRequestConfig.IamFleetRole=example
&SpotFleetRequestConfig.TargetCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 279
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSpotFleetRequestConfig</Code>
      <Message>Parameter: SpotFleetRequestConfig.IamFleetRole is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>94eb6310-4c8e-45e2-8612-0f00f1b9a4a9</RequestID>
</Response>
```

`400` `InvalidSpotFleetRequestConfig`: the placeholder values failed the operation's input validation.

### RequestSpotInstances

Creates a Spot Instance request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RequestSpotInstances
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter launchSpecification.imageId</Message>
    </Error>
  </Errors>
  <RequestID>fb26159d-95c8-4bab-bf9d-ceed44cd000e</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ResetAddressAttribute

Resets the attribute of the specified IP address.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetAddressAttribute
&Version=2016-11-15
&AllocationId=example
&Attribute=domain-name
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAllocationID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>d06ae042-f0a7-4480-84bf-7aeecec6b0d4</RequestID>
</Response>
```

`400` `InvalidAllocationID.Malformed`: the placeholder values failed the operation's input validation.

### ResetEbsDefaultKmsKeyId

Resets the default KMS key for EBS encryption for your account in this Region to the Amazon Web Services managed KMS key for EBS.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetEbsDefaultKmsKeyId
&Version=2016-11-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 290
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation ResetEbsDefaultKmsKeyId is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>8a296503-e297-442a-a5f1-9c6e1f8f50bc</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ResetFpgaImageAttribute

Resets the specified attribute of the specified Amazon FPGA Image (AFI) to its default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetFpgaImageAttribute
&Version=2016-11-15
&FpgaImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 270
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidFpgaImageID.Malformed</Code>
      <Message>The fpga-image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6734ee79-0ec0-40dd-8c49-45101e3fa9a9</RequestID>
</Response>
```

`400` `InvalidFpgaImageID.Malformed`: the placeholder values failed the operation's input validation.

### ResetImageAttribute

Resets an attribute of an AMI to its default value.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetImageAttribute
&Version=2016-11-15
&Attribute=launchPermission
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>567b6478-2da3-49dc-b742-c795006c8049</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### ResetInstanceAttribute

Resets an attribute of an instance to its default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetInstanceAttribute
&Version=2016-11-15
&InstanceId=example
&Attribute=instanceType
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (instanceType) for parameter attribute is invalid. Unknown attribute.</Message>
    </Error>
  </Errors>
  <RequestID>dd997943-bdb2-4c52-9d5f-c3837d857d75</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ResetNetworkInterfaceAttribute

Resets a network interface attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetNetworkInterfaceAttribute
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter sourceDestCheck</Message>
    </Error>
  </Errors>
  <RequestID>d7704765-18d3-402f-8c04-da8feaa4a985</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ResetSnapshotAttribute

Resets permission settings for the specified snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetSnapshotAttribute
&Version=2016-11-15
&Attribute=productCodes
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 236
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Unrecognized attribute.</Message>
    </Error>
  </Errors>
  <RequestID>d23df2cc-7600-4948-8a00-3d9da717515b</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RestoreAddressToClassic

This action is deprecated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreAddressToClassic
&Version=2016-11-15
&PublicIp=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 290
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation RestoreAddressToClassic is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>557ee7b9-ee28-41b5-a4cb-5e552e19061b</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RestoreImageFromRecycleBin

Restores an AMI from the Recycle Bin.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreImageFromRecycleBin
&Version=2016-11-15
&ImageId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 259
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidAMIID.Malformed</Code>
      <Message>The image ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>94da2974-99c5-4ce5-986b-2ff82e4ef572</RequestID>
</Response>
```

`400` `InvalidAMIID.Malformed`: the placeholder values failed the operation's input validation.

### RestoreManagedPrefixListVersion

Restores the entries from a previous version of a managed prefix list to a new version of the prefix list.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreManagedPrefixListVersion
&Version=2016-11-15
&PrefixListId=example
&PreviousVersion=1
&CurrentVersion=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 252
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidPrefixListId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>b48ca82c-fc9e-4039-9752-a0bc3234fb32</RequestID>
</Response>
```

`400` `InvalidPrefixListId.Malformed`: the placeholder values failed the operation's input validation.

### RestoreSnapshotFromRecycleBin

Restores a snapshot from the Recycle Bin.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreSnapshotFromRecycleBin
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSnapshotID.Malformed</Code>
      <Message>The snapshot ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>a5324131-683f-4b71-a1d8-2dab99df293d</RequestID>
</Response>
```

`400` `InvalidSnapshotID.Malformed`: the placeholder values failed the operation's input validation.

### RestoreSnapshotTier

Restores an archived Amazon EBS snapshot for use temporarily or permanently, or modifies the restore period or restore type for a snapshot that was previously temporarily restored.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreSnapshotTier
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 302
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>You must specify either PermanentRestore or TemporaryRestoreDays in the request, but not both.</Message>
    </Error>
  </Errors>
  <RequestID>2c2b3269-93da-474c-b9ba-01492196379d</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### RestoreVolumeFromRecycleBin

Restores a volume from the Recycle Bin.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreVolumeFromRecycleBin
&Version=2016-11-15
&VolumeId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVolumeID.Malformed</Code>
      <Message>The volume ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>3562092e-7567-4590-84b2-0983b825adb9</RequestID>
</Response>
```

`400` `InvalidVolumeID.Malformed`: the placeholder values failed the operation's input validation.

### RevokeClientVpnIngress

Removes an ingress authorization rule from a Client VPN endpoint.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeClientVpnIngress
&Version=2016-11-15
&ClientVpnEndpointId=example
&TargetNetworkCidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter accessGroupId</Message>
    </Error>
  </Errors>
  <RequestID>6b5b6923-7d66-4b39-8933-5d2c4af2fd2e</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### RevokeSecurityGroupEgress

Removes the specified outbound (egress) rules from the specified security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupEgress
&Version=2016-11-15
&GroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 247
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidGroupId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>94fa8ce1-c51e-4dfc-8341-bdda2185cd0e</RequestID>
</Response>
```

`400` `InvalidGroupId.Malformed`: the placeholder values failed the operation's input validation.

### RevokeSecurityGroupIngress

Removes the specified inbound (ingress) rules from a security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupIngress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 274
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either the parameter GroupId or GroupName</Message>
    </Error>
  </Errors>
  <RequestID>91e861ff-c4dd-4b35-a56d-c62f8cca1226</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### RunInstances

Launches the specified number of instances using an AMI for which you have permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&MaxCount=1
&MinCount=1
&ClientToken=e522a2d8-6e02-47ca-a6f9-4fa83575be52
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 254
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter ImageId</Message>
    </Error>
  </Errors>
  <RequestID>e74e9721-e08a-4616-be2d-178ac9ae1683</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-runinstances) for a successful call.

### RunScheduledInstances

Launches the specified Scheduled Instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunScheduledInstances
&Version=2016-11-15
&ClientToken=482bd1e0-3e03-4079-989b-17460d59f325
&LaunchSpecification.ImageId=example
&ScheduledInstanceId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml;charset=UTF-8
content-length: 288
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>NotImplemented</Code>
      <Message>operation RunScheduledInstances is scaffolded but not implemented in this emulator</Message>
    </Error>
  </Errors>
  <RequestID>46fff7ca-2757-49b5-878b-c73d968810f4</RequestID>
</Response>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### SearchLocalGatewayRoutes

Searches for routes in the specified local gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SearchLocalGatewayRoutes
&Version=2016-11-15
&LocalGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidLocalGatewayRouteTableID.Malformed</Code>
      <Message>The local-gateway-route-table ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>86999688-b3a2-4140-9509-27d9b604a0f4</RequestID>
</Response>
```

`400` `InvalidLocalGatewayRouteTableID.Malformed`: the placeholder values failed the operation's input validation.

### SearchTransitGatewayMulticastGroups

Searches one or more transit gateway multicast groups and returns the group membership information.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SearchTransitGatewayMulticastGroups
&Version=2016-11-15
&TransitGatewayMulticastDomainId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidTransitGatewayMulticastDomainId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>48af5ab7-4a4a-47fe-af96-32b445fadf88</RequestID>
</Response>
```

`400` `InvalidTransitGatewayMulticastDomainId.Malformed`: the placeholder values failed the operation's input validation.

### SearchTransitGatewayRoutes

Searches for routes in the specified transit gateway route table.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SearchTransitGatewayRoutes
&Version=2016-11-15
&TransitGatewayRouteTableId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 241
date: Thu, 31 Dec 2026 20:14:19 GMT

<?xml version="1.0"?>
<Response>
  <Errors>
    <Error>
      <Code>InvalidRouteTableId.Malformed</Code>
      <Message>Invalid Transit Gateway Route Table id example.</Message>
    </Error>
  </Errors>
  <RequestID>42490092-58c2-4a84-9b56-7197182c2f5a</RequestID>
</Response>
```

`400` `InvalidRouteTableId.Malformed`: the placeholder values failed the operation's input validation.

### SendDiagnosticInterrupt

Sends a diagnostic interrupt to the specified Amazon EC2 instance to trigger a kernel panic (on Linux instances), or a blue screen / stop error (on Windows instances).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SendDiagnosticInterrupt
&Version=2016-11-15
&InstanceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>8f3389b6-ccc3-4fbc-8654-28eb22aa99ce</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### StartDeclarativePoliciesReport

Generates an account status report.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDeclarativePoliciesReport
&Version=2016-11-15
&S3Bucket=example
&TargetId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 360
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for targetId. A target is a root (r-ab12), an organizational unit (ou-ab12-cdef1234) or an account (123456789012)</Message>
    </Error>
  </Errors>
  <RequestID>5185a9fa-72ab-42e4-9069-91727a487742</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartInstances

Starts an Amazon EBS-backed instance that you've previously stopped.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 250
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>c72ea019-1467-4868-9801-4e0ccc950e66</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### StartNetworkInsightsAccessScopeAnalysis

Starts analyzing the specified Network Access Scope.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartNetworkInsightsAccessScopeAnalysis
&Version=2016-11-15
&NetworkInsightsAccessScopeId=example
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 264
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsAccessScopeId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>78513b53-421d-4c30-aa05-9d1b09ddcfe3</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartNetworkInsightsAnalysis

Starts analyzing the specified path.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsPathId=example
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 257
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>NetworkInsightsPathId (example) is not valid</Message>
    </Error>
  </Errors>
  <RequestID>87eecb33-556d-4e2b-a984-74e07cdd3260</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartVpcEndpointServicePrivateDnsVerification

Initiates the verification process to prove that the service provider owns the private DNS name domain for the endpoint service.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartVpcEndpointServicePrivateDnsVerification
&Version=2016-11-15
&ServiceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 260
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointServiceId.Malformed</Code>
      <Message>Invalid id: &quot;example&quot;</Message>
    </Error>
  </Errors>
  <RequestID>c5a8d3de-9ff7-49c5-8f84-c95853ac701c</RequestID>
</Response>
```

`400` `InvalidVpcEndpointServiceId.Malformed`: the placeholder values failed the operation's input validation.

### StopInstances

Stops an Amazon EBS-backed instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>8800120c-c285-46c0-adb6-1d7a78228ca2</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation.

### TerminateClientVpnConnections

Terminates active Client VPN endpoint connections.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateClientVpnConnections
&Version=2016-11-15
&ClientVpnEndpointId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 271
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain the parameter connectionId or username</Message>
    </Error>
  </Errors>
  <RequestID>1dccdf95-c9f5-40b1-ba24-59eb8e1a3395</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### TerminateInstances

Terminates (deletes) the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 267
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidInstanceID.Malformed</Code>
      <Message>The instance ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>6b1d8f1e-6740-4038-a534-452fbd1b9e53</RequestID>
</Response>
```

`400` `InvalidInstanceID.Malformed`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-terminateinstances) for a successful call.

### UnassignIpv6Addresses

Unassigns the specified IPv6 addresses or Prefix Delegation prefixes from a network interface.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UnassignIpv6Addresses
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>e0256f19-9fbb-4352-9bb4-e4c83c4ef7fa</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### UnassignPrivateIpAddresses

Unassigns the specified secondary private IP addresses or IPv4 Prefix Delegation prefixes from a network interface.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UnassignPrivateIpAddresses
&Version=2016-11-15
&NetworkInterfaceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidNetworkInterfaceId.Malformed</Code>
      <Message>The interface ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>9710c74c-652e-4986-84a9-b0e91d950eca</RequestID>
</Response>
```

`400` `InvalidNetworkInterfaceId.Malformed`: the placeholder values failed the operation's input validation.

### UnassignPrivateNatGatewayAddress

Unassigns secondary private IPv4 addresses from a private NAT gateway.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UnassignPrivateNatGatewayAddress
&Version=2016-11-15
&NatGatewayId=example
&PrivateIpAddress.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 295
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Invalid value &apos;example&apos; for privateIpAddress. It must be an IPv4 address</Message>
    </Error>
  </Errors>
  <RequestID>4f415dd2-1f1e-4acf-a82e-1c39f9e0128f</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UnlockSnapshot

Unlocks a snapshot that is locked in governance mode or that is locked in compliance mode but still in the cooling-off period.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UnlockSnapshot
&Version=2016-11-15
&SnapshotId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSnapshotID.Malformed</Code>
      <Message>Value (example) for snapshot ID is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>716329f7-dea0-4a72-ad1b-96075cf20463</RequestID>
</Response>
```

`400` `InvalidSnapshotID.Malformed`: the placeholder values failed the operation's input validation.

### UnmonitorInstances

Disables detailed monitoring for a running instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UnmonitorInstances
&Version=2016-11-15
&InstanceId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 294
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Value (example) for parameter instanceId is invalid. Expected: &apos;i-...&apos;.</Message>
    </Error>
  </Errors>
  <RequestID>81d060d9-3e2a-43bf-9289-00731c712eff</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateCapacityManagerMonitoredTagKeys

Activates or deactivates tag keys for monitoring by EC2 Capacity Manager.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateCapacityManagerMonitoredTagKeys
&Version=2016-11-15
&ClientToken=16b467bd-4454-4c24-8007-58d0d5297d73
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must specify either ActivateTagKeys or DeactivateTagKeys</Message>
    </Error>
  </Errors>
  <RequestID>059c551a-2e9c-4348-a0b5-275b590bb788</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### UpdateCapacityManagerOrganizationsAccess

Updates the Organizations access setting for EC2 Capacity Manager.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateCapacityManagerOrganizationsAccess
&Version=2016-11-15
&OrganizationsAccess=false
&ClientToken=71c678e1-81c8-43e8-93d1-f170ff4b7753
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 277
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>Capacity Manager doesn&apos;t have organizations access enabled.</Message>
    </Error>
  </Errors>
  <RequestID>b3b7c9b4-4c7c-46d5-82c5-9bcd3ea61dd1</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateInterruptibleCapacityReservationAllocation

Modifies the number of instances allocated to an interruptible reservation, allowing you to add more capacity or reclaim capacity to your source Capacity Reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateInterruptibleCapacityReservationAllocation
&Version=2016-11-15
&CapacityReservationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidCapacityReservationId.Malformed</Code>
      <Message>Capacity Reservation ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>9805dad0-faf3-4fd0-921a-10e102d519ed</RequestID>
</Response>
```

`400` `InvalidCapacityReservationId.Malformed`: the placeholder values failed the operation's input validation.

### UpdateSecurityGroupRuleDescriptionsEgress

Updates the description of an egress (outbound) security group rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSecurityGroupRuleDescriptionsEgress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either IpPermissions or SecurityGroupRuleDescriptions</Message>
    </Error>
  </Errors>
  <RequestID>19810617-801e-4fe5-bfd0-2eeac9e7783b</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### UpdateSecurityGroupRuleDescriptionsIngress

Updates the description of an ingress (inbound) security group rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSecurityGroupRuleDescriptionsIngress
&Version=2016-11-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 286
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>MissingParameter</Code>
      <Message>The request must contain either IpPermissions or SecurityGroupRuleDescriptions</Message>
    </Error>
  </Errors>
  <RequestID>17fc892f-f6cf-4b64-a90a-5c7f33e0c2c3</RequestID>
</Response>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ValidateSecurityGroupQuotasForInterface

Validates whether the specified security groups can be associated with a single network interface.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateSecurityGroupQuotasForInterface
&Version=2016-11-15
&SecurityGroupId.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 278
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSecurityGroupId.Malformed</Code>
      <Message>The security-group ID &apos;example&apos; is malformed</Message>
    </Error>
  </Errors>
  <RequestID>45795864-5773-43cb-af47-03be2897a4c5</RequestID>
</Response>
```

`400` `InvalidSecurityGroupId.Malformed`: the placeholder values failed the operation's input validation.

### WithdrawByoipCidr

Stops advertising an address range that is provisioned as an address pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201419Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=WithdrawByoipCidr
&Version=2016-11-15
&Cidr=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 245
date: Thu, 31 Dec 2026 20:14:19 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidParameterValue</Code>
      <Message>The CIDR (example) is not valid.</Message>
    </Error>
  </Errors>
  <RequestID>9f5a4f60-2946-4e9d-9086-ddc5a1f2c390</RequestID>
</Response>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/ec2/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action`, `Version`, and input members as capitalised, numbered keys such as `TagSpecification.1.Tag.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Elastic Compute Cloud answers in AWS: XML whose root is `<OperationResponse>`. Errors captured on this page are an XML document rooted at `<Response>`.
