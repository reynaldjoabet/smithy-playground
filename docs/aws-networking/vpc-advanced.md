# AWS VPC networking: beyond the basics

[AWS VPC networking](vpc.md) covers the core of a VPC: subnets, route tables, the internet and NAT gateways, security groups, network ACLs, gateway endpoints and peering. This page covers the rest of what a production network usually needs, and then does all of it for real against the local AWS Emulator: every create, update and delete call, with the raw requests and responses.

| Topic | What it's for |
|---|---|
| [IPv6 and secondary ranges](#ipv6-and-secondary-ranges) | Growing a VPC, and giving it IPv6 |
| [Interface endpoints](#interface-endpoints) | Reaching AWS APIs privately, without a NAT gateway |
| [Managed prefix lists](#managed-prefix-lists) | Naming a set of address ranges once, and using it in many rules |
| [Flow logs](#flow-logs) | Recording who connected to what |
| [DHCP options](#dhcp-options) | The domain name and DNS servers instances are given |
| [Transit Gateway](#transit-gateway) | Routing between many VPCs and networks |
| [Site-to-Site VPN](#site-to-site-vpn) | An encrypted link to an office or data centre |
| [Reachability Analyzer](#reachability-analyzer) | Asking whether a path exists, without sending traffic |

## The picture

```text
     IPv4 internet            IPv6 internet             other VPCs             office network
       both ways              outbound only            172.16.0.0/12           192.168.0.0/16
           │                        ▲                        │                        │
           ▼                        │                        ▼                        ▼
┌─────────────────────┐  ┌──────────┴──────────┐  ┌─────────────────────┐  ┌─────────────────────┐
│ Internet gateway    │  │ Egress-only IGW     │  │ Transit Gateway     │  │ VPN gateway  vgw-   │
│ igw-                │  │ eigw-               │  │ tgw-                │  │ 2 IPsec tunnels     │
└──────────┬──────────┘  └─────────────────────┘  └──────────┬──────────┘  └──────────┬──────────┘
           ▼                        ▲                        ▼                        ▼
┌─ VPC ─────────────────────────────┴───────────────────────────────────────────────────────────┐
│ ranges: 10.0.0.0/16, 10.1.0.0/16 (secondary), 2600:1f00:…::/56 (IPv6)                         │
│ ┌─ Subnet 10.0.0.0/24 + …::/64 ────────────────────────┐  ┌─ Subnet 10.1.0.0/24 ────────────┐ │
│ │ instance  10.0.0.x  + an IPv6 address                │  │                                 │ │
│ │ interface endpoint ENI  → Secrets Manager            │  │ any workload, addresses         │ │
│ │   (private DNS: the normal API name resolves to it)  │  │ from the secondary range        │ │
│ │ transit gateway attachment ENI                       │  │                                 │ │
│ │                                                      │  │                                 │ │
│ │ security group: SSH from prefix list pl- (2 offices) │  │                                 │ │
│ └──────────────────────────────────────────────────────┘  └─────────────────────────────────┘ │
│                                                                                               │
│ Route table:  10.0.0.0/16 + 10.1.0.0/16 → local    0.0.0.0/0 → igw-    ::/0 → eigw-           │
│               172.16.0.0/12 → tgw-                   192.168.0.0/16 → vgw-                    │
│                                                                                               │
│ DHCP options: domain corp.example.com, AmazonProvidedDNS                                      │
│ Flow logs: every accepted and rejected connection → s3://docs-flow-logs                       │
│ Transit gateway route table: 10.0.0.0/16 → this VPC's attachment                              │
│ VPN connection: static route 192.168.0.0/16; customer gateway: office router 203.0.113.10     │
│                                                                                               │
│ Reachability Analyzer: can TCP 22 get from igw- to the instance? (no traffic sent)            │
│                                                                                               │
└───────────────────────────────────────────────────────────────────────────────────────────────┘
```

## IPv6 and secondary ranges

- **Secondary IPv4 ranges.** A VPC's first range can't be changed, but more can be added (`AssociateVpcCidrBlock`), up to five by default. It's how a VPC grows when its subnets fill up. Each new range is a separate block, such as `10.1.0.0/16` next to `10.0.0.0/16`, with its own subnets, and the `local` route covers them all.
- **IPv6.** A VPC can also get an IPv6 range, usually a `/56` from Amazon's pool. Every IPv6 subnet is a `/64`, so a `/56` holds 256 of them. IPv6 addresses are globally unique and public: there's no private range and no NAT. An instance with an IPv6 address in a subnet routed to the internet gateway is reachable from the internet, unless its security group says otherwise.
- **Egress-only internet gateway.** For private IPv6 subnets: it lets instances start connections to the internet over IPv6, and blocks connections started from the internet. It's the IPv6 counterpart of a NAT gateway, except that it translates nothing and costs nothing (only data transfer). The route is `::/0 → eigw-`.
- **Why add IPv6:** public IPv4 addresses cost money, and are scarce. Many workloads now run *IPv6-only* subnets, using AWS's DNS64 and NAT64 to reach the IPv4-only parts of the internet.

## Interface endpoints

An interface endpoint (AWS PrivateLink) puts a network interface with a private IP into your subnets, for one AWS service such as Secrets Manager, SQS, STS or ECR.

- **Private DNS:** with `PrivateDnsEnabled` (and the VPC's DNS support and hostnames on), the service's usual name, `secretsmanager.us-east-1.amazonaws.com`, resolves to the endpoint's private IPs inside the VPC. SDKs and the CLI need no configuration change.
- **Security group:** the endpoint's network interface has a security group, so you choose who in the VPC may use it (typically HTTPS from the VPC's range).
- **Cost:** per hour per AZ, plus per GB. For services with heavy traffic from private subnets, that's usually still cheaper than NAT gateway data processing, and it keeps the traffic off the internet.
- **Gateway endpoints** (S3 and DynamoDB) are free and work through route tables instead ([VPC endpoints](vpc.md#vpc-endpoints)).

## Managed prefix lists

A prefix list is a named set of address ranges (`pl-…`), such as your offices' public ranges. A security group rule or a route can name the list instead of the ranges, so adding an office means editing one list, and every rule that uses it follows.

- **Versions:** every change creates a new version, and `ModifyManagedPrefixList` must name the version it's changing (`CurrentVersion`), so two people editing at once can't overwrite each other.
- **Max entries:** a list declares a maximum size, and each rule that uses it counts as that many rules towards the security group's quota.
- **AWS-managed lists** cover AWS services' ranges, such as `com.amazonaws.us-east-1.s3` (the `pl-63a5400a` that the S3 gateway endpoint routes to) and CloudFront's origin-facing ranges.
- **Asynchronous:** a new list is `create-in-progress` for a moment, and can't be changed until it's `create-complete`.

## Flow logs

Flow logs record a summary of every connection through a VPC, subnet or network interface: one line per flow per capture window, not the packets themselves. Two records in the default format, shown field by field (on disk each is one space-separated line):

```text
field          an accepted HTTPS connection   a rejected SSH attempt
version        2                              2
account-id     000000000000                   000000000000
interface-id   eni-0a1b2c3d4e5f60718          eni-0a1b2c3d4e5f60718
srcaddr        203.0.113.7                    198.51.100.9
dstaddr        10.0.0.25                      10.0.0.25
srcport        50123                          40022
dstport        443                            22
protocol       6                              6
packets        10                             1
bytes          840                            60
start          1764340000                     1764340000
end            1764340060                     1764340060
action         ACCEPT                         REJECT
log-status     OK                             OK
```

- **Destinations:** CloudWatch Logs (needs an IAM role), S3 (needs a bucket policy, which AWS adds when it can) or Kinesis Data Firehose.
- **What a `REJECT` means:** a security group or network ACL dropped it. It's the first thing to look for when a connection that should work doesn't.
- **What isn't logged:** traffic to the Amazon DNS server, the instance metadata service, and DHCP, among others.
- **Errors inside a `200`:** `CreateFlowLogs` accepts a list of resources and reports failures per resource in `unsuccessful`, so a script has to check that list, not just the status code.

## DHCP options

When an instance boots, DHCP gives it its address and its network settings. A DHCP options set chooses those settings for a whole VPC:

- `domain-name`: the search domain, so `db` resolves as `db.corp.example.com`;
- `domain-name-servers`: `AmazonProvidedDNS` (the Route 53 Resolver), or your own DNS servers;
- `ntp-servers`, `netbios-name-servers`, and IPv6 lease times.

A set can't be edited: create a new one and associate it. A VPC has one set at a time; associating `default` returns to AWS's defaults.

## Transit Gateway

A transit gateway is a regional router that VPCs, VPN connections and Direct Connect gateways attach to ([Connecting VPCs and networks](vpc.md#connecting-vpcs-and-networks)).

- **Attachments:** a VPC attachment puts a network interface in one subnet per AZ. Traffic from the VPC enters the transit gateway there.
- **Route tables:** the transit gateway has its own route tables. Each attachment is *associated* with one table, which routes the traffic arriving from it; and attachments can *propagate* their ranges into tables automatically. Separate tables give isolation: production VPCs and development VPCs can share a transit gateway without reaching each other.
- **The VPC side** still needs a route: `172.16.0.0/12 → tgw-` in the subnet's route table.
- **Asynchronous:** the transit gateway, its attachments and its route tables are `pending` before they're `available`, and deleting a route table waits for its associations to be removed.

## Site-to-Site VPN

A Site-to-Site VPN connects a VPC (or a transit gateway) to your own network over two encrypted IPsec tunnels across the internet:

- **Customer gateway:** a description of *your* side, meaning the public IP of your router and its BGP number (ASN).
- **Virtual private gateway** (or a transit gateway): the AWS side, attached to the VPC.
- **VPN connection:** the two tunnels between them, each ending in a different AWS data centre for redundancy. The response includes a configuration for your router, with the tunnels' pre-shared keys: treat it as a secret.
- **Routing:** either *static* (you list your network's ranges with `CreateVpnConnectionRoute`) or *dynamic* with BGP. On the VPC side, a route to the gateway (`192.168.0.0/16 → vgw-`), or route propagation, which adds the VPN's routes to a route table automatically.

## Reachability Analyzer

Reachability Analyzer answers "can traffic get from A to B?" by reading the configuration, such as route tables, gateways, security groups and network ACLs, without sending a packet.

- **A path** names a source, a destination, a protocol and a port: here, TCP 22 from the internet gateway to an instance.
- **An analysis** of the path answers `networkPathFound: true`, with every hop, or `false`, with the component that blocks it (for example "security group sg-… has no rule allowing TCP 22 from …").
- **It's an idempotent create:** both calls take a `ClientToken`. An SDK fills it in automatically (in the Smithy model it's an `@idempotencyToken` member); a raw request, like the ones below, must send one.

## Every call against the emulator

Everything above, built, changed, and torn down against the local AWS Emulator. Steps that create something asynchronously are followed by a **waiter**: the script polls the matching `Describe` call until the resource is ready, as `aws ec2 wait …` or an SDK waiter does, and the page shows the last poll.

The VPN uses a static VPC route. `EnableVgwRoutePropagation` would add the routes the VPN gateway knows by itself, which matters with BGP.

<!-- BEGIN captured calls: scripts/capture-vpc-docs.py -->
Every request and response below was sent to and returned by AWS Emulator 1.0.1528 at `https://127.0.0.1:9297` on 2027-01-01, by [scripts/capture-vpc-docs.py](../../scripts/capture-vpc-docs.py), in this order: 90 calls, each using the ids earlier responses returned. They're signed with SigV4 for `us-east-1` (signing name `ec2`, or `s3` for the bucket); the access key and signatures are replaced with placeholders, and bodies are pretty-printed (on the wire a form body is one `&`-joined line). Steps marked **waiter** polled a `Describe` call every second until the state was reached, as `aws ec2 wait` does; only the last poll is shown. Steps marked **expected error** must fail: they show a rule AWS enforces. See [Calling the emulator](../aws-emulator/ec2.md#calling-the-emulator) to send them yourself.

### Set up

#### 1. CreateVpc

A VPC to build on, as on the main page.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201652Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.0.0.0%2F16
&TagSpecification.1.ResourceType=vpc
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-adv-vpc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 950
date: Thu, 31 Dec 2026 20:16:52 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-0000002cf35fa6442</associationId>
        <cidrBlock>10.0.0.0/16</cidrBlock>
        <cidrBlockState>
          <state>associated</state>
        </cidrBlockState>
      </item>
    </cidrBlockAssociationSet>
    <isDefault>false</isDefault>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-adv-vpc</value>
      </item>
    </tagSet>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <state>pending</state>
    <cidrBlock>10.0.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>b25178ad-57d0-4ac4-9a35-bafa7b572b9c</requestId>
</CreateVpcResponse>
```

#### 2. ModifyVpcAttribute

Interface endpoints with private DNS need DNS hostnames.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201652Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcAttribute
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&EnableDnsHostnames.Value=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Thu, 31 Dec 2026 20:16:52 GMT

<ModifyVpcAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>50bf6b8e-dbbc-460c-a222-8507a98b8f32</requestId>
</ModifyVpcAttributeResponse>
```

#### 3. CreateSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201652Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&CidrBlock=10.0.0.0%2F24
&AvailabilityZone=us-east-1a
&TagSpecification.1.ResourceType=subnet
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-adv-a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1464
date: Thu, 31 Dec 2026 20:16:52 GMT

<CreateSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subnet xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <availabilityZoneId>use1-az1</availabilityZoneId>
    <mapCustomerOwnedIpOnLaunch>false</mapCustomerOwnedIpOnLaunch>
    <ownerId>000000000000</ownerId>
    <assignIpv6AddressOnCreation>false</assignIpv6AddressOnCreation>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-adv-a</value>
      </item>
    </tagSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-0000002cf366d2c52</subnetArn>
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
    <subnetId>subnet-0000002cf366d2c52</subnetId>
    <state>available</state>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <cidrBlock>10.0.0.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>08c2556b-ed29-46e4-b352-8d1f8b294b09</requestId>
</CreateSubnetResponse>
```

#### 4. CreateInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201652Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInternetGateway
&Version=2016-11-15
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 419
date: Thu, 31 Dec 2026 20:16:52 GMT

<CreateInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <internetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet></attachmentSet>
    <internetGatewayId>igw-0000002cf368b24cf</internetGatewayId>
    <ownerId>000000000000</ownerId>
    <tagSet></tagSet>
    <association></association>
  </internetGateway>
  <requestId>048bf5c6-e6e2-4f83-bd4e-25b2920e3f6e</requestId>
</CreateInternetGatewayResponse>
```

#### 5. AttachInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201652Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-0000002cf368b24cf
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Thu, 31 Dec 2026 20:16:52 GMT

<AttachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c5a91a89-1e88-44a0-b719-8a791e72d1d8</requestId>
</AttachInternetGatewayResponse>
```

#### 6. CreateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteTable
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 611
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationSet></associationSet>
    <propagatingVgwSet></propagatingVgwSet>
    <routeTableId>rtb-0000002cf369a5c5e</routeTableId>
    <routeSet>
      <item>
        <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
        <gatewayId>local</gatewayId>
        <origin>CreateRouteTable</origin>
        <state>active</state>
      </item>
    </routeSet>
    <tagSet></tagSet>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <ownerId>000000000000</ownerId>
  </routeTable>
  <requestId>7b15838d-300a-40c9-9fc9-452c80188357</requestId>
</CreateRouteTableResponse>
```

#### 7. CreateRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=0.0.0.0%2F0
&GatewayId=igw-0000002cf368b24cf
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>b0dbd9cb-9b25-409f-9576-6748ce06deff</requestId>
</CreateRouteResponse>
```

#### 8. AssociateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteTable
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&SubnetId=subnet-0000002cf366d2c52
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Thu, 31 Dec 2026 20:16:53 GMT

<AssociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationId>rtbassoc-0000002cf36aa4f24</associationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>fdd006c2-b99a-4113-8493-c6cc4fe14a8a</requestId>
</AssociateRouteTableResponse>
```

#### 9. CreateSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&GroupName=docs-adv
&GroupDescription=advanced%20demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-0000002cf36ba879e</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-0000002cf36ba879e</securityGroupArn>
  <return>true</return>
  <requestId>dfff14e0-0d9e-4c84-a8ca-cdc6b3fd38d4</requestId>
</CreateSecurityGroupResponse>
```

### IPv6 and a secondary range

#### 10. AssociateVpcCidrBlock

A secondary IPv4 range: how a VPC grows when the first range fills up.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateVpcCidrBlock
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&CidrBlock=10.1.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 455
date: Thu, 31 Dec 2026 20:16:53 GMT

<AssociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <cidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-0000002cf36dd9ba9</associationId>
    <cidrBlock>10.1.0.0/16</cidrBlock>
    <cidrBlockState>
      <state>associating</state>
    </cidrBlockState>
  </cidrBlockAssociation>
  <vpcId>vpc-0000002cf35eb5e60</vpcId>
  <requestId>82f6311b-7cb9-4a9e-88fe-085cd9015f33</requestId>
</AssociateVpcCidrBlockResponse>
```

#### 11. CreateSubnet

A subnet in the secondary range.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&CidrBlock=10.1.0.0%2F24
&AvailabilityZone=us-east-1a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1394
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subnet xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <availabilityZoneId>use1-az1</availabilityZoneId>
    <mapCustomerOwnedIpOnLaunch>false</mapCustomerOwnedIpOnLaunch>
    <ownerId>000000000000</ownerId>
    <assignIpv6AddressOnCreation>false</assignIpv6AddressOnCreation>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-0000002cf36e86ee2</subnetArn>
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
    <subnetId>subnet-0000002cf36e86ee2</subnetId>
    <state>available</state>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <cidrBlock>10.1.0.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-0000002cf1aa9454f</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>41e2f8e6-071a-4f38-a8fb-4c7e989bba7c</requestId>
</CreateSubnetResponse>
```

#### 12. AssociateVpcCidrBlock

An IPv6 range from Amazon's pool: always a `/56`, and public (IPv6 has no private ranges).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateVpcCidrBlock
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&AmazonProvidedIpv6CidrBlock=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 594
date: Thu, 31 Dec 2026 20:16:53 GMT

<AssociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-0000002cf371c0de6</associationId>
    <ipv6CidrBlock>2600:1f00:1:c900::/56</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>associating</state>
    </ipv6CidrBlockState>
    <ipv6Pool>Amazon</ipv6Pool>
    <ipv6AddressAttribute>public</ipv6AddressAttribute>
    <ipSource>amazon</ipSource>
  </ipv6CidrBlockAssociation>
  <vpcId>vpc-0000002cf35eb5e60</vpcId>
  <requestId>f775b994-bfaa-4013-81c0-318261409bc8</requestId>
</AssociateVpcCidrBlockResponse>
```

#### 13. AssociateSubnetCidrBlock

IPv6 subnets are always `/64`: here the first `/64` of the VPC's `/56`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateSubnetCidrBlock
&Version=2016-11-15
&SubnetId=subnet-0000002cf366d2c52
&Ipv6CidrBlock=2600%3A1f00%3A1%3Ac900%3A%3A%2F64
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 585
date: Thu, 31 Dec 2026 20:16:53 GMT

<AssociateSubnetCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>subnet-cidr-assoc-0000002cf3729ec8a</associationId>
    <ipv6CidrBlock>2600:1f00:1:c900::/64</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>associating</state>
    </ipv6CidrBlockState>
    <ipv6AddressAttribute>public</ipv6AddressAttribute>
    <ipSource>amazon</ipSource>
  </ipv6CidrBlockAssociation>
  <subnetId>subnet-0000002cf366d2c52</subnetId>
  <requestId>0324ea3f-a8f4-44fb-bac2-3304c6e9a3a4</requestId>
</AssociateSubnetCidrBlockResponse>
```

#### 14. CreateEgressOnlyInternetGateway

For IPv6, an egress-only internet gateway does what a NAT gateway does for IPv4: outbound connections only. There's no address translation, because IPv6 addresses are public.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEgressOnlyInternetGateway
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 494
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateEgressOnlyInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <egressOnlyInternetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet>
      <item>
        <state>attached</state>
        <vpcId>vpc-0000002cf35eb5e60</vpcId>
      </item>
    </attachmentSet>
    <egressOnlyInternetGatewayId>eigw-0000002cf373f6c72</egressOnlyInternetGatewayId>
    <tagSet></tagSet>
  </egressOnlyInternetGateway>
  <requestId>11a8212c-d233-42f4-acbf-72d7bb8705e7</requestId>
</CreateEgressOnlyInternetGatewayResponse>
```

#### 15. CreateRoute

`::/0` is IPv6's "everything".

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationIpv6CidrBlock=%3A%3A%2F0
&EgressOnlyInternetGatewayId=eigw-0000002cf373f6c72
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e913d1d1-cc89-4ea4-adb0-6a4d0c348633</requestId>
</CreateRouteResponse>
```

### Interface endpoint

#### 16. CreateVpcEndpoint

An interface endpoint for Secrets Manager: a network interface in the subnet, guarded by a security group. With private DNS, `secretsmanager.us-east-1.amazonaws.com` resolves to it from inside the VPC, so SDKs need no change.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201653Z
Content-Length: 246
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpoint
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&ServiceName=com.amazonaws.us-east-1.secretsmanager
&VpcEndpointType=Interface
&SubnetId.1=subnet-0000002cf366d2c52
&SecurityGroupId.1=sg-0000002cf36ba879e
&PrivateDnsEnabled=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1886
date: Thu, 31 Dec 2026 20:16:53 GMT

<CreateVpcEndpointResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpoint xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <vpcEndpointId>vpce-0000002cf375bde63</vpcEndpointId>
    <vpcEndpointType>Interface</vpcEndpointType>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <serviceName>com.amazonaws.us-east-1.secretsmanager</serviceName>
    <state>pending</state>
    <policyDocument>{
  &quot;Statement&quot;: [
    {
      &quot;Action&quot;: &quot;*&quot;, 
      &quot;Effect&quot;: &quot;Allow&quot;, 
      &quot;Principal&quot;: &quot;*&quot;, 
      &quot;Resource&quot;: &quot;*&quot;
    }
  ]
}</policyDocument>
    <routeTableIdSet></routeTableIdSet>
    <subnetIdSet>
      <item>subnet-0000002cf366d2c52</item>
    </subnetIdSet>
    <groupSet>
      <item>
        <groupId>sg-0000002cf36ba879e</groupId>
        <groupName>docs-adv</groupName>
      </item>
    </groupSet>
    <ipAddressType>ipv4</ipAddressType>
    <dnsOptions>
      <dnsRecordIpType>ipv4</dnsRecordIpType>
    </dnsOptions>
    <privateDnsEnabled>true</privateDnsEnabled>
    <requesterManaged>false</requesterManaged>
    <networkInterfaceIdSet>
      <item>eni-0000002cf374fd347</item>
    </networkInterfaceIdSet>
    <dnsEntrySet>
      <item>
        <dnsName>vpce-0000002cf375bde63-7pukg8jk.secretsmanager.us-east-1.vpce.amazonaws.com</dnsName>
        <hostedZoneId>Z1A7E0CC8DDEFA</hostedZoneId>
      </item>
      <item>
        <dnsName>vpce-0000002cf375bde63-7pukg8jk-us-east-1a.secretsmanager.us-east-1.vpce.amazonaws.com</dnsName>
        <hostedZoneId>Z1A7E0CC8DDEFA</hostedZoneId>
      </item>
      <item>
        <dnsName>secretsmanager.us-east-1.amazonaws.com</dnsName>
        <hostedZoneId>ZONEIDPENDING</hostedZoneId>
      </item>
      <item>
        <dnsName>secretsmanager.us-east-1.api.aws</dnsName>
        <hostedZoneId>ZONEIDPENDING</hostedZoneId>
      </item>
    </dnsEntrySet>
    <creationTimestamp>2026-12-31T20:16:53.580Z</creationTimestamp>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
    <serviceRegion>us-east-1</serviceRegion>
  </vpcEndpoint>
  <requestId>a85eb800-8cfe-49fa-88ae-c2ea3e42e5ab</requestId>
… (1 more lines)
```

#### 17. DescribeVpcEndpoints

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201654Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-0000002cf375bde63
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1915
date: Thu, 31 Dec 2026 20:16:54 GMT

<DescribeVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpointSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <vpcEndpointId>vpce-0000002cf375bde63</vpcEndpointId>
      <vpcEndpointType>Interface</vpcEndpointType>
      <vpcId>vpc-0000002cf35eb5e60</vpcId>
      <serviceName>com.amazonaws.us-east-1.secretsmanager</serviceName>
      <state>available</state>
      <policyDocument>{
  &quot;Statement&quot;: [
    {
      &quot;Action&quot;: &quot;*&quot;, 
      &quot;Effect&quot;: &quot;Allow&quot;, 
      &quot;Principal&quot;: &quot;*&quot;, 
      &quot;Resource&quot;: &quot;*&quot;
    }
  ]
}</policyDocument>
      <routeTableIdSet></routeTableIdSet>
      <subnetIdSet>
        <item>subnet-0000002cf366d2c52</item>
      </subnetIdSet>
      <groupSet>
        <item>
          <groupId>sg-0000002cf36ba879e</groupId>
          <groupName>docs-adv</groupName>
        </item>
      </groupSet>
      <ipAddressType>ipv4</ipAddressType>
      <dnsOptions>
        <dnsRecordIpType>ipv4</dnsRecordIpType>
      </dnsOptions>
      <privateDnsEnabled>true</privateDnsEnabled>
      <requesterManaged>false</requesterManaged>
      <networkInterfaceIdSet>
        <item>eni-0000002cf374fd347</item>
      </networkInterfaceIdSet>
      <dnsEntrySet>
        <item>
          <dnsName>vpce-0000002cf375bde63-7pukg8jk.secretsmanager.us-east-1.vpce.amazonaws.com</dnsName>
          <hostedZoneId>Z1A7E0CC8DDEFA</hostedZoneId>
        </item>
        <item>
          <dnsName>vpce-0000002cf375bde63-7pukg8jk-us-east-1a.secretsmanager.us-east-1.vpce.amazonaws.com</dnsName>
          <hostedZoneId>Z1A7E0CC8DDEFA</hostedZoneId>
        </item>
        <item>
          <dnsName>secretsmanager.us-east-1.amazonaws.com</dnsName>
          <hostedZoneId>Z1A7E0DA572C2D</hostedZoneId>
        </item>
        <item>
          <dnsName>secretsmanager.us-east-1.api.aws</dnsName>
          <hostedZoneId>Z1A7E0E8BFC011</hostedZoneId>
        </item>
      </dnsEntrySet>
      <creationTimestamp>2026-12-31T20:16:53.580Z</creationTimestamp>
      <tagSet></tagSet>
      <ownerId>000000000000</ownerId>
      <serviceRegion>us-east-1</serviceRegion>
    </item>
… (3 more lines)
```

### Managed prefix list

#### 18. CreateManagedPrefixList

A named list of address ranges, usable in security groups and route tables. Changing the list changes every rule that uses it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201654Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateManagedPrefixList
&Version=2016-11-15
&PrefixListName=docs-offices
&MaxEntries=5
&AddressFamily=IPv4
&Entry.1.Cidr=203.0.113.0%2F24
&Entry.1.Description=London%20office
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 601
date: Thu, 31 Dec 2026 20:16:54 GMT

<CreateManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-0000002cf379a3162</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>create-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-0000002cf379a3162</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>1</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>391992e7-d6b6-45db-b5ba-75496f592575</requestId>
</CreateManagedPrefixListResponse>
```

#### 19. DescribeManagedPrefixLists

(**waiter**, 1 s) A waiter: a prefix list can't be changed until it's `create-complete`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201655Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeManagedPrefixLists
&Version=2016-11-15
&PrefixListId.1=pl-0000002cf379a3162
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 623
date: Thu, 31 Dec 2026 20:16:55 GMT

<DescribeManagedPrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <prefixListId>pl-0000002cf379a3162</prefixListId>
      <addressFamily>IPv4</addressFamily>
      <state>create-complete</state>
      <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-0000002cf379a3162</prefixListArn>
      <prefixListName>docs-offices</prefixListName>
      <maxEntries>5</maxEntries>
      <version>1</version>
      <tagSet></tagSet>
      <ownerId>000000000000</ownerId>
    </item>
  </prefixListSet>
  <requestId>7e7876c0-9d63-499e-84b5-24f54e6199cf</requestId>
</DescribeManagedPrefixListsResponse>
```

#### 20. ModifyManagedPrefixList

Adds an entry. `CurrentVersion` guards against two editors overwriting each other.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201655Z
Content-Length: 172
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyManagedPrefixList
&Version=2016-11-15
&PrefixListId=pl-0000002cf379a3162
&CurrentVersion=1
&AddEntry.1.Cidr=198.51.100.0%2F24
&AddEntry.1.Description=Paris%20office
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 601
date: Thu, 31 Dec 2026 20:16:55 GMT

<ModifyManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-0000002cf379a3162</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>modify-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-0000002cf379a3162</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>1</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>54a9afe9-4e2f-4ab4-8c72-06ea2b2971ad</requestId>
</ModifyManagedPrefixListResponse>
```

#### 21. DescribeManagedPrefixLists

(**waiter**, 1 s) Waits for `modify-complete`: version 2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeManagedPrefixLists
&Version=2016-11-15
&PrefixListId.1=pl-0000002cf379a3162
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 623
date: Thu, 31 Dec 2026 20:16:57 GMT

<DescribeManagedPrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <prefixListId>pl-0000002cf379a3162</prefixListId>
      <addressFamily>IPv4</addressFamily>
      <state>modify-complete</state>
      <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-0000002cf379a3162</prefixListArn>
      <prefixListName>docs-offices</prefixListName>
      <maxEntries>5</maxEntries>
      <version>2</version>
      <tagSet></tagSet>
      <ownerId>000000000000</ownerId>
    </item>
  </prefixListSet>
  <requestId>2aa39344-eb23-4f64-8bf7-b355b9cdee77</requestId>
</DescribeManagedPrefixListsResponse>
```

#### 22. GetManagedPrefixListEntries

Both offices.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetManagedPrefixListEntries
&Version=2016-11-15
&PrefixListId=pl-0000002cf379a3162
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 411
date: Thu, 31 Dec 2026 20:16:57 GMT

<GetManagedPrefixListEntriesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <entrySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <cidr>198.51.100.0/24</cidr>
      <description>Paris office</description>
    </item>
    <item>
      <cidr>203.0.113.0/24</cidr>
      <description>London office</description>
    </item>
  </entrySet>
  <requestId>d7b42111-b04b-4301-8dc5-4dd613deab2d</requestId>
</GetManagedPrefixListEntriesResponse>
```

#### 23. AuthorizeSecurityGroupIngress

SSH from the offices: one rule, whatever the list contains.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-0000002cf36ba879e
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=22
&IpPermissions.1.ToPort=22
&IpPermissions.1.PrefixListIds.1.PrefixListId=pl-0000002cf379a3162
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 740
date: Thu, 31 Dec 2026 20:16:57 GMT

<AuthorizeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-0000002cf37ae4964</securityGroupRuleId>
      <groupId>sg-0000002cf36ba879e</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>22</fromPort>
      <toPort>22</toPort>
      <prefixListId>pl-0000002cf379a3162</prefixListId>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-0000002cf37ae4964</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>ac064d2d-97fd-4b19-bbed-bc032eeb3c1e</requestId>
</AuthorizeSecurityGroupIngressResponse>
```

### Flow logs

#### 24. CreateBucket

Flow logs need a destination: an S3 bucket (an S3 `PUT`, not an EC2 call).

**Request**

```http
PUT /docs-flow-logs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
x-amz-bucket-arn: arn:aws:s3:::docs-flow-logs
location: /docs-flow-logs
x-amz-request-id: 0000000000000000
x-amz-id-2: tta8xMphVKOFJ7m6l1MJ6UMrwv0wZGRWBQmqXRbcZ/cTIY7Ps7NIenEgOymj5wNj
server: AmazonS3
content-length: 0
date: Thu, 31 Dec 2026 20:16:57 GMT
```

#### 25. CreateFlowLogs

Records accepted and rejected traffic for the whole VPC. Errors per resource come back inside a `200` response, in `unsuccessful`, so check it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateFlowLogs
&Version=2016-11-15
&ResourceType=VPC
&ResourceId.1=vpc-0000002cf35eb5e60
&TrafficType=ALL
&LogDestinationType=s3
&LogDestination=arn%3Aaws%3As3%3A%3A%3Adocs-flow-logs
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 318
date: Thu, 31 Dec 2026 20:16:57 GMT

<CreateFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <clientToken>/C810B1wdzNCMzpcGNSTcicj+aF7+/Rq9Jo79dGEjbU=</clientToken>
  <flowLogIdSet>
    <item>fl-0000002cf37b8fb1a</item>
  </flowLogIdSet>
  <unsuccessful></unsuccessful>
  <requestId>6c5bd934-0df6-4d5a-8aa5-256fdd5542f4</requestId>
</CreateFlowLogsResponse>
```

#### 26. DescribeFlowLogs

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFlowLogs
&Version=2016-11-15
&FlowLogId.1=fl-0000002cf37b8fb1a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1028
date: Thu, 31 Dec 2026 20:16:57 GMT

<DescribeFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <flowLogSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <creationTime>2026-12-31T20:16:57.222Z</creationTime>
      <deliverLogsStatus>SUCCESS</deliverLogsStatus>
      <flowLogId>fl-0000002cf37b8fb1a</flowLogId>
      <flowLogStatus>ACTIVE</flowLogStatus>
      <resourceId>vpc-0000002cf35eb5e60</resourceId>
      <trafficType>ALL</trafficType>
      <logDestinationType>s3</logDestinationType>
      <logDestination>arn:aws:s3:::docs-flow-logs</logDestination>
      <logFormat>${version} ${account-id} ${interface-id} ${srcaddr} ${dstaddr} ${srcport} ${dstport} ${protocol} ${packets} ${bytes} ${start} ${end} ${action} ${log-status}</logFormat>
      <tagSet></tagSet>
      <maxAggregationInterval>600</maxAggregationInterval>
      <destinationOptions>
        <fileFormat>plain-text</fileFormat>
        <hiveCompatiblePartitions>false</hiveCompatiblePartitions>
        <perHourPartition>false</perHourPartition>
      </destinationOptions>
    </item>
  </flowLogSet>
  <requestId>79a8eb25-7e30-45c9-b24a-658aeecf2a7e</requestId>
</DescribeFlowLogsResponse>
```

### DHCP options

#### 27. CreateDhcpOptions

What instances get from DHCP: here a search domain, with Amazon's resolver.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 214
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDhcpOptions
&Version=2016-11-15
&DhcpConfiguration.1.Key=domain-name
&DhcpConfiguration.1.Value.1=corp.example.com
&DhcpConfiguration.2.Key=domain-name-servers
&DhcpConfiguration.2.Value.1=AmazonProvidedDNS
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 608
date: Thu, 31 Dec 2026 20:16:57 GMT

<CreateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <dhcpOptions xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <tagSet></tagSet>
    <dhcpOptionsId>dopt-0000002cf37ca1979</dhcpOptionsId>
    <dhcpConfigurationSet>
      <item>
        <key>domain-name</key>
        <valueSet>
          <item>
            <value>corp.example.com</value>
          </item>
        </valueSet>
      </item>
      <item>
        <key>domain-name-servers</key>
        <valueSet>
          <item>
            <value>AmazonProvidedDNS</value>
          </item>
        </valueSet>
      </item>
    </dhcpConfigurationSet>
    <type>vpc</type>
  </dhcpOptions>
  <requestId>cedbb611-0ed9-4999-879c-b5528535d36e</requestId>
</CreateDhcpOptionsResponse>
```

#### 28. AssociateDhcpOptions

One DHCP options set per VPC. A set can't be changed, only replaced.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=dopt-0000002cf37ca1979
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Thu, 31 Dec 2026 20:16:57 GMT

<AssociateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>05594b32-e670-4a89-8097-47887d3fd7ab</requestId>
</AssociateDhcpOptionsResponse>
```

### Transit Gateway

#### 29. CreateTransitGateway

A regional hub. Default association and propagation are off here, so the routing below is explicit.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201657Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGateway
&Version=2016-11-15
&Description=docs%20hub
&Options.DefaultRouteTableAssociation=disable
&Options.DefaultRouteTablePropagation=disable
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1103
date: Thu, 31 Dec 2026 20:16:57 GMT

<CreateTransitGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-0000002cf37df08c9</transitGatewayArn>
    <state>pending</state>
    <ownerId>000000000000</ownerId>
    <description>docs hub</description>
    <creationTime>2026-12-31T20:16:57.414Z</creationTime>
    <options>
      <amazonSideAsn>64512</amazonSideAsn>
      <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
      <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
      <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
      <vpnEcmpSupport>enable</vpnEcmpSupport>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
      <multicastSupport>disable</multicastSupport>
      <encryptionSupport>
        <encryptionState>disabled</encryptionState>
      </encryptionSupport>
    </options>
    <tagSet></tagSet>
  </transitGateway>
  <requestId>1e6a9cef-dfd0-4fd6-b889-22ac41660ebc</requestId>
</CreateTransitGatewayResponse>
```

#### 30. DescribeTransitGateways

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201658Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGateways
&Version=2016-11-15
&TransitGatewayIds.1=tgw-0000002cf37df08c9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1130
date: Thu, 31 Dec 2026 20:16:58 GMT

<DescribeTransitGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
      <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-0000002cf37df08c9</transitGatewayArn>
      <state>available</state>
      <ownerId>000000000000</ownerId>
      <description>docs hub</description>
      <creationTime>2026-12-31T20:16:57.414Z</creationTime>
      <options>
        <amazonSideAsn>64512</amazonSideAsn>
        <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
        <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
        <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
        <vpnEcmpSupport>enable</vpnEcmpSupport>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
        <multicastSupport>disable</multicastSupport>
        <encryptionSupport>
          <encryptionState>disabled</encryptionState>
        </encryptionSupport>
      </options>
      <tagSet></tagSet>
    </item>
  </transitGatewaySet>
  <requestId>723c8b7d-eccc-4c64-b07a-09cb5e15df97</requestId>
</DescribeTransitGatewaysResponse>
```

#### 31. CreateTransitGatewayVpcAttachment

Attaches the VPC, through a network interface in one subnet per AZ.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201658Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayId=tgw-0000002cf37df08c9
&VpcId=vpc-0000002cf35eb5e60
&SubnetIds.1=subnet-0000002cf366d2c52
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 861
date: Thu, 31 Dec 2026 20:16:58 GMT

<CreateTransitGatewayVpcAttachmentResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <vpcOwnerId>000000000000</vpcOwnerId>
    <state>pending</state>
    <subnetIds>
      <item>subnet-0000002cf366d2c52</item>
    </subnetIds>
    <creationTime>2026-12-31T20:16:58.580Z</creationTime>
    <options>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
      <ipv6Support>disable</ipv6Support>
      <applianceModeSupport>disable</applianceModeSupport>
    </options>
  </transitGatewayVpcAttachment>
  <requestId>a046b9da-d957-4462-84ca-1565d20953f0</requestId>
</CreateTransitGatewayVpcAttachmentResponse>
```

#### 32. DescribeTransitGatewayVpcAttachments

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201659Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayVpcAttachments
&Version=2016-11-15
&TransitGatewayAttachmentIds.1=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 884
date: Thu, 31 Dec 2026 20:16:59 GMT

<DescribeTransitGatewayVpcAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachments>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
      <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
      <vpcId>vpc-0000002cf35eb5e60</vpcId>
      <vpcOwnerId>000000000000</vpcOwnerId>
      <state>available</state>
      <subnetIds>
        <item>subnet-0000002cf366d2c52</item>
      </subnetIds>
      <creationTime>2026-12-31T20:16:58.580Z</creationTime>
      <options>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
        <ipv6Support>disable</ipv6Support>
        <applianceModeSupport>disable</applianceModeSupport>
      </options>
    </item>
  </transitGatewayVpcAttachments>
  <requestId>96d0f824-18a5-4a56-9209-fc165a761f3f</requestId>
</DescribeTransitGatewayVpcAttachmentsResponse>
```

#### 33. CreateTransitGatewayRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201659Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayId=tgw-0000002cf37df08c9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 653
date: Thu, 31 Dec 2026 20:16:59 GMT

<CreateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-0000002cf37ffeec5</transitGatewayRouteTableId>
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <state>pending</state>
    <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
    <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
    <creationTime>2026-12-31T20:16:59.755Z</creationTime>
    <tagSet></tagSet>
  </transitGatewayRouteTable>
  <requestId>804abc61-7e5b-46cc-ac27-73cc3b9044f7</requestId>
</CreateTransitGatewayRouteTableResponse>
```

#### 34. DescribeTransitGatewayRouteTables

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201700Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayRouteTables
&Version=2016-11-15
&TransitGatewayRouteTableIds.1=tgw-rtb-0000002cf37ffeec5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 676
date: Thu, 31 Dec 2026 20:17:00 GMT

<DescribeTransitGatewayRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTables>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayRouteTableId>tgw-rtb-0000002cf37ffeec5</transitGatewayRouteTableId>
      <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
      <state>available</state>
      <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
      <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
      <creationTime>2026-12-31T20:16:59.755Z</creationTime>
      <tagSet></tagSet>
    </item>
  </transitGatewayRouteTables>
  <requestId>1b276716-9ffa-4f0b-a9a9-aad5d06f7e6a</requestId>
</DescribeTransitGatewayRouteTablesResponse>
```

#### 35. AssociateTransitGatewayRouteTable

Traffic arriving from the VPC is routed with this table.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201700Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
&TransitGatewayAttachmentId=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 540
date: Thu, 31 Dec 2026 20:17:00 GMT

<AssociateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <association xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-0000002cf37ffeec5</transitGatewayRouteTableId>
    <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
    <resourceId>vpc-0000002cf35eb5e60</resourceId>
    <resourceType>vpc</resourceType>
    <state>associating</state>
  </association>
  <requestId>1d2486f7-d523-4165-9231-c16c47d12cf1</requestId>
</AssociateTransitGatewayRouteTableResponse>
```

#### 36. CreateTransitGatewayRoute

A route on the transit gateway: this VPC's range is reached through its attachment.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201700Z
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRoute
&Version=2016-11-15
&DestinationCidrBlock=10.0.0.0%2F16
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
&TransitGatewayAttachmentId=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 568
date: Thu, 31 Dec 2026 20:17:00 GMT

<CreateTransitGatewayRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <route xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
    <transitGatewayAttachments>
      <item>
        <resourceId>vpc-0000002cf35eb5e60</resourceId>
        <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
        <resourceType>vpc</resourceType>
      </item>
    </transitGatewayAttachments>
    <type>static</type>
    <state>active</state>
  </route>
  <requestId>da375a2d-49fc-4537-8328-6430cb894f26</requestId>
</CreateTransitGatewayRouteResponse>
```

#### 37. CreateRoute

And in the VPC: other networks (here `172.16.0.0/12`) go to the transit gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201701Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=172.16.0.0%2F12
&TransitGatewayId=tgw-0000002cf37df08c9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:01 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>f730728a-9e86-4043-8a3e-6a11953e270d</requestId>
</CreateRouteResponse>
```

### Site-to-Site VPN

#### 38. CreateCustomerGateway

Describes your side: the office router's public IP and BGP number.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201701Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCustomerGateway
&Version=2016-11-15
&Type=ipsec.1
&BgpAsn=65000
&IpAddress=203.0.113.10
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 477
date: Thu, 31 Dec 2026 20:17:01 GMT

<CreateCustomerGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <customerGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <tagSet></tagSet>
    <customerGatewayId>cgw-0000002cf380c2420</customerGatewayId>
    <state>available</state>
    <type>ipsec.1</type>
    <ipAddress>203.0.113.10</ipAddress>
    <bgpAsn>65000</bgpAsn>
    <certificatePinning>false</certificatePinning>
  </customerGateway>
  <requestId>9e6bac29-f8d9-499f-832f-196609d2e15d</requestId>
</CreateCustomerGatewayResponse>
```

#### 39. CreateVpnGateway

The AWS side, attached to the VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201701Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnGateway
&Version=2016-11-15
&Type=ipsec.1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 405
date: Thu, 31 Dec 2026 20:17:01 GMT

<CreateVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <amazonSideAsn>64512</amazonSideAsn>
    <tagSet></tagSet>
    <vpnGatewayId>vgw-0000002cf381d0d0e</vpnGatewayId>
    <state>pending</state>
    <type>ipsec.1</type>
    <attachments></attachments>
  </vpnGateway>
  <requestId>f6272411-773f-443b-8985-211a0ad95f1f</requestId>
</CreateVpnGatewayResponse>
```

#### 40. AttachVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201701Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachVpnGateway
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&VpnGatewayId=vgw-0000002cf381d0d0e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 292
date: Thu, 31 Dec 2026 20:17:01 GMT

<AttachVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <attachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <state>attached</state>
  </attachment>
  <requestId>f7ba4ecd-36bf-4c7d-bb23-14c870fc0165</requestId>
</AttachVpnGatewayResponse>
```

#### 41. CreateVpnConnection

Two IPsec tunnels between them. The response includes each tunnel's pre-shared key and a configuration for your router; both are redacted here.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201701Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnection
&Version=2016-11-15
&Type=ipsec.1
&CustomerGatewayId=cgw-0000002cf380c2420
&VpnGatewayId=vgw-0000002cf381d0d0e
&Options.StaticRoutesOnly=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 10704
date: Thu, 31 Dec 2026 20:17:01 GMT

<CreateVpnConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnConnection xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <category>VPN</category>
    <gatewayAssociationState>associating</gatewayAssociationState>
    <options>
      <enableAcceleration>false</enableAcceleration>
      <staticRoutesOnly>true</staticRoutesOnly>
      <localIpv4NetworkCidr>0.0.0.0/0</localIpv4NetworkCidr>
      <remoteIpv4NetworkCidr>0.0.0.0/0</remoteIpv4NetworkCidr>
      <outsideIpAddressType>PublicIpv4</outsideIpAddressType>
      <tunnelInsideIpVersion>ipv4</tunnelInsideIpVersion>
      <tunnelOptionSet>
        <item>
          <outsideIpAddress>3.0.0.4</outsideIpAddress>
          <tunnelInsideCidr>169.254.0.4/30</tunnelInsideCidr>
          <preSharedKey><redacted></preSharedKey>
          <phase1LifetimeSeconds>28800</phase1LifetimeSeconds>
          <phase2LifetimeSeconds>3600</phase2LifetimeSeconds>
          <rekeyMarginTimeSeconds>270</rekeyMarginTimeSeconds>
          <rekeyFuzzPercentage>100</rekeyFuzzPercentage>
          <replayWindowSize>1024</replayWindowSize>
          <dpdTimeoutSeconds>30</dpdTimeoutSeconds>
          <dpdTimeoutAction>clear</dpdTimeoutAction>
          <phase1EncryptionAlgorithmSet>
            <item>
              <value>AES128</value>
            </item>
            <item>
              <value>AES256</value>
            </item>
            <item>
              <value>AES128-GCM-16</value>
            </item>
            <item>
              <value>AES256-GCM-16</value>
            </item>
          </phase1EncryptionAlgorithmSet>
          <phase2EncryptionAlgorithmSet>
            <item>
              <value>AES128</value>
            </item>
            <item>
              <value>AES256</value>
            </item>
            <item>
              <value>AES128-GCM-16</value>
            </item>
            <item>
              <value>AES256-GCM-16</value>
            </item>
          </phase2EncryptionAlgorithmSet>
          <phase1IntegrityAlgorithmSet>
            <item>
              <value>SHA1</value>
            </item>
            <item>
              <value>SHA2-256</value>
            </item>
            <item>
              <value>SHA2-384</value>
… (308 more lines)
```

#### 42. DescribeVpnConnections

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201702Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpnConnections
&Version=2016-11-15
&VpnConnectionId.1=vpn-0000002cf38281695
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 10730
date: Thu, 31 Dec 2026 20:17:02 GMT

<DescribeVpnConnectionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnConnectionSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <category>VPN</category>
      <gatewayAssociationState>associated</gatewayAssociationState>
      <options>
        <enableAcceleration>false</enableAcceleration>
        <staticRoutesOnly>true</staticRoutesOnly>
        <localIpv4NetworkCidr>0.0.0.0/0</localIpv4NetworkCidr>
        <remoteIpv4NetworkCidr>0.0.0.0/0</remoteIpv4NetworkCidr>
        <outsideIpAddressType>PublicIpv4</outsideIpAddressType>
        <tunnelInsideIpVersion>ipv4</tunnelInsideIpVersion>
        <tunnelOptionSet>
          <item>
            <outsideIpAddress>3.0.0.4</outsideIpAddress>
            <tunnelInsideCidr>169.254.0.4/30</tunnelInsideCidr>
            <preSharedKey><redacted></preSharedKey>
            <phase1LifetimeSeconds>28800</phase1LifetimeSeconds>
            <phase2LifetimeSeconds>3600</phase2LifetimeSeconds>
            <rekeyMarginTimeSeconds>270</rekeyMarginTimeSeconds>
            <rekeyFuzzPercentage>100</rekeyFuzzPercentage>
            <replayWindowSize>1024</replayWindowSize>
            <dpdTimeoutSeconds>30</dpdTimeoutSeconds>
            <dpdTimeoutAction>clear</dpdTimeoutAction>
            <phase1EncryptionAlgorithmSet>
              <item>
                <value>AES128</value>
              </item>
              <item>
                <value>AES256</value>
              </item>
              <item>
                <value>AES128-GCM-16</value>
              </item>
              <item>
                <value>AES256-GCM-16</value>
              </item>
            </phase1EncryptionAlgorithmSet>
            <phase2EncryptionAlgorithmSet>
              <item>
                <value>AES128</value>
              </item>
              <item>
                <value>AES256</value>
              </item>
              <item>
                <value>AES128-GCM-16</value>
              </item>
              <item>
                <value>AES256-GCM-16</value>
              </item>
            </phase2EncryptionAlgorithmSet>
            <phase1IntegrityAlgorithmSet>
              <item>
                <value>SHA1</value>
              </item>
              <item>
                <value>SHA2-256</value>
              </item>
              <item>
… (310 more lines)
```

#### 43. CreateVpnConnectionRoute

With static routing, AWS needs to be told the office's range.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201702Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnectionRoute
&Version=2016-11-15
&VpnConnectionId=vpn-0000002cf38281695
&DestinationCidrBlock=192.168.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Thu, 31 Dec 2026 20:17:02 GMT

<CreateVpnConnectionRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>cf7614e1-0415-4447-9727-192d97a571e1</requestId>
</CreateVpnConnectionRouteResponse>
```

#### 44. CreateRoute

And the VPC side: the office's range goes to the VPN gateway. (`EnableVgwRoutePropagation` adds the routes a VPN gateway knows to a route table automatically, which matters with BGP, where they change.)

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201702Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=192.168.0.0%2F16
&GatewayId=vgw-0000002cf381d0d0e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:02 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>0d504f03-5671-4626-a263-13c37cea23c7</requestId>
</CreateRouteResponse>
```

### Reachability Analyzer

#### 45. RunInstances

Something to reach.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201702Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
&MinCount=1
&MaxCount=1
&SubnetId=subnet-0000002cf366d2c52
&SecurityGroupId.1=sg-0000002cf36ba879e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4354
date: Thu, 31 Dec 2026 20:17:02 GMT

<RunInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationId>r-0000009c41ba9454f</reservationId>
  <ownerId>000000000000</ownerId>
  <groupSet></groupSet>
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <architecture>x86_64</architecture>
      <blockDeviceMapping></blockDeviceMapping>
      <clientToken></clientToken>
      <ebsOptimized>false</ebsOptimized>
      <enaSupport>true</enaSupport>
      <hypervisor>xen</hypervisor>
      <networkInterfaceSet>
        <item>
          <attachment>
            <attachTime>2026-12-31T20:17:02.532Z</attachTime>
            <attachmentId>eni-attach-0000002cf384ec23f</attachmentId>
            <deleteOnTermination>true</deleteOnTermination>
            <deviceIndex>0</deviceIndex>
            <status>attaching</status>
            <networkCardIndex>0</networkCardIndex>
          </attachment>
          <description></description>
          <groupSet>
            <item>
              <groupId>sg-0000002cf36ba879e</groupId>
              <groupName>docs-adv</groupName>
            </item>
          </groupSet>
          <ipv6AddressesSet></ipv6AddressesSet>
          <macAddress>02:00:00:00:01:de</macAddress>
          <networkInterfaceId>eni-0000002cf385fbc9d</networkInterfaceId>
          <ownerId>000000000000</ownerId>
          <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
          <privateIpAddress>10.0.0.5</privateIpAddress>
          <privateIpAddressesSet>
            <item>
              <primary>true</primary>
              <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
              <privateIpAddress>10.0.0.5</privateIpAddress>
            </item>
          </privateIpAddressesSet>
          <sourceDestCheck>true</sourceDestCheck>
          <status>in-use</status>
          <subnetId>subnet-0000002cf366d2c52</subnetId>
          <vpcId>vpc-0000002cf35eb5e60</vpcId>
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
          <groupId>sg-0000002cf36ba879e</groupId>
… (82 more lines)
```

#### 46. DescribeInstances

(**waiter**, 1 s) A waiter for `running`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201703Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0126d65ed984a5e90
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4735
date: Thu, 31 Dec 2026 20:17:03 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-0000009c41ba9454f</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping>
            <item>
              <deviceName>/dev/xvda</deviceName>
              <ebs>
                <attachTime>2026-12-31T20:17:02.532Z</attachTime>
                <deleteOnTermination>true</deleteOnTermination>
                <status>attached</status>
                <volumeId>vol-0000002cf383bd192</volumeId>
                <operator>
                  <managed>false</managed>
                  <hiddenByDefault>false</hiddenByDefault>
                </operator>
                <ebsCardIndex>0</ebsCardIndex>
                <trimState>disabled</trimState>
              </ebs>
            </item>
          </blockDeviceMapping>
          <clientToken></clientToken>
          <ebsOptimized>false</ebsOptimized>
          <enaSupport>true</enaSupport>
          <hypervisor>xen</hypervisor>
          <networkInterfaceSet>
            <item>
              <attachment>
                <attachTime>2026-12-31T20:17:02.532Z</attachTime>
                <attachmentId>eni-attach-0000002cf384ec23f</attachmentId>
                <deleteOnTermination>true</deleteOnTermination>
                <deviceIndex>0</deviceIndex>
                <status>attached</status>
                <networkCardIndex>0</networkCardIndex>
              </attachment>
              <description></description>
              <groupSet>
                <item>
                  <groupId>sg-0000002cf36ba879e</groupId>
                  <groupName>docs-adv</groupName>
                </item>
              </groupSet>
              <ipv6AddressesSet></ipv6AddressesSet>
              <macAddress>02:00:00:00:01:de</macAddress>
              <networkInterfaceId>eni-0000002cf385fbc9d</networkInterfaceId>
              <ownerId>000000000000</ownerId>
              <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
              <privateIpAddress>10.0.0.5</privateIpAddress>
              <privateIpAddressesSet>
                <item>
                  <primary>true</primary>
                  <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
                  <privateIpAddress>10.0.0.5</privateIpAddress>
                </item>
              </privateIpAddressesSet>
… (99 more lines)
```

#### 47. CreateNetworkInsightsPath

The question to answer: can SSH get from the internet gateway to the instance? `ClientToken` is an idempotency token: SDKs fill it in themselves (it's `@idempotencyToken` in the Smithy model), but a raw request must send one.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201703Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInsightsPath
&Version=2016-11-15
&Source=igw-0000002cf368b24cf
&Destination=i-0126d65ed984a5e90
&Protocol=tcp
&DestinationPort=22
&ClientToken=406ad86b-f525-45cf-9ac5-5dedd102ac80
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 989
date: Thu, 31 Dec 2026 20:17:03 GMT

<CreateNetworkInsightsPathResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsPath xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <networkInsightsPathId>nip-0000002cf387b5707</networkInsightsPathId>
    <networkInsightsPathArn>arn:aws:ec2:us-east-1:000000000000:network-insights-path/nip-0000002cf387b5707</networkInsightsPathArn>
    <createdDate>2026-12-31T20:17:03.715Z</createdDate>
    <source>igw-0000002cf368b24cf</source>
    <destination>i-0126d65ed984a5e90</destination>
    <sourceArn>arn:aws:ec2:us-east-1:000000000000:internet-gateway/igw-0000002cf368b24cf</sourceArn>
    <destinationArn>arn:aws:ec2:us-east-1:000000000000:instance/i-0126d65ed984a5e90</destinationArn>
    <protocol>tcp</protocol>
    <destinationPort>22</destinationPort>
    <tagSet></tagSet>
    <filterAtSource>
      <destinationPortRange>
        <fromPort>22</fromPort>
        <toPort>22</toPort>
      </destinationPortRange>
    </filterAtSource>
  </networkInsightsPath>
  <requestId>e0fc6a5a-f5b3-4b54-a156-b84b99333dbe</requestId>
</CreateNetworkInsightsPathResponse>
```

#### 48. StartNetworkInsightsAnalysis

Analyses the configuration (routes, gateways, security groups, ACLs) without sending any traffic.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201703Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsPathId=nip-0000002cf387b5707
&ClientToken=3be92222-3176-40a8-be66-f6b9b14e57f1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 654
date: Thu, 31 Dec 2026 20:17:03 GMT

<StartNetworkInsightsAnalysisResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysis xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <networkInsightsAnalysisId>nia-0000002cf3888b22e</networkInsightsAnalysisId>
    <networkInsightsAnalysisArn>arn:aws:ec2:us-east-1:000000000000:network-insights-analysis/nia-0000002cf3888b22e</networkInsightsAnalysisArn>
    <networkInsightsPathId>nip-0000002cf387b5707</networkInsightsPathId>
    <startDate>2026-12-31T20:17:03.776Z</startDate>
    <status>running</status>
    <tagSet></tagSet>
  </networkInsightsAnalysis>
  <requestId>ec28540d-7b8f-4472-a696-451b975a24e9</requestId>
</StartNetworkInsightsAnalysisResponse>
```

#### 49. DescribeNetworkInsightsAnalyses

(**waiter**, 1 s) A waiter for the analysis to finish. The answer is in `networkPathFound`: `true`, followed by the hops on the way to the instance (cut short here).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201704Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsAnalyses
&Version=2016-11-15
&NetworkInsightsAnalysisId.1=nia-0000002cf3888b22e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 11929
date: Thu, 31 Dec 2026 20:17:04 GMT

<DescribeNetworkInsightsAnalysesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysisSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <networkInsightsAnalysisId>nia-0000002cf3888b22e</networkInsightsAnalysisId>
      <networkInsightsAnalysisArn>arn:aws:ec2:us-east-1:000000000000:network-insights-analysis/nia-0000002cf3888b22e</networkInsightsAnalysisArn>
      <networkInsightsPathId>nip-0000002cf387b5707</networkInsightsPathId>
      <startDate>2026-12-31T20:17:03.776Z</startDate>
      <status>succeeded</status>
      <networkPathFound>true</networkPathFound>
      <forwardPathComponentSet>
        <item>
          <sequenceNumber>1</sequenceNumber>
          <component>
            <id>igw-0000002cf368b24cf</id>
            <arn>arn:aws:ec2:us-east-1:000000000000:internet-gateway/igw-0000002cf368b24cf</arn>
          </component>
          <outboundHeader>
            <destinationAddressSet>
              <item>10.0.0.5</item>
            </destinationAddressSet>
            <destinationPortRangeSet>
              <item>
                <from>22</from>
                <to>22</to>
              </item>
            </destinationPortRangeSet>
            <protocol>tcp</protocol>
            <sourceAddressSet>
              <item>0.0.0.0/0</item>
            </sourceAddressSet>
          </outboundHeader>
          <inboundHeader>
            <destinationAddressSet>
              <item>10.0.0.5</item>
            </destinationAddressSet>
            <destinationPortRangeSet>
              <item>
                <from>22</from>
                <to>22</to>
              </item>
            </destinationPortRangeSet>
            <protocol>tcp</protocol>
            <sourceAddressSet>
              <item>0.0.0.0/0</item>
            </sourceAddressSet>
          </inboundHeader>
          <subnet>
            <id>subnet-0000002cf366d2c52</id>
            <arn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-0000002cf366d2c52</arn>
            <name>docs-adv-a</name>
          </subnet>
          <vpc>
            <id>vpc-0000002cf35eb5e60</id>
            <arn>arn:aws:ec2:us-east-1:000000000000:vpc/vpc-0000002cf35eb5e60</arn>
            <name>docs-adv-vpc</name>
          </vpc>
        </item>
        <item>
          <sequenceNumber>2</sequenceNumber>
          <component>
… (468 more lines)
```

### Delete

#### 50. DeleteNetworkInsightsAnalysis

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201704Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsAnalysisId=nia-0000002cf3888b22e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 262
date: Thu, 31 Dec 2026 20:17:04 GMT

<DeleteNetworkInsightsAnalysisResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysisId>nia-0000002cf3888b22e</networkInsightsAnalysisId>
  <requestId>43a7d7bc-0ced-40f3-8082-612004d294dd</requestId>
</DeleteNetworkInsightsAnalysisResponse>
```

#### 51. DeleteNetworkInsightsPath

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201704Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsPath
&Version=2016-11-15
&NetworkInsightsPathId=nip-0000002cf387b5707
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 246
date: Thu, 31 Dec 2026 20:17:04 GMT

<DeleteNetworkInsightsPathResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsPathId>nip-0000002cf387b5707</networkInsightsPathId>
  <requestId>ef1b8ae6-5804-4d26-b13b-6ed9acc5aa24</requestId>
</DeleteNetworkInsightsPathResponse>
```

#### 52. TerminateInstances

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201705Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstances
&Version=2016-11-15
&InstanceId.1=i-0126d65ed984a5e90
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 434
date: Thu, 31 Dec 2026 20:17:05 GMT

<TerminateInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-0126d65ed984a5e90</instanceId>
      <currentState>
        <code>32</code>
        <name>shutting-down</name>
      </currentState>
      <previousState>
        <code>16</code>
        <name>running</name>
      </previousState>
    </item>
  </instancesSet>
  <requestId>7ca1b0de-898c-4b13-a5d4-c3825ddba596</requestId>
</TerminateInstancesResponse>
```

#### 53. DescribeInstances

(**waiter**, 1 s) A waiter for `terminated`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0126d65ed984a5e90
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 3085
date: Thu, 31 Dec 2026 20:17:06 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-0000009c41ba9454f</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping></blockDeviceMapping>
          <clientToken></clientToken>
          <ebsOptimized>false</ebsOptimized>
          <enaSupport>true</enaSupport>
          <hypervisor>xen</hypervisor>
          <networkInterfaceSet></networkInterfaceSet>
          <rootDeviceName>/dev/xvda</rootDeviceName>
          <rootDeviceType>ebs</rootDeviceType>
          <groupSet></groupSet>
          <sourceDestCheck>true</sourceDestCheck>
          <stateReason>
            <code>Client.UserInitiatedShutdown</code>
            <message>Client.UserInitiatedShutdown: User initiated shutdown</message>
          </stateReason>
          <virtualizationType>hvm</virtualizationType>
          <cpuOptions>
            <coreCount>1</coreCount>
            <threadsPerCore>2</threadsPerCore>
          </cpuOptions>
          <capacityReservationSpecification>
            <capacityReservationPreference>open</capacityReservationPreference>
          </capacityReservationSpecification>
          <hibernationOptions>
            <configured>false</configured>
          </hibernationOptions>
          <metadataOptions>
            <state>pending</state>
            <httpTokens>required</httpTokens>
            <httpPutResponseHopLimit>2</httpPutResponseHopLimit>
            <httpEndpoint>enabled</httpEndpoint>
            <httpProtocolIpv6>disabled</httpProtocolIpv6>
            <instanceMetadataTags>disabled</instanceMetadataTags>
            <httpProtocolIpv4>enabled</httpProtocolIpv4>
          </metadataOptions>
          <enclaveOptions>
            <enabled>false</enabled>
          </enclaveOptions>
          <bootMode>uefi-preferred</bootMode>
          <platformDetails>Linux/UNIX</platformDetails>
          <usageOperation>RunInstances</usageOperation>
          <usageOperationUpdateTime>2026-12-31T20:17:02.532Z</usageOperationUpdateTime>
          <privateDnsNameOptions>
            <hostnameType>ip-name</hostnameType>
            <enableResourceNameDnsARecord>false</enableResourceNameDnsARecord>
            <enableResourceNameDnsAAAARecord>false</enableResourceNameDnsAAAARecord>
          </privateDnsNameOptions>
          <maintenanceOptions>
            <autoRecovery>default</autoRecovery>
            <rebootMigration>default</rebootMigration>
          </maintenanceOptions>
          <currentInstanceBootMode>uefi</currentInstanceBootMode>
… (36 more lines)
```

#### 54. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=192.168.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>ed281770-7de8-436f-ba98-2e2a44c1798e</requestId>
</DeleteRouteResponse>
```

#### 55. DeleteVpnConnection

Its routes go with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnConnection
&Version=2016-11-15
&VpnConnectionId=vpn-0000002cf38281695
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 187
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteVpnConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>9807c229-0f1d-4436-a266-5f0311cbf375</requestId>
</DeleteVpnConnectionResponse>
```

#### 56. DetachVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachVpnGateway
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
&VpnGatewayId=vgw-0000002cf381d0d0e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Thu, 31 Dec 2026 20:17:06 GMT

<DetachVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>56653781-2021-43b5-9dc8-b21bd9c6d1c3</requestId>
</DetachVpnGatewayResponse>
```

#### 57. DeleteVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnGateway
&Version=2016-11-15
&VpnGatewayId=vgw-0000002cf381d0d0e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4af0eb25-8a3f-400f-a9b2-fb3ee7e66dac</requestId>
</DeleteVpnGatewayResponse>
```

#### 58. DeleteCustomerGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCustomerGateway
&Version=2016-11-15
&CustomerGatewayId=cgw-0000002cf380c2420
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteCustomerGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>fcfba547-9850-4f01-8fbc-ed7c5c0cad87</requestId>
</DeleteCustomerGatewayResponse>
```

#### 59. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=172.16.0.0%2F12
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4af98b3e-cf66-4313-9d56-c8b9801e9a86</requestId>
</DeleteRouteResponse>
```

#### 60. DeleteTransitGatewayRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRoute
&Version=2016-11-15
&DestinationCidrBlock=10.0.0.0%2F16
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 569
date: Thu, 31 Dec 2026 20:17:06 GMT

<DeleteTransitGatewayRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <route xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
    <transitGatewayAttachments>
      <item>
        <resourceId>vpc-0000002cf35eb5e60</resourceId>
        <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
        <resourceType>vpc</resourceType>
      </item>
    </transitGatewayAttachments>
    <type>static</type>
    <state>deleted</state>
  </route>
  <requestId>a93e0447-f438-4745-95bc-cdf208c513b5</requestId>
</DeleteTransitGatewayRouteResponse>
```

#### 61. DisassociateTransitGatewayRouteTable

The association goes to `disassociating` first.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201706Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
&TransitGatewayAttachmentId=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 549
date: Thu, 31 Dec 2026 20:17:06 GMT

<DisassociateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <association xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-0000002cf37ffeec5</transitGatewayRouteTableId>
    <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
    <resourceId>vpc-0000002cf35eb5e60</resourceId>
    <resourceType>vpc</resourceType>
    <state>disassociating</state>
  </association>
  <requestId>52453d4a-a394-45d5-b636-208870d0677d</requestId>
</DisassociateTransitGatewayRouteTableResponse>
```

#### 62. GetTransitGatewayRouteTableAssociations

(**waiter**, 1 s) A waiter: a route table with associations can't be deleted (`IncorrectState`), even one still disassociating.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201707Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayRouteTableAssociations
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 235
date: Thu, 31 Dec 2026 20:17:07 GMT

<GetTransitGatewayRouteTableAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associations></associations>
  <requestId>f1521f41-3b10-4e8e-850b-e87eeceefb63</requestId>
</GetTransitGatewayRouteTableAssociationsResponse>
```

#### 63. DeleteTransitGatewayRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201707Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-0000002cf37ffeec5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 654
date: Thu, 31 Dec 2026 20:17:07 GMT

<DeleteTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-0000002cf37ffeec5</transitGatewayRouteTableId>
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <state>deleting</state>
    <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
    <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
    <creationTime>2026-12-31T20:16:59.755Z</creationTime>
    <tagSet></tagSet>
  </transitGatewayRouteTable>
  <requestId>3437233b-3aba-4536-ad16-76292b8e5252</requestId>
</DeleteTransitGatewayRouteTableResponse>
```

#### 64. DeleteTransitGatewayVpcAttachment

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201707Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 862
date: Thu, 31 Dec 2026 20:17:07 GMT

<DeleteTransitGatewayVpcAttachmentResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <vpcId>vpc-0000002cf35eb5e60</vpcId>
    <vpcOwnerId>000000000000</vpcOwnerId>
    <state>deleting</state>
    <subnetIds>
      <item>subnet-0000002cf366d2c52</item>
    </subnetIds>
    <creationTime>2026-12-31T20:16:58.580Z</creationTime>
    <options>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
      <ipv6Support>disable</ipv6Support>
      <applianceModeSupport>disable</applianceModeSupport>
    </options>
  </transitGatewayVpcAttachment>
  <requestId>93294459-2fe1-4eee-b9c6-5c089fe3940d</requestId>
</DeleteTransitGatewayVpcAttachmentResponse>
```

#### 65. DescribeTransitGatewayVpcAttachments

(**waiter**, 1 s) A waiter: the transit gateway can't be deleted while it has attachments.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201708Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayVpcAttachments
&Version=2016-11-15
&TransitGatewayAttachmentIds.1=tgw-attach-0000002cf37eecf1d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 882
date: Thu, 31 Dec 2026 20:17:08 GMT

<DescribeTransitGatewayVpcAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachments>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayAttachmentId>tgw-attach-0000002cf37eecf1d</transitGatewayAttachmentId>
      <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
      <vpcId>vpc-0000002cf35eb5e60</vpcId>
      <vpcOwnerId>000000000000</vpcOwnerId>
      <state>deleted</state>
      <subnetIds>
        <item>subnet-0000002cf366d2c52</item>
      </subnetIds>
      <creationTime>2026-12-31T20:16:58.580Z</creationTime>
      <options>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
        <ipv6Support>disable</ipv6Support>
        <applianceModeSupport>disable</applianceModeSupport>
      </options>
    </item>
  </transitGatewayVpcAttachments>
  <requestId>3cf55bfb-24cc-4dfd-a260-9e7a3f0c896d</requestId>
</DescribeTransitGatewayVpcAttachmentsResponse>
```

#### 66. DeleteTransitGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201708Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGateway
&Version=2016-11-15
&TransitGatewayId=tgw-0000002cf37df08c9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1104
date: Thu, 31 Dec 2026 20:17:08 GMT

<DeleteTransitGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayId>tgw-0000002cf37df08c9</transitGatewayId>
    <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-0000002cf37df08c9</transitGatewayArn>
    <state>deleting</state>
    <ownerId>000000000000</ownerId>
    <description>docs hub</description>
    <creationTime>2026-12-31T20:16:57.414Z</creationTime>
    <options>
      <amazonSideAsn>64512</amazonSideAsn>
      <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
      <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
      <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
      <vpnEcmpSupport>enable</vpnEcmpSupport>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
      <multicastSupport>disable</multicastSupport>
      <encryptionSupport>
        <encryptionState>disabled</encryptionState>
      </encryptionSupport>
    </options>
    <tagSet></tagSet>
  </transitGateway>
  <requestId>b201c5d4-6311-4c13-8257-bc1287d956a2</requestId>
</DeleteTransitGatewayResponse>
```

#### 67. AssociateDhcpOptions

Back to the default DHCP options, so the custom set can be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=default
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Thu, 31 Dec 2026 20:17:09 GMT

<AssociateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>0c14ad53-a1a0-4447-9373-0e6c70cfb363</requestId>
</AssociateDhcpOptionsResponse>
```

#### 68. DeleteDhcpOptions

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=dopt-0000002cf37ca1979
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 183
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c25542ab-4e7a-487a-a40f-71119660c1ee</requestId>
</DeleteDhcpOptionsResponse>
```

#### 69. DeleteFlowLogs

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteFlowLogs
&Version=2016-11-15
&FlowLogId.1=fl-0000002cf37b8fb1a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful></unsuccessful>
  <requestId>59126e22-338c-45f3-b0b9-c10cecbed83b</requestId>
</DeleteFlowLogsResponse>
```

#### 70. ListObjectsV2

The flow log delivered objects meanwhile, and a bucket that isn't empty can't be deleted (`BucketNotEmpty`).

**Request**

```http
GET /docs-flow-logs?list-type=2 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amz-request-id: 00056C302JK215XB
x-amz-id-2: c0QJOBb/ulq3DVnj7EsSq9dEXEqmguMEI1WD5Vw9YeWa/kZS4gsG6CNMEQVUjO3A
server: AmazonS3
content-length: 4860
date: Thu, 31 Dec 2026 20:17:09 GMT

<ListBucketResult xmlns="http://s3.amazonaws.com/doc/2006-03-01/">
  <IsTruncated>false</IsTruncated>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2016Z_8efaee3b.log.gz</Key>
    <LastModified>2026-12-31T20:16:58.000Z</LastModified>
    <ETag>&quot;dcf59a5432275fa4d597e2f158b4de40&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>154</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2016Z_d8564ece.log.gz</Key>
    <LastModified>2026-12-31T20:16:59.000Z</LastModified>
    <ETag>&quot;e10d6c3731e8fdb693e7907e6df2bb8d&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>154</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_03ed5f3e.log.gz</Key>
    <LastModified>2026-12-31T20:17:01.000Z</LastModified>
    <ETag>&quot;9ae2e008c0ebded9d49124b53c5dfdae&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>154</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_30636f52.log.gz</Key>
    <LastModified>2026-12-31T20:17:07.000Z</LastModified>
    <ETag>&quot;66f804555ef62e282b3bff57190af03f&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>154</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_4990315a.log.gz</Key>
    <LastModified>2026-12-31T20:17:05.000Z</LastModified>
    <ETag>&quot;7a36384d0c5b4d523d855354c3912a9f&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>165</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_65b01fda.log.gz</Key>
    <LastModified>2026-12-31T20:17:04.000Z</LastModified>
    <ETag>&quot;174d9d96bae887b8eaf3512894b19f2a&quot;</ETag>
    <ChecksumAlgorithm>CRC64NVME</ChecksumAlgorithm>
    <ChecksumType>FULL_OBJECT</ChecksumType>
    <Size>165</Size>
    <StorageClass>STANDARD</StorageClass>
  </Contents>
  <Contents>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_b5814744.log.gz</Key>
    <LastModified>2026-12-31T20:17:03.000Z</LastModified>
    <ETag>&quot;6975aa90cd73d3ac7f43733f4459a1e1&quot;</ETag>
… (46 more lines)
```

#### 71. DeleteObjects

**Request**

```http
POST /docs-flow-logs?delete= HTTP/1.1
Content-Type: application/xml
Content-MD5: PPxZ3Ytiz6yHDSEp2sAZHw==
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
x-amz-content-sha256: 9141d5f79ea6e5059babd6d2989078d0f98d12b0e0cd91fd59971cb2ee6f476d
Content-Length: 1884
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-md5;content-type;host;x-amz-content-sha256;x-amz-date, Signature=<signature>

<Delete>
  <Quiet>true</Quiet>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2016Z_8efaee3b.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2016Z_d8564ece.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_03ed5f3e.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_30636f52.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_4990315a.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_65b01fda.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_b5814744.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_b62f4693.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_bd7dde54.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_bfc95e6e.log.gz</Key>
  </Object>
  <Object>
    <Key>AWSLogs/000000000000/vpcflowlogs/us-east-1/2026/12/31/000000000000_vpcflowlogs_us-east-1_fl-0000002cf37b8fb1a_20261231T2017Z_fe39bca7.log.gz</Key>
  </Object>
</Delete>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amz-request-id: 0005HAOCS3RL7L3I
x-amz-id-2: 981am/v+bdz8mE8Ko/iCoUoHH1ioYg2avmL8FPQF8n6pbXEIte/6Yz6ul6ZtV20V
server: AmazonS3
content-length: 77
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteResult xmlns="http://s3.amazonaws.com/doc/2006-03-01/"></DeleteResult>
```

#### 72. DeleteBucket

**Request**

```http
DELETE /docs-flow-logs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
x-amz-request-id: 0005S99PHNZ4E09P
x-amz-id-2: wLvzzM7QNLRWP2yhsy3ZhtC7YKkwdPlIsoUsKH195mXzBp5S58MITSy3SzA4/qWz
server: AmazonS3
date: Thu, 31 Dec 2026 20:17:09 GMT
```

#### 73. RevokeSecurityGroupIngress

A prefix list that a rule uses can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-0000002cf36ba879e
&SecurityGroupRuleId.1=sgr-0000002cf37ae4964
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 569
date: Thu, 31 Dec 2026 20:17:09 GMT

<RevokeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <revokedSecurityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-0000002cf37ae4964</securityGroupRuleId>
      <groupId>sg-0000002cf36ba879e</groupId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>22</fromPort>
      <toPort>22</toPort>
      <prefixListId>pl-0000002cf379a3162</prefixListId>
    </item>
  </revokedSecurityGroupRuleSet>
  <requestId>d4d24a5a-1d7c-41cf-9433-e6e74c323fe8</requestId>
</RevokeSecurityGroupIngressResponse>
```

#### 74. DeleteManagedPrefixList

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteManagedPrefixList
&Version=2016-11-15
&PrefixListId=pl-0000002cf379a3162
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 601
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-0000002cf379a3162</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>delete-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-0000002cf379a3162</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>2</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>317fa0ee-26f9-496f-8f28-35d425f08ee5</requestId>
</DeleteManagedPrefixListResponse>
```

#### 75. DeleteVpcEndpoints

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-0000002cf375bde63
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful></unsuccessful>
  <requestId>6cf97c58-d97e-48a3-a021-1fea40651e48</requestId>
</DeleteVpcEndpointsResponse>
```

#### 76. DescribeVpcEndpoints

(**waiter**, 0 s) A waiter: the endpoint's network interface holds the subnet and the security group until it's gone. Here the answer is `InvalidVpcEndpointId.NotFound`, which is what the waiter waits for.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-0000002cf375bde63
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 290
date: Thu, 31 Dec 2026 20:17:09 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointId.NotFound</Code>
      <Message>The Vpc Endpoint Id &apos;vpce-0000002cf375bde63&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>f21fc256-69c9-4dd0-b16e-7b48a93b5477</RequestID>
</Response>
```

#### 77. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationIpv6CidrBlock=%3A%3A%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>71cd0935-d1a3-4d98-8702-6fed8b1d6f1d</requestId>
</DeleteRouteResponse>
```

#### 78. DeleteEgressOnlyInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEgressOnlyInternetGateway
&Version=2016-11-15
&EgressOnlyInternetGatewayId=eigw-0000002cf373f6c72
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 219
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteEgressOnlyInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <returnCode>true</returnCode>
  <requestId>58c7a406-6a00-46f4-b4e0-89b30b0294bf</requestId>
</DeleteEgressOnlyInternetGatewayResponse>
```

#### 79. DisassociateSubnetCidrBlock

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateSubnetCidrBlock
&Version=2016-11-15
&AssociationId=subnet-cidr-assoc-0000002cf3729ec8a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 594
date: Thu, 31 Dec 2026 20:17:09 GMT

<DisassociateSubnetCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>subnet-cidr-assoc-0000002cf3729ec8a</associationId>
    <ipv6CidrBlock>2600:1f00:1:c900::/64</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>disassociating</state>
    </ipv6CidrBlockState>
    <ipv6AddressAttribute>public</ipv6AddressAttribute>
    <ipSource>amazon</ipSource>
  </ipv6CidrBlockAssociation>
  <subnetId>subnet-0000002cf366d2c52</subnetId>
  <requestId>790885fd-3ae2-480b-8d6f-247f8f524437</requestId>
</DisassociateSubnetCidrBlockResponse>
```

#### 80. DisassociateVpcCidrBlock

The IPv6 range, now that no subnet uses it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateVpcCidrBlock
&Version=2016-11-15
&AssociationId=vpc-cidr-assoc-0000002cf371c0de6
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 603
date: Thu, 31 Dec 2026 20:17:09 GMT

<DisassociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-0000002cf371c0de6</associationId>
    <ipv6CidrBlock>2600:1f00:1:c900::/56</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>disassociating</state>
    </ipv6CidrBlockState>
    <ipv6Pool>Amazon</ipv6Pool>
    <ipv6AddressAttribute>public</ipv6AddressAttribute>
    <ipSource>amazon</ipSource>
  </ipv6CidrBlockAssociation>
  <vpcId>vpc-0000002cf35eb5e60</vpcId>
  <requestId>6b16b8f4-165a-40a8-9a32-45501cd97e94</requestId>
</DisassociateVpcCidrBlockResponse>
```

#### 81. DeleteSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-0000002cf36e86ee2
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>f9110bfc-0aba-4960-b648-d181bf5fa5ad</requestId>
</DeleteSubnetResponse>
```

#### 82. DisassociateVpcCidrBlock

And the secondary range. The first range can't be removed: it lives as long as the VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateVpcCidrBlock
&Version=2016-11-15
&AssociationId=vpc-cidr-assoc-0000002cf36dd9ba9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 464
date: Thu, 31 Dec 2026 20:17:09 GMT

<DisassociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <cidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-0000002cf36dd9ba9</associationId>
    <cidrBlock>10.1.0.0/16</cidrBlock>
    <cidrBlockState>
      <state>disassociating</state>
    </cidrBlockState>
  </cidrBlockAssociation>
  <vpcId>vpc-0000002cf35eb5e60</vpcId>
  <requestId>90df5623-e3a9-4353-ae26-2087f6a18446</requestId>
</DisassociateVpcCidrBlockResponse>
```

#### 83. DeleteSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-0000002cf36ba879e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 226
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <groupId>sg-0000002cf36ba879e</groupId>
  <requestId>492b997e-8b3e-4861-a36e-5eec3194bd21</requestId>
</DeleteSecurityGroupResponse>
```

#### 84. DisassociateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteTable
&Version=2016-11-15
&AssociationId=rtbassoc-0000002cf36aa4f24
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 307
date: Thu, 31 Dec 2026 20:17:09 GMT

<DisassociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>disassociating</state>
  </associationState>
  <return>true</return>
  <requestId>4d86b86e-9f22-460f-9979-63952f6571d1</requestId>
</DisassociateRouteTableResponse>
```

#### 85. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201709Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
&DestinationCidrBlock=0.0.0.0%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Thu, 31 Dec 2026 20:17:09 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c51f440f-4f26-4757-9399-f22c78906b57</requestId>
</DeleteRouteResponse>
```

#### 86. DeleteRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201710Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=rtb-0000002cf369a5c5e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Thu, 31 Dec 2026 20:17:10 GMT

<DeleteRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e7561f53-ca02-48d8-ba26-27309ea8fed0</requestId>
</DeleteRouteTableResponse>
```

#### 87. DetachInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201710Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-0000002cf368b24cf
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Thu, 31 Dec 2026 20:17:10 GMT

<DetachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4b24282e-6c7a-4958-8191-872e35d31c67</requestId>
</DetachInternetGatewayResponse>
```

#### 88. DeleteInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201710Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-0000002cf368b24cf
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Thu, 31 Dec 2026 20:17:10 GMT

<DeleteInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>9d19cf37-5ddf-446c-8cd7-e98682c19719</requestId>
</DeleteInternetGatewayResponse>
```

#### 89. DeleteSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201710Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-0000002cf366d2c52
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Thu, 31 Dec 2026 20:17:10 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>8be394dd-0615-44e4-8bab-a7789ebc735f</requestId>
</DeleteSubnetResponse>
```

#### 90. DeleteVpc

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201710Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-0000002cf35eb5e60
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Thu, 31 Dec 2026 20:17:10 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>bfa6945f-724c-4741-a18a-dc0d8ca87caf</requestId>
</DeleteVpcResponse>
```
<!-- END captured calls -->
