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
- **In the emulator** the calls work, but the analysis isn't performed: it ends `failed`, with a `statusMessage` explaining that the emulator doesn't trace paths. The calls below show the API; the answer needs real AWS.
- **It's an idempotent create:** both calls take a `ClientToken`. An SDK fills it in automatically (in the Smithy model it's an `@idempotencyToken` member); a raw request, like the ones below, must send one.

## Every call against the emulator

Everything above, built, changed, and torn down against the local AWS Emulator. Steps that create something asynchronously are followed by a **waiter**: the script polls the matching `Describe` call until the resource is ready, as `aws ec2 wait …` or an SDK waiter does, and the page shows the last poll.

Two calls are left out because the emulator answers `501 NotImplemented` for them: `EnableVgwRoutePropagation` (a static VPC route is used instead) and `DeleteTransitGatewayRoute` (deleting the route table removes its routes). `DisassociateVpcCidrBlock` is also `501`, so the secondary and IPv6 ranges go away with the VPC.

<!-- BEGIN captured calls: scripts/capture-vpc-docs.py -->
Every request and response below was sent to and returned by AWS Emulator 1.0.629 at `https://127.0.0.1:9297` on 2026-11-28, by [scripts/capture-vpc-docs.py](../../scripts/capture-vpc-docs.py), in this order: 85 calls, each using the ids earlier responses returned. They're signed with SigV4 for `us-east-1` (signing name `ec2`, or `s3` for the bucket); the access key and signatures are replaced with placeholders, and bodies are pretty-printed (on the wire a form body is one `&`-joined line). Steps marked **waiter** polled a `Describe` call every second until the state was reached, as `aws ec2 wait` does; only the last poll is shown. Steps marked **expected error** must fail: they show a rule AWS enforces. See [Calling the emulator](../aws-emulator/ec2.md#calling-the-emulator) to send them yourself.

### Set up

#### 1. CreateVpc

A VPC to build on, as on the main page.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-000000000000000e4</associationId>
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
    <vpcId>vpc-000000000000000e3</vpcId>
    <state>pending</state>
    <cidrBlock>10.0.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>915fcbe9-150a-4350-b158-d20de854e5a8</requestId>
</CreateVpcResponse>
```

#### 2. ModifyVpcAttribute

Interface endpoints with private DNS need DNS hostnames.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcAttribute
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&EnableDnsHostnames.Value=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Sat, 28 Nov 2026 16:44:36 GMT

<ModifyVpcAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>d135545e-ec58-4fce-a21f-aac284b9afee</requestId>
</ModifyVpcAttributeResponse>
```

#### 3. CreateSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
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
date: Sat, 28 Nov 2026 16:44:36 GMT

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
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-000000000000000eb</subnetArn>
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
    <subnetId>subnet-000000000000000eb</subnetId>
    <state>available</state>
    <vpcId>vpc-000000000000000e3</vpcId>
    <cidrBlock>10.0.0.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>5aebb4bf-99e6-4c72-8c25-41493cc277c1</requestId>
</CreateSubnetResponse>
```

#### 4. CreateInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInternetGateway
&Version=2016-11-15
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 419
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <internetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet></attachmentSet>
    <internetGatewayId>igw-000000000000000ed</internetGatewayId>
    <ownerId>000000000000</ownerId>
    <tagSet></tagSet>
    <association></association>
  </internetGateway>
  <requestId>98bfc29e-ebef-4a5e-96c2-10538855ac13</requestId>
</CreateInternetGatewayResponse>
```

#### 5. AttachInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000ed
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:36 GMT

<AttachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>08b2141d-763d-460b-aaad-3fc19de4ecbf</requestId>
</AttachInternetGatewayResponse>
```

#### 6. CreateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteTable
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 611
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationSet></associationSet>
    <propagatingVgwSet></propagatingVgwSet>
    <routeTableId>rtb-000000000000000ee</routeTableId>
    <routeSet>
      <item>
        <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
        <gatewayId>local</gatewayId>
        <origin>CreateRouteTable</origin>
        <state>active</state>
      </item>
    </routeSet>
    <tagSet></tagSet>
    <vpcId>vpc-000000000000000e3</vpcId>
    <ownerId>000000000000</ownerId>
  </routeTable>
  <requestId>85fa6a1a-b1b4-4ade-8a0e-92cca5bfef5a</requestId>
</CreateRouteTableResponse>
```

#### 7. CreateRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=0.0.0.0%2F0
&GatewayId=igw-000000000000000ed
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>973656c5-dca6-49d9-ae08-130007deacca</requestId>
</CreateRouteResponse>
```

#### 8. AssociateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&SubnetId=subnet-000000000000000eb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:36 GMT

<AssociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationId>rtbassoc-000000000000000ef</associationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>faca29d3-6ef7-4212-ad04-cc9367271788</requestId>
</AssociateRouteTableResponse>
```

#### 9. CreateSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&GroupName=docs-adv
&GroupDescription=advanced%20demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-000000000000000f0</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-000000000000000f0</securityGroupArn>
  <return>true</return>
  <requestId>298dc0a9-0b9d-4d43-bb14-3cfba1818661</requestId>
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
X-Amz-Date: 20261128T164436Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateVpcCidrBlock
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&CidrBlock=10.1.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 454
date: Sat, 28 Nov 2026 16:44:36 GMT

<AssociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <cidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-000000000000000f2</associationId>
    <cidrBlock>10.1.0.0/16</cidrBlock>
    <cidrBlockState>
      <state>associated</state>
    </cidrBlockState>
  </cidrBlockAssociation>
  <vpcId>vpc-000000000000000e3</vpcId>
  <requestId>c23b8052-c68f-402d-9159-23ea0399e780</requestId>
</AssociateVpcCidrBlockResponse>
```

#### 11. CreateSubnet

A subnet in the secondary range.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&CidrBlock=10.1.0.0%2F24
&AvailabilityZone=us-east-1a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1411
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <subnet xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <availabilityZoneId>use1-az1</availabilityZoneId>
    <mapCustomerOwnedIpOnLaunch>false</mapCustomerOwnedIpOnLaunch>
    <ownerId>000000000000</ownerId>
    <assignIpv6AddressOnCreation>false</assignIpv6AddressOnCreation>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <tagSet></tagSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-000000000000000f3</subnetArn>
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
    <subnetId>subnet-000000000000000f3</subnetId>
    <state>available</state>
    <vpcId>vpc-000000000000000e3</vpcId>
    <cidrBlock>10.1.0.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>cc9ddad0-0684-4839-b501-c76acf830366</requestId>
</CreateSubnetResponse>
```

#### 12. AssociateVpcCidrBlock

An IPv6 range from Amazon's pool: always a `/56`, and public (IPv6 has no private ranges).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateVpcCidrBlock
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&AmazonProvidedIpv6CidrBlock=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 488
date: Sat, 28 Nov 2026 16:44:36 GMT

<AssociateVpcCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>vpc-cidr-assoc-000000000000000f6</associationId>
    <ipv6CidrBlock>2600:1f00:0:f500::/56</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>associated</state>
    </ipv6CidrBlockState>
  </ipv6CidrBlockAssociation>
  <vpcId>vpc-000000000000000e3</vpcId>
  <requestId>796ef315-5883-47f8-82f3-12c47398ed14</requestId>
</AssociateVpcCidrBlockResponse>
```

#### 13. AssociateSubnetCidrBlock

IPv6 subnets are always `/64`: here the first `/64` of the VPC's `/56`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateSubnetCidrBlock
&Version=2016-11-15
&SubnetId=subnet-000000000000000eb
&Ipv6CidrBlock=2600%3A1f00%3A0%3Af500%3A%3A%2F64
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 507
date: Sat, 28 Nov 2026 16:44:36 GMT

<AssociateSubnetCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>subnet-cidr-assoc-000000000000000f7</associationId>
    <ipv6CidrBlock>2600:1f00:0:f500::/64</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>associating</state>
    </ipv6CidrBlockState>
  </ipv6CidrBlockAssociation>
  <subnetId>subnet-000000000000000eb</subnetId>
  <requestId>c623b105-44dd-422c-9297-c203909c05c3</requestId>
</AssociateSubnetCidrBlockResponse>
```

#### 14. CreateEgressOnlyInternetGateway

For IPv6, an egress-only internet gateway does what a NAT gateway does for IPv4: outbound connections only. There's no address translation, because IPv6 addresses are public.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEgressOnlyInternetGateway
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 494
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateEgressOnlyInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <egressOnlyInternetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet>
      <item>
        <state>attached</state>
        <vpcId>vpc-000000000000000e3</vpcId>
      </item>
    </attachmentSet>
    <egressOnlyInternetGatewayId>eigw-000000000000000f8</egressOnlyInternetGatewayId>
    <tagSet></tagSet>
  </egressOnlyInternetGateway>
  <requestId>9b58fb96-c705-48ed-b971-16bd7cafaa4f</requestId>
</CreateEgressOnlyInternetGatewayResponse>
```

#### 15. CreateRoute

`::/0` is IPv6's "everything".

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationIpv6CidrBlock=%3A%3A%2F0
&EgressOnlyInternetGatewayId=eigw-000000000000000f8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>df11a6ec-9190-48e8-a7e6-19d760deaf15</requestId>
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
X-Amz-Date: 20261128T164436Z
Content-Length: 246
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpoint
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&ServiceName=com.amazonaws.us-east-1.secretsmanager
&VpcEndpointType=Interface
&SubnetId.1=subnet-000000000000000eb
&SecurityGroupId.1=sg-000000000000000f0
&PrivateDnsEnabled=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1881
date: Sat, 28 Nov 2026 16:44:36 GMT

<CreateVpcEndpointResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpoint xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <vpcEndpointId>vpce-000000000000000fa</vpcEndpointId>
    <vpcEndpointType>Interface</vpcEndpointType>
    <vpcId>vpc-000000000000000e3</vpcId>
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
      <item>subnet-000000000000000eb</item>
    </subnetIdSet>
    <groupSet>
      <item>
        <groupId>sg-000000000000000f0</groupId>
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
      <item>eni-000000000000000f9</item>
    </networkInterfaceIdSet>
    <dnsEntrySet>
      <item>
        <dnsName>vpce-000000000000000fa-hx24jn6m.secretsmanager.us-east-1.vpce.localhost</dnsName>
        <hostedZoneId>Z00000000000FB</hostedZoneId>
      </item>
      <item>
        <dnsName>vpce-000000000000000fa-hx24jn6m-us-east-1a.secretsmanager.us-east-1.vpce.localhost</dnsName>
        <hostedZoneId>Z00000000000FB</hostedZoneId>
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
    <creationTimestamp>2026-11-28T16:44:36.605931Z</creationTimestamp>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
    <serviceRegion>us-east-1</serviceRegion>
  </vpcEndpoint>
  <requestId>5f8e106c-9a59-4a54-8b87-914fb909abd8</requestId>
… (1 more lines)
```

#### 17. DescribeVpcEndpoints

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164437Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-000000000000000fa
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1910
date: Sat, 28 Nov 2026 16:44:37 GMT

<DescribeVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpointSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <vpcEndpointId>vpce-000000000000000fa</vpcEndpointId>
      <vpcEndpointType>Interface</vpcEndpointType>
      <vpcId>vpc-000000000000000e3</vpcId>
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
        <item>subnet-000000000000000eb</item>
      </subnetIdSet>
      <groupSet>
        <item>
          <groupId>sg-000000000000000f0</groupId>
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
        <item>eni-000000000000000f9</item>
      </networkInterfaceIdSet>
      <dnsEntrySet>
        <item>
          <dnsName>vpce-000000000000000fa-hx24jn6m.secretsmanager.us-east-1.vpce.localhost</dnsName>
          <hostedZoneId>Z00000000000FB</hostedZoneId>
        </item>
        <item>
          <dnsName>vpce-000000000000000fa-hx24jn6m-us-east-1a.secretsmanager.us-east-1.vpce.localhost</dnsName>
          <hostedZoneId>Z00000000000FB</hostedZoneId>
        </item>
        <item>
          <dnsName>secretsmanager.us-east-1.amazonaws.com</dnsName>
          <hostedZoneId>Z00000000000FC</hostedZoneId>
        </item>
        <item>
          <dnsName>secretsmanager.us-east-1.api.aws</dnsName>
          <hostedZoneId>Z00000000000FD</hostedZoneId>
        </item>
      </dnsEntrySet>
      <creationTimestamp>2026-11-28T16:44:36.605931Z</creationTimestamp>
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
X-Amz-Date: 20261128T164437Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Sat, 28 Nov 2026 16:44:37 GMT

<CreateManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-000000000000000fe</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>create-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-000000000000000fe</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>1</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>5680627a-ac8c-4236-94b9-560df535b07a</requestId>
</CreateManagedPrefixListResponse>
```

#### 19. DescribeManagedPrefixLists

(**waiter**, 1 s) A waiter: a prefix list can't be changed until it's `create-complete`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164438Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeManagedPrefixLists
&Version=2016-11-15
&PrefixListId.1=pl-000000000000000fe
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 623
date: Sat, 28 Nov 2026 16:44:38 GMT

<DescribeManagedPrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <prefixListId>pl-000000000000000fe</prefixListId>
      <addressFamily>IPv4</addressFamily>
      <state>create-complete</state>
      <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-000000000000000fe</prefixListArn>
      <prefixListName>docs-offices</prefixListName>
      <maxEntries>5</maxEntries>
      <version>1</version>
      <tagSet></tagSet>
      <ownerId>000000000000</ownerId>
    </item>
  </prefixListSet>
  <requestId>06af85d2-22ae-4219-84c7-475f9dd8b9b7</requestId>
</DescribeManagedPrefixListsResponse>
```

#### 20. ModifyManagedPrefixList

Adds an entry. `CurrentVersion` guards against two editors overwriting each other.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164438Z
Content-Length: 172
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyManagedPrefixList
&Version=2016-11-15
&PrefixListId=pl-000000000000000fe
&CurrentVersion=1
&AddEntry.1.Cidr=198.51.100.0%2F24
&AddEntry.1.Description=Paris%20office
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 601
date: Sat, 28 Nov 2026 16:44:38 GMT

<ModifyManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-000000000000000fe</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>modify-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-000000000000000fe</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>1</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>caf3a225-bf76-4411-8e87-c5826cffca98</requestId>
</ModifyManagedPrefixListResponse>
```

#### 21. DescribeManagedPrefixLists

(**waiter**, 1 s) Waits for `modify-complete`: version 2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeManagedPrefixLists
&Version=2016-11-15
&PrefixListId.1=pl-000000000000000fe
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 623
date: Sat, 28 Nov 2026 16:44:39 GMT

<DescribeManagedPrefixListsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixListSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <prefixListId>pl-000000000000000fe</prefixListId>
      <addressFamily>IPv4</addressFamily>
      <state>modify-complete</state>
      <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-000000000000000fe</prefixListArn>
      <prefixListName>docs-offices</prefixListName>
      <maxEntries>5</maxEntries>
      <version>2</version>
      <tagSet></tagSet>
      <ownerId>000000000000</ownerId>
    </item>
  </prefixListSet>
  <requestId>27c82d9b-d4a8-46ea-8377-ea52b109c197</requestId>
</DescribeManagedPrefixListsResponse>
```

#### 22. GetManagedPrefixListEntries

Both offices.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetManagedPrefixListEntries
&Version=2016-11-15
&PrefixListId=pl-000000000000000fe
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 411
date: Sat, 28 Nov 2026 16:44:39 GMT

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
  <requestId>cf17ce61-76ea-42bb-894c-dcaa1d690c59</requestId>
</GetManagedPrefixListEntriesResponse>
```

#### 23. AuthorizeSecurityGroupIngress

SSH from the offices: one rule, whatever the list contains.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-000000000000000f0
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=22
&IpPermissions.1.ToPort=22
&IpPermissions.1.PrefixListIds.1.PrefixListId=pl-000000000000000fe
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 740
date: Sat, 28 Nov 2026 16:44:39 GMT

<AuthorizeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000ff</securityGroupRuleId>
      <groupId>sg-000000000000000f0</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>22</fromPort>
      <toPort>22</toPort>
      <prefixListId>pl-000000000000000fe</prefixListId>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000ff</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>96b2a2fc-df6d-4117-b585-6cd90ac05120</requestId>
</AuthorizeSecurityGroupIngressResponse>
```

### Flow logs

#### 24. CreateBucket

Flow logs need a destination: an S3 bucket (an S3 `PUT`, not an EC2 call).

**Request**

```http
PUT /docs-flow-logs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
location: /docs-flow-logs
x-amz-bucket-arn: arn:aws:s3:::docs-flow-logs
x-amz-request-id: 0000000000000000
x-amz-id-2: tta8xMphVKOFJ7m6l1MJ6UMrwv0wZGRWBQmqXRbcZ/cTIY7Ps7NIenEgOymj5wNj
content-length: 0
date: Sat, 28 Nov 2026 16:44:39 GMT
```

#### 25. CreateFlowLogs

Records accepted and rejected traffic for the whole VPC. Errors per resource come back inside a `200` response, in `unsuccessful`, so check it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateFlowLogs
&Version=2016-11-15
&ResourceType=VPC
&ResourceId.1=vpc-000000000000000e3
&TrafficType=ALL
&LogDestinationType=s3
&LogDestination=arn%3Aaws%3As3%3A%3A%3Adocs-flow-logs
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 318
date: Sat, 28 Nov 2026 16:44:39 GMT

<CreateFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <clientToken>DOAZV7EcYv8RmjZqgcCPlsL2MTrkFrKOIKU2/tgBPHc=</clientToken>
  <flowLogIdSet>
    <item>fl-00000000000000100</item>
  </flowLogIdSet>
  <unsuccessful></unsuccessful>
  <requestId>5c0a60b0-3408-4fdd-9732-8e22b99890de</requestId>
</CreateFlowLogsResponse>
```

#### 26. DescribeFlowLogs

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeFlowLogs
&Version=2016-11-15
&FlowLogId.1=fl-00000000000000100
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1030
date: Sat, 28 Nov 2026 16:44:39 GMT

<DescribeFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <flowLogSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <creationTime>2026-11-28T16:44:39.70086Z</creationTime>
      <deliverLogsStatus>SUCCESS</deliverLogsStatus>
      <flowLogId>fl-00000000000000100</flowLogId>
      <flowLogStatus>ACTIVE</flowLogStatus>
      <resourceId>vpc-000000000000000e3</resourceId>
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
  <requestId>ed617fda-4d5b-4ac3-9fb7-5269fca1fa12</requestId>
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
X-Amz-Date: 20261128T164439Z
Content-Length: 214
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 592
date: Sat, 28 Nov 2026 16:44:39 GMT

<CreateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <dhcpOptions xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <tagSet></tagSet>
    <dhcpOptionsId>dopt-00000000000000101</dhcpOptionsId>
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
  </dhcpOptions>
  <requestId>163b608d-28a5-4451-aebc-4ec8056e388a</requestId>
</CreateDhcpOptionsResponse>
```

#### 28. AssociateDhcpOptions

One DHCP options set per VPC. A set can't be changed, only replaced.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164439Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=dopt-00000000000000101
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Sat, 28 Nov 2026 16:44:39 GMT

<AssociateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4c5c3406-5a50-421b-9ec6-e4f882f919bc</requestId>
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
X-Amz-Date: 20261128T164439Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 1024
date: Sat, 28 Nov 2026 16:44:39 GMT

<CreateTransitGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-00000000000000102</transitGatewayArn>
    <state>pending</state>
    <ownerId>000000000000</ownerId>
    <description>docs hub</description>
    <creationTime>2026-11-28T16:44:39.732455Z</creationTime>
    <options>
      <amazonSideAsn>64512</amazonSideAsn>
      <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
      <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
      <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
      <vpnEcmpSupport>enable</vpnEcmpSupport>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
      <multicastSupport>disable</multicastSupport>
    </options>
    <tagSet></tagSet>
  </transitGateway>
  <requestId>6ed1c416-4e7a-4bb3-9934-09d7fc188301</requestId>
</CreateTransitGatewayResponse>
```

#### 30. DescribeTransitGateways

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164440Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGateways
&Version=2016-11-15
&TransitGatewayId.1=tgw-00000000000000102
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1051
date: Sat, 28 Nov 2026 16:44:40 GMT

<DescribeTransitGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayId>tgw-00000000000000102</transitGatewayId>
      <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-00000000000000102</transitGatewayArn>
      <state>available</state>
      <ownerId>000000000000</ownerId>
      <description>docs hub</description>
      <creationTime>2026-11-28T16:44:39.732455Z</creationTime>
      <options>
        <amazonSideAsn>64512</amazonSideAsn>
        <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
        <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
        <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
        <vpnEcmpSupport>enable</vpnEcmpSupport>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
        <multicastSupport>disable</multicastSupport>
      </options>
      <tagSet></tagSet>
    </item>
  </transitGatewaySet>
  <requestId>25c5ffc9-75a9-478d-9c8f-4418d8350611</requestId>
</DescribeTransitGatewaysResponse>
```

#### 31. CreateTransitGatewayVpcAttachment

Attaches the VPC, through a network interface in one subnet per AZ.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164440Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayId=tgw-00000000000000102
&VpcId=vpc-000000000000000e3
&SubnetIds.1=subnet-000000000000000eb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 864
date: Sat, 28 Nov 2026 16:44:40 GMT

<CreateTransitGatewayVpcAttachmentResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <vpcId>vpc-000000000000000e3</vpcId>
    <vpcOwnerId>000000000000</vpcOwnerId>
    <state>pending</state>
    <subnetIds>
      <item>subnet-000000000000000eb</item>
    </subnetIds>
    <creationTime>2026-11-28T16:44:40.757269Z</creationTime>
    <options>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
      <ipv6Support>disable</ipv6Support>
      <applianceModeSupport>disable</applianceModeSupport>
    </options>
  </transitGatewayVpcAttachment>
  <requestId>999b6a25-a4f0-4234-ab0c-cea661e625f8</requestId>
</CreateTransitGatewayVpcAttachmentResponse>
```

#### 32. DescribeTransitGatewayVpcAttachments

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164441Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayVpcAttachments
&Version=2016-11-15
&TransitGatewayAttachmentIds.1=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 887
date: Sat, 28 Nov 2026 16:44:41 GMT

<DescribeTransitGatewayVpcAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachments>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
      <transitGatewayId>tgw-00000000000000102</transitGatewayId>
      <vpcId>vpc-000000000000000e3</vpcId>
      <vpcOwnerId>000000000000</vpcOwnerId>
      <state>available</state>
      <subnetIds>
        <item>subnet-000000000000000eb</item>
      </subnetIds>
      <creationTime>2026-11-28T16:44:40.757269Z</creationTime>
      <options>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
        <ipv6Support>disable</ipv6Support>
        <applianceModeSupport>disable</applianceModeSupport>
      </options>
    </item>
  </transitGatewayVpcAttachments>
  <requestId>8ad215a8-c227-4d60-b2b2-7978dbc19802</requestId>
</DescribeTransitGatewayVpcAttachmentsResponse>
```

#### 33. CreateTransitGatewayRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164441Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayId=tgw-00000000000000102
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 656
date: Sat, 28 Nov 2026 16:44:41 GMT

<CreateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-00000000000000104</transitGatewayRouteTableId>
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <state>pending</state>
    <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
    <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
    <creationTime>2026-11-28T16:44:41.796675Z</creationTime>
    <tagSet></tagSet>
  </transitGatewayRouteTable>
  <requestId>6e190d3f-18e9-4349-9f94-ac7b3d0339be</requestId>
</CreateTransitGatewayRouteTableResponse>
```

#### 34. DescribeTransitGatewayRouteTables

(**waiter**, 1 s) A waiter for `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayRouteTables
&Version=2016-11-15
&TransitGatewayRouteTableIds.1=tgw-rtb-00000000000000104
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 679
date: Sat, 28 Nov 2026 16:44:42 GMT

<DescribeTransitGatewayRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTables>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayRouteTableId>tgw-rtb-00000000000000104</transitGatewayRouteTableId>
      <transitGatewayId>tgw-00000000000000102</transitGatewayId>
      <state>available</state>
      <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
      <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
      <creationTime>2026-11-28T16:44:41.796675Z</creationTime>
      <tagSet></tagSet>
    </item>
  </transitGatewayRouteTables>
  <requestId>7a5f8af3-e85b-4412-b04a-8b2ef51ea524</requestId>
</DescribeTransitGatewayRouteTablesResponse>
```

#### 35. AssociateTransitGatewayRouteTable

Traffic arriving from the VPC is routed with this table.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-00000000000000104
&TransitGatewayAttachmentId=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 540
date: Sat, 28 Nov 2026 16:44:42 GMT

<AssociateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <association xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-00000000000000104</transitGatewayRouteTableId>
    <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
    <resourceId>vpc-000000000000000e3</resourceId>
    <resourceType>vpc</resourceType>
    <state>associating</state>
  </association>
  <requestId>0545bc81-6815-4dcd-8f78-49e6136d4bb0</requestId>
</AssociateTransitGatewayRouteTableResponse>
```

#### 36. CreateTransitGatewayRoute

A route on the transit gateway: this VPC's range is reached through its attachment.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTransitGatewayRoute
&Version=2016-11-15
&DestinationCidrBlock=10.0.0.0%2F16
&TransitGatewayRouteTableId=tgw-rtb-00000000000000104
&TransitGatewayAttachmentId=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 568
date: Sat, 28 Nov 2026 16:44:42 GMT

<CreateTransitGatewayRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <route xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
    <transitGatewayAttachments>
      <item>
        <resourceId>vpc-000000000000000e3</resourceId>
        <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
        <resourceType>vpc</resourceType>
      </item>
    </transitGatewayAttachments>
    <type>static</type>
    <state>active</state>
  </route>
  <requestId>52790629-188c-4b93-98a5-113645535dd8</requestId>
</CreateTransitGatewayRouteResponse>
```

#### 37. CreateRoute

And in the VPC: other networks (here `172.16.0.0/12`) go to the transit gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=172.16.0.0%2F12
&TransitGatewayId=tgw-00000000000000102
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:42 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>9c84a86e-ccc5-42e5-9a69-be5f9f030844</requestId>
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
X-Amz-Date: 20261128T164442Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Sat, 28 Nov 2026 16:44:42 GMT

<CreateCustomerGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <customerGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <tagSet></tagSet>
    <customerGatewayId>cgw-00000000000000105</customerGatewayId>
    <state>available</state>
    <type>ipsec.1</type>
    <ipAddress>203.0.113.10</ipAddress>
    <bgpAsn>65000</bgpAsn>
    <certificatePinning>false</certificatePinning>
  </customerGateway>
  <requestId>85866f48-b729-474e-bd09-69ac52b592c8</requestId>
</CreateCustomerGatewayResponse>
```

#### 39. CreateVpnGateway

The AWS side, attached to the VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnGateway
&Version=2016-11-15
&Type=ipsec.1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 405
date: Sat, 28 Nov 2026 16:44:42 GMT

<CreateVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpnGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <amazonSideAsn>64512</amazonSideAsn>
    <tagSet></tagSet>
    <vpnGatewayId>vgw-00000000000000106</vpnGatewayId>
    <state>pending</state>
    <type>ipsec.1</type>
    <attachments></attachments>
  </vpnGateway>
  <requestId>2b54c28f-496d-41f7-8f9e-496533605fb6</requestId>
</CreateVpnGatewayResponse>
```

#### 40. AttachVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachVpnGateway
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&VpnGatewayId=vgw-00000000000000106
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 292
date: Sat, 28 Nov 2026 16:44:42 GMT

<AttachVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <attachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <vpcId>vpc-000000000000000e3</vpcId>
    <state>attached</state>
  </attachment>
  <requestId>f247dcdc-8de6-4f0c-a2c9-d3797807ff43</requestId>
</AttachVpnGatewayResponse>
```

#### 41. CreateVpnConnection

Two IPsec tunnels between them. The response includes each tunnel's pre-shared key and a configuration for your router; both are redacted here.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164442Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnection
&Version=2016-11-15
&Type=ipsec.1
&CustomerGatewayId=cgw-00000000000000105
&VpnGatewayId=vgw-00000000000000106
&Options.StaticRoutesOnly=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 10716
date: Sat, 28 Nov 2026 16:44:42 GMT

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
          <outsideIpAddress>54.0.0.4</outsideIpAddress>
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
X-Amz-Date: 20261128T164443Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpnConnections
&Version=2016-11-15
&VpnConnectionId.1=vpn-00000000000000107
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 10742
date: Sat, 28 Nov 2026 16:44:43 GMT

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
            <outsideIpAddress>54.0.0.4</outsideIpAddress>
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
X-Amz-Date: 20261128T164443Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpnConnectionRoute
&Version=2016-11-15
&VpnConnectionId=vpn-00000000000000107
&DestinationCidrBlock=192.168.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Sat, 28 Nov 2026 16:44:43 GMT

<CreateVpnConnectionRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>45d29753-577b-4ddd-a945-a84ba568e82b</requestId>
</CreateVpnConnectionRouteResponse>
```

#### 44. CreateRoute

And the VPC side: the office's range goes to the VPN gateway. (`EnableVgwRoutePropagation` would add such routes automatically from BGP; the emulator doesn't implement it yet.)

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164443Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=192.168.0.0%2F16
&GatewayId=vgw-00000000000000106
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:43 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c57136db-aa90-4f3e-ac0c-5af4f16d1f62</requestId>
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
X-Amz-Date: 20261128T164443Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
&MinCount=1
&MaxCount=1
&SubnetId=subnet-000000000000000eb
&SecurityGroupId.1=sg-000000000000000f0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4331
date: Sat, 28 Nov 2026 16:44:43 GMT

<RunInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationId>r-00000000000000003</reservationId>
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
            <attachTime>2026-11-28T16:44:43.904271Z</attachTime>
            <attachmentId>eni-attach-00000000000000109</attachmentId>
            <deleteOnTermination>true</deleteOnTermination>
            <deviceIndex>0</deviceIndex>
            <status>attaching</status>
            <networkCardIndex>0</networkCardIndex>
          </attachment>
          <description></description>
          <groupSet>
            <item>
              <groupId>sg-000000000000000f0</groupId>
              <groupName>docs-adv</groupName>
            </item>
          </groupSet>
          <ipv6AddressesSet></ipv6AddressesSet>
          <macAddress>02:00:00:00:01:0a</macAddress>
          <networkInterfaceId>eni-0000000000000010a</networkInterfaceId>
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
          <subnetId>subnet-000000000000000eb</subnetId>
          <vpcId>vpc-000000000000000e3</vpcId>
          <interfaceType>interface</interfaceType>
          <ipv4PrefixSet></ipv4PrefixSet>
          <ipv6PrefixSet></ipv6PrefixSet>
          <operator>
            <managed>false</managed>
            <hiddenByDefault>false</hiddenByDefault>
          </operator>
          <publicDnsName></publicDnsName>
        </item>
      </networkInterfaceSet>
      <rootDeviceName>/dev/xvda</rootDeviceName>
      <rootDeviceType>ebs</rootDeviceType>
      <groupSet>
        <item>
… (83 more lines)
```

#### 46. DescribeInstances

(**waiter**, 1 s) A waiter for `running`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164444Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea49975b9a2ce
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4653
date: Sat, 28 Nov 2026 16:44:44 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-00000000000000003</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping>
            <item>
              <deviceName>/dev/xvda</deviceName>
              <ebs>
                <attachTime>2026-11-28T16:44:43.904251Z</attachTime>
                <deleteOnTermination>true</deleteOnTermination>
                <status>attached</status>
                <volumeId>vol-00000000000000108</volumeId>
                <operator>
                  <managed>false</managed>
                  <hiddenByDefault>false</hiddenByDefault>
                </operator>
                <ebsCardIndex>0</ebsCardIndex>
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
                <attachTime>2026-11-28T16:44:43.904271Z</attachTime>
                <attachmentId>eni-attach-00000000000000109</attachmentId>
                <deleteOnTermination>true</deleteOnTermination>
                <deviceIndex>0</deviceIndex>
                <status>attached</status>
                <networkCardIndex>0</networkCardIndex>
              </attachment>
              <description></description>
              <groupSet>
                <item>
                  <groupId>sg-000000000000000f0</groupId>
                  <groupName>docs-adv</groupName>
                </item>
              </groupSet>
              <ipv6AddressesSet></ipv6AddressesSet>
              <macAddress>02:00:00:00:01:0a</macAddress>
              <networkInterfaceId>eni-0000000000000010a</networkInterfaceId>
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
… (98 more lines)
```

#### 47. CreateNetworkInsightsPath

The question to answer: can SSH get from the internet gateway to the instance? `ClientToken` is an idempotency token: SDKs fill it in themselves (it's `@idempotencyToken` in the Smithy model), but a raw request must send one.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164444Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkInsightsPath
&Version=2016-11-15
&Source=igw-000000000000000ed
&Destination=i-0319ea49975b9a2ce
&Protocol=tcp
&DestinationPort=22
&ClientToken=ae47598b-fad9-47c4-9b55-071f6ffba368
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 872
date: Sat, 28 Nov 2026 16:44:44 GMT

<CreateNetworkInsightsPathResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsPath xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <networkInsightsPathId>nip-0000000000000010c</networkInsightsPathId>
    <networkInsightsPathArn>arn:aws:ec2:us-east-1:000000000000:network-insights-path/nip-0000000000000010c</networkInsightsPathArn>
    <createdDate>2026-11-28T16:44:44.929991Z</createdDate>
    <source>igw-000000000000000ed</source>
    <destination>i-0319ea49975b9a2ce</destination>
    <sourceArn>arn:aws:ec2:us-east-1:000000000000:internet-gateway/igw-000000000000000ed</sourceArn>
    <destinationArn>arn:aws:ec2:us-east-1:000000000000:instance/i-0319ea49975b9a2ce</destinationArn>
    <protocol>tcp</protocol>
    <destinationPort>22</destinationPort>
    <tagSet></tagSet>
  </networkInsightsPath>
  <requestId>3745aa99-aa30-4d81-9d43-5368606021f2</requestId>
</CreateNetworkInsightsPathResponse>
```

#### 48. StartNetworkInsightsAnalysis

Analyses the configuration (routes, gateways, security groups, ACLs) without sending any traffic.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164444Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsPathId=nip-0000000000000010c
&ClientToken=40b5296a-61c4-475a-b96b-951f97ae252e
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 657
date: Sat, 28 Nov 2026 16:44:44 GMT

<StartNetworkInsightsAnalysisResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysis xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <networkInsightsAnalysisId>nia-0000000000000010d</networkInsightsAnalysisId>
    <networkInsightsAnalysisArn>arn:aws:ec2:us-east-1:000000000000:network-insights-analysis/nia-0000000000000010d</networkInsightsAnalysisArn>
    <networkInsightsPathId>nip-0000000000000010c</networkInsightsPathId>
    <startDate>2026-11-28T16:44:44.937111Z</startDate>
    <status>running</status>
    <tagSet></tagSet>
  </networkInsightsAnalysis>
  <requestId>3e1cf659-da49-4e4c-8454-5ce96d0b8155</requestId>
</StartNetworkInsightsAnalysisResponse>
```

#### 49. DescribeNetworkInsightsAnalyses

(**waiter**, 1 s) A waiter for the analysis to finish. On AWS, `networkPathFound` would be the answer, with the hops or the blocking component. The emulator records the analysis but doesn't trace paths, so it ends `failed`, and its `statusMessage` says so.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164445Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkInsightsAnalyses
&Version=2016-11-15
&NetworkInsightsAnalysisId.1=nia-0000000000000010d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 832
date: Sat, 28 Nov 2026 16:44:45 GMT

<DescribeNetworkInsightsAnalysesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysisSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <networkInsightsAnalysisId>nia-0000000000000010d</networkInsightsAnalysisId>
      <networkInsightsAnalysisArn>arn:aws:ec2:us-east-1:000000000000:network-insights-analysis/nia-0000000000000010d</networkInsightsAnalysisArn>
      <networkInsightsPathId>nip-0000000000000010c</networkInsightsPathId>
      <startDate>2026-11-28T16:44:44.937111Z</startDate>
      <status>failed</status>
      <statusMessage>This emulator does not perform Reachability Analyzer path tracing, so no reachability result was produced for this path.</statusMessage>
      <tagSet></tagSet>
    </item>
  </networkInsightsAnalysisSet>
  <requestId>072e64f4-1303-443e-9c76-65d97ceba28a</requestId>
</DescribeNetworkInsightsAnalysesResponse>
```

### Delete

#### 50. DeleteNetworkInsightsAnalysis

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164445Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsAnalysis
&Version=2016-11-15
&NetworkInsightsAnalysisId=nia-0000000000000010d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 262
date: Sat, 28 Nov 2026 16:44:45 GMT

<DeleteNetworkInsightsAnalysisResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsAnalysisId>nia-0000000000000010d</networkInsightsAnalysisId>
  <requestId>ff424bfe-4d03-4277-9ec6-0217516b5456</requestId>
</DeleteNetworkInsightsAnalysisResponse>
```

#### 51. DeleteNetworkInsightsPath

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164445Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkInsightsPath
&Version=2016-11-15
&NetworkInsightsPathId=nip-0000000000000010c
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 246
date: Sat, 28 Nov 2026 16:44:45 GMT

<DeleteNetworkInsightsPathResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkInsightsPathId>nip-0000000000000010c</networkInsightsPathId>
  <requestId>9d0053af-3077-45be-be89-bc2f74920169</requestId>
</DeleteNetworkInsightsPathResponse>
```

#### 52. TerminateInstances

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164445Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea49975b9a2ce
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 434
date: Sat, 28 Nov 2026 16:44:45 GMT

<TerminateInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-0319ea49975b9a2ce</instanceId>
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
  <requestId>a8e63dad-0bf2-445d-b85b-d80d4d15df98</requestId>
</TerminateInstancesResponse>
```

#### 53. DescribeInstances

(**waiter**, 1 s) A waiter for `terminated`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164446Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea49975b9a2ce
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 3028
date: Sat, 28 Nov 2026 16:44:46 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-00000000000000003</reservationId>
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
          <tagSet></tagSet>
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
X-Amz-Date: 20261128T164446Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=192.168.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:47 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>2dc8c6ac-6d8f-40fb-8941-d8081d5b0369</requestId>
</DeleteRouteResponse>
```

#### 55. DeleteVpnConnection

Its routes go with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnConnection
&Version=2016-11-15
&VpnConnectionId=vpn-00000000000000107
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 187
date: Sat, 28 Nov 2026 16:44:47 GMT

<DeleteVpnConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>d96782d8-dde8-4e3e-939e-7a9503363fe6</requestId>
</DeleteVpnConnectionResponse>
```

#### 56. DetachVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachVpnGateway
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
&VpnGatewayId=vgw-00000000000000106
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:47 GMT

<DetachVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>aa343b2d-3dfa-4d0f-aed2-22d469dc38f4</requestId>
</DetachVpnGatewayResponse>
```

#### 57. DeleteVpnGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpnGateway
&Version=2016-11-15
&VpnGatewayId=vgw-00000000000000106
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:47 GMT

<DeleteVpnGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>76161366-639d-4fba-815e-cc0204081034</requestId>
</DeleteVpnGatewayResponse>
```

#### 58. DeleteCustomerGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCustomerGateway
&Version=2016-11-15
&CustomerGatewayId=cgw-00000000000000105
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:47 GMT

<DeleteCustomerGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>aebf6938-4f72-405c-9a4e-f88c97f155c8</requestId>
</DeleteCustomerGatewayResponse>
```

#### 59. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=172.16.0.0%2F12
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:47 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>8f7fe292-1d50-4433-a6c5-945eb0ddd8ce</requestId>
</DeleteRouteResponse>
```

#### 60. DisassociateTransitGatewayRouteTable

The association goes to `disassociating` first. (`DeleteTransitGatewayRoute` isn't implemented in the emulator yet; deleting the route table removes its routes anyway.)

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164447Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-00000000000000104
&TransitGatewayAttachmentId=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 549
date: Sat, 28 Nov 2026 16:44:47 GMT

<DisassociateTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <association xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-00000000000000104</transitGatewayRouteTableId>
    <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
    <resourceId>vpc-000000000000000e3</resourceId>
    <resourceType>vpc</resourceType>
    <state>disassociating</state>
  </association>
  <requestId>e939e629-2321-40ac-b9d9-6350e8a15327</requestId>
</DisassociateTransitGatewayRouteTableResponse>
```

#### 61. GetTransitGatewayRouteTableAssociations

(**waiter**, 1 s) A waiter: a route table with associations can't be deleted (`IncorrectState`), even one still disassociating.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164448Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTransitGatewayRouteTableAssociations
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-00000000000000104
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 235
date: Sat, 28 Nov 2026 16:44:48 GMT

<GetTransitGatewayRouteTableAssociationsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associations></associations>
  <requestId>f1165019-0ed9-4fae-9353-fdeebab89e63</requestId>
</GetTransitGatewayRouteTableAssociationsResponse>
```

#### 62. DeleteTransitGatewayRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164448Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayRouteTable
&Version=2016-11-15
&TransitGatewayRouteTableId=tgw-rtb-00000000000000104
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 657
date: Sat, 28 Nov 2026 16:44:48 GMT

<DeleteTransitGatewayRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayRouteTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayRouteTableId>tgw-rtb-00000000000000104</transitGatewayRouteTableId>
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <state>deleting</state>
    <defaultAssociationRouteTable>false</defaultAssociationRouteTable>
    <defaultPropagationRouteTable>false</defaultPropagationRouteTable>
    <creationTime>2026-11-28T16:44:41.796675Z</creationTime>
    <tagSet></tagSet>
  </transitGatewayRouteTable>
  <requestId>b1712c0b-b64b-4289-9015-dfc411271be9</requestId>
</DeleteTransitGatewayRouteTableResponse>
```

#### 63. DeleteTransitGatewayVpcAttachment

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164448Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGatewayVpcAttachment
&Version=2016-11-15
&TransitGatewayAttachmentId=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 865
date: Sat, 28 Nov 2026 16:44:48 GMT

<DeleteTransitGatewayVpcAttachmentResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachment xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <vpcId>vpc-000000000000000e3</vpcId>
    <vpcOwnerId>000000000000</vpcOwnerId>
    <state>deleting</state>
    <subnetIds>
      <item>subnet-000000000000000eb</item>
    </subnetIds>
    <creationTime>2026-11-28T16:44:40.757269Z</creationTime>
    <options>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
      <ipv6Support>disable</ipv6Support>
      <applianceModeSupport>disable</applianceModeSupport>
    </options>
  </transitGatewayVpcAttachment>
  <requestId>e76f3840-59c7-4949-abc5-742021b7d4f2</requestId>
</DeleteTransitGatewayVpcAttachmentResponse>
```

#### 64. DescribeTransitGatewayVpcAttachments

(**waiter**, 1 s) A waiter: the transit gateway can't be deleted while it has attachments.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTransitGatewayVpcAttachments
&Version=2016-11-15
&TransitGatewayAttachmentIds.1=tgw-attach-00000000000000103
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 885
date: Sat, 28 Nov 2026 16:44:49 GMT

<DescribeTransitGatewayVpcAttachmentsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGatewayVpcAttachments>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <transitGatewayAttachmentId>tgw-attach-00000000000000103</transitGatewayAttachmentId>
      <transitGatewayId>tgw-00000000000000102</transitGatewayId>
      <vpcId>vpc-000000000000000e3</vpcId>
      <vpcOwnerId>000000000000</vpcOwnerId>
      <state>deleted</state>
      <subnetIds>
        <item>subnet-000000000000000eb</item>
      </subnetIds>
      <creationTime>2026-11-28T16:44:40.757269Z</creationTime>
      <options>
        <dnsSupport>enable</dnsSupport>
        <securityGroupReferencingSupport>enable</securityGroupReferencingSupport>
        <ipv6Support>disable</ipv6Support>
        <applianceModeSupport>disable</applianceModeSupport>
      </options>
    </item>
  </transitGatewayVpcAttachments>
  <requestId>67b90351-98a7-4a50-9734-a847e056ef3d</requestId>
</DescribeTransitGatewayVpcAttachmentsResponse>
```

#### 65. DeleteTransitGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTransitGateway
&Version=2016-11-15
&TransitGatewayId=tgw-00000000000000102
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1025
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteTransitGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <transitGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <transitGatewayId>tgw-00000000000000102</transitGatewayId>
    <transitGatewayArn>arn:aws:ec2:us-east-1:000000000000:transit-gateway/tgw-00000000000000102</transitGatewayArn>
    <state>deleting</state>
    <ownerId>000000000000</ownerId>
    <description>docs hub</description>
    <creationTime>2026-11-28T16:44:39.732455Z</creationTime>
    <options>
      <amazonSideAsn>64512</amazonSideAsn>
      <autoAcceptSharedAttachments>disable</autoAcceptSharedAttachments>
      <defaultRouteTableAssociation>disable</defaultRouteTableAssociation>
      <defaultRouteTablePropagation>disable</defaultRouteTablePropagation>
      <vpnEcmpSupport>enable</vpnEcmpSupport>
      <dnsSupport>enable</dnsSupport>
      <securityGroupReferencingSupport>disable</securityGroupReferencingSupport>
      <multicastSupport>disable</multicastSupport>
    </options>
    <tagSet></tagSet>
  </transitGateway>
  <requestId>7770e3f5-4112-4fb6-ad7f-1f0bfbca3dc3</requestId>
</DeleteTransitGatewayResponse>
```

#### 66. AssociateDhcpOptions

Back to the default DHCP options, so the custom set can be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=default
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 189
date: Sat, 28 Nov 2026 16:44:49 GMT

<AssociateDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>57074f8f-887b-40a2-bb01-ff9509565924</requestId>
</AssociateDhcpOptionsResponse>
```

#### 67. DeleteDhcpOptions

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDhcpOptions
&Version=2016-11-15
&DhcpOptionsId=dopt-00000000000000101
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 183
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteDhcpOptionsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>1bdc8682-0d56-4dc2-a773-b198e4a92955</requestId>
</DeleteDhcpOptionsResponse>
```

#### 68. DeleteFlowLogs

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteFlowLogs
&Version=2016-11-15
&FlowLogId.1=fl-00000000000000100
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteFlowLogsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful></unsuccessful>
  <requestId>d0bfcdde-4acd-4b42-a263-73d7c201d96b</requestId>
</DeleteFlowLogsResponse>
```

#### 69. DeleteBucket

**Request**

```http
DELETE /docs-flow-logs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/xml
x-amz-request-id: 00017UDEU8U4POOS
x-amz-id-2: bTwOV9isGi4+PpFVR+0/eTNAkJVfLB7T5L/TxVn0C5SZyraqE4e64YGTV6Wt1PEB
date: Sat, 28 Nov 2026 16:44:49 GMT
```

#### 70. RevokeSecurityGroupIngress

A prefix list that a rule uses can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-000000000000000f0
&SecurityGroupRuleId.1=sgr-000000000000000ff
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 569
date: Sat, 28 Nov 2026 16:44:49 GMT

<RevokeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <revokedSecurityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000ff</securityGroupRuleId>
      <groupId>sg-000000000000000f0</groupId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>22</fromPort>
      <toPort>22</toPort>
      <prefixListId>pl-000000000000000fe</prefixListId>
    </item>
  </revokedSecurityGroupRuleSet>
  <requestId>ce4be231-b15d-4e10-8740-d28df605dab9</requestId>
</RevokeSecurityGroupIngressResponse>
```

#### 71. DeleteManagedPrefixList

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteManagedPrefixList
&Version=2016-11-15
&PrefixListId=pl-000000000000000fe
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 601
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteManagedPrefixListResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <prefixList xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <prefixListId>pl-000000000000000fe</prefixListId>
    <addressFamily>IPv4</addressFamily>
    <state>delete-in-progress</state>
    <prefixListArn>arn:aws:ec2:us-east-1:000000000000:prefix-list/pl-000000000000000fe</prefixListArn>
    <prefixListName>docs-offices</prefixListName>
    <maxEntries>5</maxEntries>
    <version>2</version>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
  </prefixList>
  <requestId>7d18a91f-7c0a-466b-92b4-19224b3189f2</requestId>
</DeleteManagedPrefixListResponse>
```

#### 72. DeleteVpcEndpoints

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-000000000000000fa
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful></unsuccessful>
  <requestId>997bbd14-ffc8-429e-874c-da3214bf975e</requestId>
</DeleteVpcEndpointsResponse>
```

#### 73. DescribeVpcEndpoints

(**waiter**, 0 s) A waiter: the endpoint's network interface holds the subnet and the security group until it's gone. Here the answer is `InvalidVpcEndpointId.NotFound`, which is what the waiter waits for.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-000000000000000fa
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 290
date: Sat, 28 Nov 2026 16:44:49 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpcEndpointId.NotFound</Code>
      <Message>The Vpc Endpoint Id &apos;vpce-000000000000000fa&apos; does not exist</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-00000000000a</RequestID>
</Response>
```

#### 74. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationIpv6CidrBlock=%3A%3A%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>1ec71e34-9cb3-47a6-92b3-114011a5971c</requestId>
</DeleteRouteResponse>
```

#### 75. DeleteEgressOnlyInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEgressOnlyInternetGateway
&Version=2016-11-15
&EgressOnlyInternetGatewayId=eigw-000000000000000f8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 219
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteEgressOnlyInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <returnCode>true</returnCode>
  <requestId>bb8f066f-167d-4cff-b541-900abb5fa563</requestId>
</DeleteEgressOnlyInternetGatewayResponse>
```

#### 76. DisassociateSubnetCidrBlock

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateSubnetCidrBlock
&Version=2016-11-15
&AssociationId=subnet-cidr-assoc-000000000000000f7
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 516
date: Sat, 28 Nov 2026 16:44:49 GMT

<DisassociateSubnetCidrBlockResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <ipv6CidrBlockAssociation xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationId>subnet-cidr-assoc-000000000000000f7</associationId>
    <ipv6CidrBlock>2600:1f00:0:f500::/64</ipv6CidrBlock>
    <ipv6CidrBlockState>
      <state>disassociating</state>
    </ipv6CidrBlockState>
  </ipv6CidrBlockAssociation>
  <subnetId>subnet-000000000000000eb</subnetId>
  <requestId>2d40d37e-d2d8-4f89-be0a-d48310d99b8f</requestId>
</DisassociateSubnetCidrBlockResponse>
```

#### 77. DeleteSubnet

On AWS, `DisassociateVpcCidrBlock` would now remove the secondary and IPv6 ranges; the emulator doesn't implement it yet (`501`), and deleting the VPC removes them anyway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-000000000000000f3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>100b830b-66d7-4e34-bbf2-c5dc556f2328</requestId>
</DeleteSubnetResponse>
```

#### 78. DeleteSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-000000000000000f0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 226
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <groupId>sg-000000000000000f0</groupId>
  <requestId>aab8d6a3-aae6-4bba-bb67-246dedcc7a46</requestId>
</DeleteSecurityGroupResponse>
```

#### 79. DisassociateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteTable
&Version=2016-11-15
&AssociationId=rtbassoc-000000000000000ef
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 307
date: Sat, 28 Nov 2026 16:44:49 GMT

<DisassociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>disassociating</state>
  </associationState>
  <return>true</return>
  <requestId>50132cea-f61f-4d21-804a-7f668f848902</requestId>
</DisassociateRouteTableResponse>
```

#### 80. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
&DestinationCidrBlock=0.0.0.0%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>7169dc8c-e14f-4611-b08d-33d02728c620</requestId>
</DeleteRouteResponse>
```

#### 81. DeleteRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ee
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>463f2ed0-f3bb-446d-a3dd-9286df6580fe</requestId>
</DeleteRouteTableResponse>
```

#### 82. DetachInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000ed
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:49 GMT

<DetachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>de7d0e63-4ee9-4f0b-ba3a-2178265dfce0</requestId>
</DetachInternetGatewayResponse>
```

#### 83. DeleteInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000ed
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>fd2aa09a-a3fd-45b7-aadf-4a8a05991657</requestId>
</DeleteInternetGatewayResponse>
```

#### 84. DeleteSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-000000000000000eb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>f089a316-0c07-4708-85d1-6f5449d84923</requestId>
</DeleteSubnetResponse>
```

#### 85. DeleteVpc

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164449Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-000000000000000e3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Sat, 28 Nov 2026 16:44:49 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>0a087259-df24-45f7-bbd4-64a496e5d5fb</requestId>
</DeleteVpcResponse>
```
<!-- END captured calls -->
