# AWS VPC networking

A **VPC** (Virtual Private Cloud) is your own private network inside an AWS Region. Everything that has an IP address in AWS, such as EC2 instances, ECS and EKS tasks, load balancers, RDS databases and Lambda functions attached to a VPC, lives in one. This page explains the parts and how a packet moves between them: subnets, route tables, the internet gateway, NAT gateways, security groups, network ACLs, VPC endpoints, and the ways to connect VPCs to each other.

[Beyond the basics](vpc-advanced.md) covers IPv6, interface endpoints, prefix lists, flow logs, DHCP options, Transit Gateway, VPN and Reachability Analyzer.

The API behind all of this is EC2's (`CreateVpc`, `CreateSubnet`, `CreateRoute`, …), which uses the `ec2Query` protocol. [Amazon Elastic Compute Cloud](../aws-emulator/ec2.md) walks through those calls against the local emulator, with the real requests and responses.

## The big picture

A typical production layout: one VPC, two Availability Zones, and three tiers of subnets in each.

```text
                                          ┌────────────┐
                                          │ Internet   │
                                          └──────┬─────┘
                                                 ▼
                              ┌────────────────────────────────────┐
                              │ Internet gateway  igw-1            │
                              │ attached to the VPC, one per VPC   │
                              └──────────────────┬─────────────────┘
                                                 ▼
┌─ VPC 10.0.0.0/16  (one Region, e.g. us-east-1) ────────────────────────────────────────────────┐
│ ┌─ Availability Zone us-east-1a ─────────────┐  ┌─ Availability Zone us-east-1b ─────────────┐ │
│ │ ┌────────────────────────────────────────┐ │  │ ┌────────────────────────────────────────┐ │ │
│ │ │ Public subnet  10.0.0.0/24             │ │  │ │ Public subnet  10.0.1.0/24             │ │ │
│ │ │   ALB node                             │ │  │ │   ALB node                             │ │ │
│ │ │   NAT gateway nat-a  (Elastic IP)      │ │  │ │   NAT gateway nat-b  (Elastic IP)      │ │ │
│ │ │   route table: rt-public               │ │  │ │   route table: rt-public               │ │ │
│ │ └────────────────────────────────────────┘ │  │ └────────────────────────────────────────┘ │ │
│ │                                            │  │                                            │ │
│ │ ┌────────────────────────────────────────┐ │  │ ┌────────────────────────────────────────┐ │ │
│ │ │ Private subnet (app)  10.0.10.0/24     │ │  │ │ Private subnet (app)  10.0.11.0/24     │ │ │
│ │ │   EC2 / ECS / EKS tasks                │ │  │ │   EC2 / ECS / EKS tasks                │ │ │
│ │ │   no public IPs                        │ │  │ │   no public IPs                        │ │ │
│ │ │   route table: rt-private-a            │ │  │ │   route table: rt-private-b            │ │ │
│ │ └────────────────────────────────────────┘ │  │ └────────────────────────────────────────┘ │ │
│ │                                            │  │                                            │ │
│ │ ┌────────────────────────────────────────┐ │  │ ┌────────────────────────────────────────┐ │ │
│ │ │ Private subnet (data)  10.0.20.0/24    │ │  │ │ Private subnet (data)  10.0.21.0/24    │ │ │
│ │ │   RDS, ElastiCache                     │ │  │ │   RDS, ElastiCache                     │ │ │
│ │ │   no route to the internet             │ │  │ │   no route to the internet             │ │ │
│ │ │   route table: rt-data                 │ │  │ │   route table: rt-data                 │ │ │
│ │ └────────────────────────────────────────┘ │  │ └────────────────────────────────────────┘ │ │
│ └────────────────────────────────────────────┘  └────────────────────────────────────────────┘ │
│                                                                                                │
│ rt-public      10.0.0.0/16 → local     0.0.0.0/0 → igw-1                                       │
│ rt-private-a   10.0.0.0/16 → local     0.0.0.0/0 → nat-a      (rt-private-b → nat-b)           │
│ rt-data        10.0.0.0/16 → local     pl-s3 → vpce-s3   (gateway endpoint, no internet)       │
│                                                                                                │
│ A subnet is public only because its route table sends 0.0.0.0/0 to the internet gateway.       │
│                                                                                                │
└────────────────────────────────────────────────────────────────────────────────────────────────┘
```

The rest of the page goes through each piece.

## Regions and Availability Zones

- **Region:** a geographic area, such as `us-east-1` (N. Virginia) or `eu-west-2` (London). A VPC belongs to exactly one Region.
- **Availability Zone (AZ):** one or more data centres within a Region, with independent power and networking. A Region has three or more. AZs are connected by fast, low-latency links.
- **Why it matters:** a subnet lives in exactly one AZ. To survive the loss of an AZ, you put a subnet of each tier in at least two AZs and spread your instances across them, as in the diagram. An Application Load Balancer requires subnets in at least two AZs.

## The VPC

A VPC is defined by its IPv4 address range, a **CIDR block** such as `10.0.0.0/16`:

| CIDR | Addresses | Typical use |
|---|---|---|
| `/16` | 65,536 | A whole VPC (the largest a VPC CIDR can be) |
| `/20` | 4,096 | A large subnet (the default VPC's subnets) |
| `/24` | 256 | A common subnet size |
| `/28` | 16 | The smallest a subnet (or VPC) can be |

- **Use private ranges** (RFC 1918): `10.0.0.0/8`, `172.16.0.0/12` or `192.168.0.0/16`.
- **Plan for no overlap.** Two VPCs whose ranges overlap can't be peered or routed to each other, and neither can a VPC and your office network with the same range. Give each VPC its own block, for example `10.0.0.0/16`, `10.1.0.0/16`, `10.2.0.0/16`.
- **Ranges can grow:** you can add secondary CIDR blocks later, and a VPC can also have an IPv6 block.
- **DNS settings:** `enableDnsSupport` (the VPC's DNS resolver answers queries) and `enableDnsHostnames` (instances get DNS names) should both be on. Private hosted zones in Route 53 and private DNS for interface endpoints need them.
- **The default VPC:** every account has one per Region (`172.31.0.0/16`, with a public `/20` subnet in each AZ). It's convenient for experiments, but production workloads should get VPCs you design.

## Subnets

A subnet is a slice of the VPC's range in one AZ: `10.0.0.0/24` in `us-east-1a`. Every instance gets its private IP from a subnet.

**AWS reserves five addresses in every subnet.** In `10.0.0.0/24`:

| Address | Reserved for |
|---|---|
| `10.0.0.0` | The network address |
| `10.0.0.1` | The VPC router |
| `10.0.0.2` | The Amazon DNS server (the resolver is at the VPC's base address + 2) |
| `10.0.0.3` | Future use |
| `10.0.0.255` | The broadcast address (VPCs don't support broadcast, but it's reserved anyway) |

So a `/24` has 251 usable addresses, and a `/28` has 11.

### Public and private subnets

There's no "public" checkbox on a subnet. **A subnet is public if its route table sends internet traffic (`0.0.0.0/0`) to an internet gateway**, and private otherwise. The usual tiers:

| Tier | Route for `0.0.0.0/0` | What goes there |
|---|---|---|
| Public | → internet gateway | Load balancers, NAT gateways, bastion hosts. Rarely application servers. |
| Private (app) | → NAT gateway | Application servers and containers: they can call out (package updates, external APIs) but can't be reached from the internet |
| Private (data, "isolated") | none | Databases and caches: no internet in either direction; AWS services through VPC endpoints |

An instance in a public subnet still needs a **public IPv4 address** to use the internet gateway. A subnet setting (`MapPublicIpOnLaunch`) can give every new instance one automatically.

## Route tables

A route table is a list of rules: *traffic for this destination goes to that target*. Every subnet is associated with exactly one route table. A subnet with no explicit association uses the VPC's **main route table**.

```text
Destination       Target          Meaning
10.0.0.0/16       local           anything in the VPC: delivered directly (always present)
0.0.0.0/0         igw-1           everything else: the internet gateway (makes the subnet public)
pl-63a5400a       vpce-s3         S3's address ranges (a prefix list): the S3 gateway endpoint
10.1.0.0/16       pcx-1           another VPC, over a peering connection
172.16.0.0/12     tgw-1           the office and other VPCs, through a transit gateway
```

- **The most specific route wins** (longest prefix match). A packet for `10.0.10.14` matches both `10.0.0.0/16` and `0.0.0.0/0`; `/16` is more specific, so it stays inside the VPC. That's why the `local` route keeps internal traffic internal, whatever else the table says.
- **Targets** include an internet gateway (`igw-`), a NAT gateway (`nat-`), a gateway endpoint (`vpce-`), a peering connection (`pcx-`), a transit gateway (`tgw-`), a virtual private gateway for VPN (`vgw-`), an egress-only internet gateway for IPv6 (`eigw-`), or a network interface (`eni-`), for a firewall appliance.
- **One table can serve many subnets.** All public subnets usually share one table. Private subnets get one table per AZ, so each AZ uses the NAT gateway in its own AZ (`rt-private-a` → `nat-a`).

## Internet gateway

An internet gateway (`igw-`) connects a VPC to the internet. You create it, attach it to the VPC (one per VPC), and point a route at it.

- **It isn't a box you size.** It's a managed, horizontally scaled, redundant component with no bandwidth limit of its own, and it costs nothing (the data transfer does).
- **It translates addresses, one to one.** An instance only knows its private IP: `ip addr` on the instance shows `10.0.0.25`, never its public IP. The internet gateway maps each public IPv4 address to its private one on the way in and out.
- **Inbound traffic needs four things.** For an instance to be reachable from the internet:
  1. its subnet's route table sends `0.0.0.0/0` to the internet gateway;
  2. it has a public IPv4 address or an Elastic IP;
  3. its security group allows the traffic in;
  4. the subnet's network ACL allows it in, and the replies out.

**Public IPv4 addresses.** An auto-assigned public IP changes when the instance stops and starts. An **Elastic IP** is a static address you allocate to your account and attach where you like. Since February 2024, AWS charges for every public IPv4 address, in use or not, so a design that puts only load balancers and NAT gateways in public subnets also saves money.

A request from the internet to an application behind a load balancer:

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│ Client 203.0.113.7  →  GET https://shop.example.com/                         │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ DNS: shop.example.com → ALB public IPs (one per AZ)                          │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ Internet gateway: public IP of the ALB node → its private IP 10.0.0.25       │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ ALB node in the public subnet                                                │
│ security group sg-alb: allow 443 from 0.0.0.0/0                              │
└──────────────────────────────────────────────────────────────────────────────┘
        │  a new connection, from the ALB node 10.0.0.25
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ Target: app task 10.0.10.14:8080 in a private subnet                         │
│ route 10.0.0.0/16 → local                                                    │
│ security group sg-app: allow 8080 from sg-alb                                │
└──────────────────────────────────────────────────────────────────────────────┘
```

The application itself never has a public address. Only the load balancer does.

## NAT gateway

A NAT gateway lets instances in private subnets **start** connections to the internet, while nothing on the internet can start a connection to them.

- **It lives in a public subnet** and has an Elastic IP. The private subnets' route tables send `0.0.0.0/0` to it, and its own subnet's table sends `0.0.0.0/0` to the internet gateway.
- **It's zonal.** A NAT gateway lives in one AZ. If that AZ fails, private subnets in other AZs that route through it lose internet access. So production VPCs have one NAT gateway per AZ, each used by the private subnets of its own AZ. This also avoids cross-AZ data charges.
- **It costs money twice:** per hour, and per gigabyte processed. A busy private subnet pulling container images or talking to S3 through a NAT gateway can run up a large bill; VPC endpoints ([below](#vpc-endpoints)) take that traffic off the NAT gateway.
- **It scales on its own** (from 5 Gbps up to 100 Gbps), and supports up to 55,000 simultaneous connections to each unique destination per IP address; add secondary IPs if you need more.
- **Alternatives:**
  - a **NAT instance**: an EC2 instance doing NAT. Cheaper, but you manage, patch and scale it;
  - a **private NAT gateway**: NAT between private networks, for example when two networks have overlapping ranges;
  - for IPv6, an **egress-only internet gateway**: IPv6 addresses are public, so there's no translation, but it blocks inbound connections, like NAT does.

A call from a private subnet to an external API:

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│ App task 10.0.10.14  →  https://api.stripe.com  (54.187.x.x)                 │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ rt-private-a: 0.0.0.0/0 → nat-a  (longest prefix: 10.0.0.0/16 doesn't match) │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ NAT gateway nat-a in the public subnet                                       │
│ source 10.0.10.14:51000  →  rewritten to 10.0.0.9:3071 (its private IP)      │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ rt-public: 0.0.0.0/0 → igw-1                                                 │
└──────────────────────────────────────────────────────────────────────────────┘
        │
        ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ Internet gateway: 10.0.0.9 → the NAT gateway's Elastic IP 198.51.100.4       │
│ the internet sees 198.51.100.4; replies come back the same way               │
└──────────────────────────────────────────────────────────────────────────────┘
```

The reply comes back to `198.51.100.4`. The internet gateway maps it to the NAT gateway's private IP, and the NAT gateway, which remembers the connection, rewrites the destination back to `10.0.10.14:51000`.

## Security groups

A security group is a **stateful firewall attached to a network interface** (an instance, a task, a load balancer, a database). It decides which traffic may reach that interface and leave it. Its rules are written per protocol and port, which is to say per program: [Ports and sockets](ports.md) explains why.

- **Allow rules only.** There's no "deny": anything not allowed is dropped.
- **Stateful.** If a request is allowed in, its reply is allowed out automatically, and the other way round. You never write rules for return traffic.
- **The defaults:** a new security group allows no inbound traffic and all outbound traffic. Each VPC's default group also allows inbound traffic from members of itself.
- **Rules can name other security groups instead of IP ranges.** "Allow 5432 from `sg-app`" means "from any interface in `sg-app`", wherever it runs and however many there are. This is the main tool for tiered applications:

```text
┌─ sg-alb ─────────────────┐       ┌─ sg-app ─────────────────┐       ┌─ sg-db ──────────────────┐
│ inbound:                 │       │ inbound:                 │       │ inbound:                 │
│   443 from 0.0.0.0/0     │       │   8080 from sg-alb       │       │   5432 from sg-app       │
│ outbound:                │ ────► │ outbound:                │ ────► │ outbound:                │
│   8080 to sg-app         │       │   5432 to sg-db, 443 any │       │   none needed            │
│                          │       │                          │       │                          │
└──────────────────────────┘       └──────────────────────────┘       └──────────────────────────┘

Rules name the other group, not IP addresses: tasks can scale and move without rule changes.
```

- **Up to five groups per interface** by default. The rules of all of them apply together, so traffic is allowed if any rule in any group allows it.
- **Changes apply at once,** to existing interfaces too.

## Network ACLs

A network ACL (NACL) is a **stateless firewall at the subnet boundary**. Every packet entering or leaving the subnet is checked against it.

- **Allow and deny rules,** numbered and evaluated from the lowest number up. The first match decides.
- **Stateless:** a reply is checked like any other packet. If you allow inbound HTTPS, you must also allow the outbound replies, which go to the client's ephemeral port. AWS recommends allowing ports `1024-65535` for that.
- **The defaults:** a VPC's default network ACL allows everything in both directions, so most VPCs leave it alone and do all filtering with security groups. A new custom network ACL denies everything until you add rules.
- **What they're for:** coarse, subnet-wide rules that security groups can't express, such as *deny* rules ("block this address range"), or a hard boundary (the data subnets accept nothing from the public subnets).

Why stateless needs the extra rule:

```text
┌─ Request ───────────────────────────────────┐   ┌─ Reply ──────────────────────────────────────┐
│ Client 203.0.113.7:50123                    │   │ Instance 10.0.0.25:443                       │
│ │                                           │   │ │                                            │
│ ▼  request to port 443                      │   │ ▼  reply to port 50123                       │
│ Network ACL: needs an inbound rule for 443  │   │ Security group: allowed automatically        │
│ │                                           │   │ │  (stateful: it saw the request)            │
│ ▼                                           │   │ ▼                                            │
│ Security group: allow 443 inbound           │   │ Network ACL: needs an OUTBOUND rule for      │
│ │                                           │   │ │  ports 1024-65535 (stateless)              │
│ ▼                                           │   │ ▼                                            │
│ Instance 10.0.0.25:443                      │   │ Client 203.0.113.7:50123                     │
│                                             │   │                                              │
└─────────────────────────────────────────────┘   └──────────────────────────────────────────────┘
```

### Security group or network ACL?

| | Security group | Network ACL |
|---|---|---|
| Attached to | A network interface (instance, task, load balancer, database) | A subnet |
| State | Stateful: replies are allowed automatically | Stateless: replies need their own rule |
| Rules | Allow only | Allow and deny, numbered, first match wins |
| Can refer to | IP ranges, prefix lists, other security groups | IP ranges only |
| Default | Inbound: nothing. Outbound: everything | Default ACL: everything. A new custom ACL: nothing |
| Typical use | Almost all filtering | Coarse subnet-wide deny rules and boundaries |

## VPC endpoints

AWS service APIs such as S3, DynamoDB, SQS and Secrets Manager have public endpoints. Without help, a private instance reaches them through the NAT gateway and the internet gateway. VPC endpoints keep that traffic inside the AWS network.

| | Gateway endpoint | Interface endpoint (PrivateLink) |
|---|---|---|
| Services | S3 and DynamoDB only | Most AWS services, and services other accounts publish |
| How it works | A route: the service's prefix list → `vpce-` | A network interface with a private IP in your subnet; the service's DNS name resolves to it |
| Cost | Free | Per hour per AZ, plus per GB |
| Reachable from | Only the VPC whose route tables have the route | The VPC, and from on-premises or peered networks through it |

```text
┌─ Without an endpoint ──────────────────────┐      ┌─ With a gateway endpoint ──────────────────┐
│ App task in a private subnet               │      │ App task in a private subnet               │
│ │  to s3.us-east-1.amazonaws.com           │      │ │  to s3.us-east-1.amazonaws.com           │
│ ▼                                          │      │ ▼                                          │
│ rt-private-a: 0.0.0.0/0 → nat-a            │      │ rt-private-a: pl-s3 → vpce-s3              │
│ │                                          │      │ │  (the prefix list is more specific       │
│ ▼                                          │      │ │   than 0.0.0.0/0, so it wins)            │
│ NAT gateway → IGW → S3 public endpoint     │      │ ▼                                          │
│                                            │      │ S3, over the AWS network                   │
│ pays NAT data processing per GB            │      │                                            │
│                                            │      │ gateway endpoint: no charge                │
└────────────────────────────────────────────┘      └────────────────────────────────────────────┘
```

Gateway endpoints for S3 and DynamoDB are almost always worth adding: they're free and they take traffic off the NAT gateway. They also let the isolated data tier reach S3 for backups without any internet route. An endpoint can have a **policy** ("only this bucket"), and an S3 bucket policy can require requests to come through a given endpoint (`aws:SourceVpce`).

## Connecting VPCs and networks

```text
┌─ VPC peering: a mesh ───────────────────────┐    ┌─ Transit Gateway: a hub ────────────────────┐
│ VPC A ◄──────► VPC B                        │    │ VPC A    VPC B    VPC C    on-prem          │
│   ▲              ▲                          │    │   │        │        │        │              │
│   │              │                          │    │   └────────┴─────┬──┴────────┘              │
│   ▼              ▼                          │    │                  ▼                          │
│ VPC C ◄──────► VPC D                        │    │          Transit Gateway                    │
│                                             │    │                                             │
│ Each pair needs its own peering (4 VPCs:    │    │ One attachment per VPC or VPN; route        │
│ 6 peerings for a full mesh). Peering isn't  │    │ tables on the transit gateway decide        │
│ transitive, and CIDRs must not overlap.     │    │ who reaches whom. Scales to hundreds        │
│ Fine for a few VPCs.                        │    │ of VPCs and accounts.                       │
│                                             │    │                                             │
└─────────────────────────────────────────────┘    └─────────────────────────────────────────────┘
```

- **VPC peering:** a direct, private link between two VPCs, in the same or another account and Region. Each side adds routes to the other's range (`10.1.0.0/16 → pcx-1`). It's simple and has no hourly cost, but it isn't transitive, and the two ranges must not overlap.
- **Transit Gateway:** a regional hub. VPCs, VPN connections and Direct Connect gateways attach to it, and its route tables decide who reaches whom. It's the usual choice once there are more than a handful of VPCs, or several accounts.
- **Site-to-Site VPN:** an encrypted IPsec tunnel between a VPC (through a virtual private gateway or a transit gateway) and your office or data centre, over the internet.
- **Direct Connect:** a dedicated private line between your data centre and AWS, for steady bandwidth and latency.
- **PrivateLink:** exposes *one service* (behind a Network Load Balancer) to other VPCs as an interface endpoint, without connecting the networks. Ranges may overlap, and consumers can only reach that one service.
- **VPC Lattice:** an application-level service network that connects services across VPCs and accounts with its own auth policies ([VPC Lattice](../aws-emulator/vpc-lattice.md)).

## DNS inside a VPC

- **The Route 53 Resolver** answers DNS queries from inside the VPC, at the VPC's base address + 2 (`10.0.0.2`) and at `169.254.169.253`.
- **Instances get names** such as `ip-10-0-10-14.ec2.internal`, if `enableDnsHostnames` is on.
- **Private hosted zones** give your own names (`db.internal.example.com`) that resolve only inside the VPCs you associate them with.
- **Resolver endpoints and rules** forward queries between the VPC and on-premises DNS, in either direction.

## Seeing what happens

- **VPC Flow Logs** record metadata about IP traffic (addresses, ports, protocol, bytes, and whether it was `ACCEPT`ed or `REJECT`ed), not the packets themselves. They can be turned on for a VPC, a subnet or one network interface, and delivered to CloudWatch Logs, S3 or Firehose. A `REJECT` for a connection you expected to work points at a security group or network ACL.
- **Reachability Analyzer** checks, without sending traffic, whether a path exists between two resources (say an instance and an internet gateway), and names the route table, security group or ACL that blocks it.

## Why can't my instance reach the internet?

| Check | Public subnet | Private subnet |
|---|---|---|
| Route | `0.0.0.0/0 → igw-` in the subnet's route table | `0.0.0.0/0 → nat-` in the subnet's route table |
| Address | The instance has a public IP or Elastic IP | The NAT gateway is in a *public* subnet, has an Elastic IP, and is `available` |
| NAT's own route | n/a | The NAT gateway's subnet routes `0.0.0.0/0 → igw-` |
| Security group | Outbound allows the traffic (the default does) | Same |
| Network ACL | Allows the traffic out *and* the replies (`1024-65535`) in | Same, on both the instance's and the NAT gateway's subnets |
| DNS | `enableDnsSupport` is on | Same |
| Inside the instance | The OS firewall (`iptables`, `firewalld`) | Same |

For "the internet can't reach my instance", add: inbound security group and network ACL rules, and whether the instance is listening on that port on `0.0.0.0` rather than `127.0.0.1`.

## Building it, call by call

The layout from the big picture, for one AZ, with the AWS CLI. Each command is one EC2 API call (`create-vpc` is `CreateVpc`, and so on), sent with the `ec2Query` protocol. The [emulator walkthrough](../aws-emulator/ec2.md) shows the same calls as raw HTTP:

```sh
# 1. The VPC, with DNS on
aws ec2 create-vpc --cidr-block 10.0.0.0/16
aws ec2 modify-vpc-attribute --vpc-id vpc-1 --enable-dns-hostnames '{"Value":true}'

# 2. A public and a private subnet in one AZ
aws ec2 create-subnet --vpc-id vpc-1 --cidr-block 10.0.0.0/24  --availability-zone us-east-1a
aws ec2 create-subnet --vpc-id vpc-1 --cidr-block 10.0.10.0/24 --availability-zone us-east-1a

# 3. The internet gateway, and a public route table
aws ec2 create-internet-gateway
aws ec2 attach-internet-gateway --internet-gateway-id igw-1 --vpc-id vpc-1
aws ec2 create-route-table --vpc-id vpc-1                                   # rtb-public
aws ec2 create-route --route-table-id rtb-public --destination-cidr-block 0.0.0.0/0 \
  --gateway-id igw-1
aws ec2 associate-route-table --route-table-id rtb-public --subnet-id subnet-public-a

# 4. The NAT gateway in the public subnet, and a private route table
aws ec2 allocate-address --domain vpc                                       # eipalloc-1
aws ec2 create-nat-gateway --subnet-id subnet-public-a --allocation-id eipalloc-1
aws ec2 create-route-table --vpc-id vpc-1                                   # rtb-private-a
aws ec2 create-route --route-table-id rtb-private-a --destination-cidr-block 0.0.0.0/0 \
  --nat-gateway-id nat-a
aws ec2 associate-route-table --route-table-id rtb-private-a --subnet-id subnet-app-a

# 5. A free S3 gateway endpoint on the private route table
aws ec2 create-vpc-endpoint --vpc-id vpc-1 --service-name com.amazonaws.us-east-1.s3 \
  --route-table-ids rtb-private-a

# 6. Security groups that refer to each other
aws ec2 create-security-group --vpc-id vpc-1 --group-name alb --description "load balancer"
aws ec2 create-security-group --vpc-id vpc-1 --group-name app --description "app tasks"
# ...which return sg-alb and sg-app
aws ec2 authorize-security-group-ingress --group-id sg-alb --protocol tcp --port 443  \
  --cidr 0.0.0.0/0
aws ec2 authorize-security-group-ingress --group-id sg-app --protocol tcp --port 8080 \
  --source-group sg-alb
```

The IDs (`vpc-1`, `igw-1`, `rtb-public`, …) stand for the ones each call returns. In practice this is written once in Terraform, CloudFormation or the CDK, rather than run by hand.

## Every call against the emulator

The same build as above, done for real against the local AWS Emulator: every create, update and delete call for the resources on this page, plus calls that show the effects of the updates, and calls that *must* fail because they break a rule AWS enforces. Each exchange is the raw `ec2Query` HTTP: a form-encoded `POST /` with `Action=...`, answered in XML. [Beyond the basics](vpc-advanced.md) does the same for IPv6, interface endpoints, prefix lists, flow logs, DHCP options, Transit Gateway, VPN and Reachability Analyzer.

| Phase | What it shows |
|---|---|
| [Create](#create) | The VPC, subnets, internet gateway, route tables, Elastic IP, NAT gateway (with a waiter until it's `available`), S3 gateway endpoint, security groups and rules, a network ACL and its entries, and peering with a second VPC |
| [Update](#update) | Attributes and tags; `ReplaceRoute` (one route is all that makes a subnet public); making the private route table the *main* one; egress rules; rule descriptions; `ModifySecurityGroupRules`; network ACL entries and associations; the endpoint's route tables |
| [Check the effects](#check-the-effects) | `DescribeVpcAttribute` after the change, and two instances: the public one gets `10.0.0.4` (after the four reserved addresses) and a public IP; the private one only `10.0.10.4` |
| [Rules AWS enforces](#rules-aws-enforces) | Calls that must fail: deleting a VPC, subnet, attached internet gateway, referenced security group or main route table that still has dependencies; a subnet outside the range, overlapping, or smaller than `/28`; a VPC larger than `/16`; and peering two overlapping VPCs, which is created already `failed` |
| [Inspect](#inspect) | The final private route table and the app group's rules |
| [Delete](#delete) | Everything, in dependency order, with waiters for the instances and the NAT gateway |

<!-- BEGIN captured calls: scripts/capture-vpc-docs.py -->
Every request and response below was sent to and returned by AWS Emulator 1.0.629 at `https://127.0.0.1:9297` on 2026-11-28, by [scripts/capture-vpc-docs.py](../../scripts/capture-vpc-docs.py), in this order: 88 calls, each using the ids earlier responses returned. They're signed with SigV4 for `us-east-1` (signing name `ec2`, or `s3` for the bucket); the access key and signatures are replaced with placeholders, and bodies are pretty-printed (on the wire a form body is one `&`-joined line). Steps marked **waiter** polled a `Describe` call every second until the state was reached, as `aws ec2 wait` does; only the last poll is shown. Steps marked **expected error** must fail: they show a rule AWS enforces. See [Calling the emulator](../aws-emulator/ec2.md#calling-the-emulator) to send them yourself.

### Create

#### 1. CreateVpc

The VPC and its address range. EC2 also creates its main route table, default network ACL and default security group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.0.0.0%2F16
&TagSpecification.1.ResourceType=vpc
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-vpc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 946
date: Sat, 28 Nov 2026 16:44:31 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-000000000000000a8</associationId>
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
        <value>docs-vpc</value>
      </item>
    </tagSet>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <vpcId>vpc-000000000000000a7</vpcId>
    <state>pending</state>
    <cidrBlock>10.0.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>18b58309-3b3c-4262-ae40-5e9bcf07ac5f</requestId>
</CreateVpcResponse>
```

#### 2. CreateSubnet

The public subnet. Nothing makes it public yet: that's the route table's job.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 236
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&CidrBlock=10.0.0.0%2F24
&AvailabilityZone=us-east-1a
&TagSpecification.1.ResourceType=subnet
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-public-a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1467
date: Sat, 28 Nov 2026 16:44:31 GMT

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
        <value>docs-public-a</value>
      </item>
    </tagSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-000000000000000af</subnetArn>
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
    <subnetId>subnet-000000000000000af</subnetId>
    <state>available</state>
    <vpcId>vpc-000000000000000a7</vpcId>
    <cidrBlock>10.0.0.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>ad147a5b-a032-4ed7-858d-85d1bc86561e</requestId>
</CreateSubnetResponse>
```

#### 3. CreateSubnet

The private subnet, for application servers.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 234
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&CidrBlock=10.0.10.0%2F24
&AvailabilityZone=us-east-1a
&TagSpecification.1.ResourceType=subnet
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-app-a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1465
date: Sat, 28 Nov 2026 16:44:31 GMT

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
        <value>docs-app-a</value>
      </item>
    </tagSet>
    <subnetArn>arn:aws:ec2:us-east-1:000000000000:subnet/subnet-000000000000000b1</subnetArn>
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
    <subnetId>subnet-000000000000000b1</subnetId>
    <state>available</state>
    <vpcId>vpc-000000000000000a7</vpcId>
    <cidrBlock>10.0.10.0/24</cidrBlock>
    <availableIpAddressCount>251</availableIpAddressCount>
    <availabilityZone>us-east-1a</availabilityZone>
    <defaultForAz>false</defaultForAz>
    <mapPublicIpOnLaunch>false</mapPublicIpOnLaunch>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </subnet>
  <requestId>0fd5678f-b7d1-4b71-9c76-2e94a3568480</requestId>
</CreateSubnetResponse>
```

#### 4. CreateInternetGateway

An internet gateway exists on its own until it's attached to a VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInternetGateway
&Version=2016-11-15
&TagSpecification.1.ResourceType=internet-gateway
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-igw
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 470
date: Sat, 28 Nov 2026 16:44:31 GMT

<CreateInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <internetGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <attachmentSet></attachmentSet>
    <internetGatewayId>igw-000000000000000b3</internetGatewayId>
    <ownerId>000000000000</ownerId>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-igw</value>
      </item>
    </tagSet>
    <association></association>
  </internetGateway>
  <requestId>38d495de-08ae-4591-b750-91cd6ec50a16</requestId>
</CreateInternetGatewayResponse>
```

#### 5. AttachInternetGateway

One internet gateway per VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000b3
&VpcId=vpc-000000000000000a7
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:31 GMT

<AttachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>d9e767af-9aae-432a-b5da-6030a602313f</requestId>
</AttachInternetGatewayResponse>
```

#### 6. CreateRouteTable

A route table for the public subnet. It starts with only the `local` route.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteTable
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&TagSpecification.1.ResourceType=route-table
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-rt-public
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 668
date: Sat, 28 Nov 2026 16:44:31 GMT

<CreateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationSet></associationSet>
    <propagatingVgwSet></propagatingVgwSet>
    <routeTableId>rtb-000000000000000b4</routeTableId>
    <routeSet>
      <item>
        <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
        <gatewayId>local</gatewayId>
        <origin>CreateRouteTable</origin>
        <state>active</state>
      </item>
    </routeSet>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-rt-public</value>
      </item>
    </tagSet>
    <vpcId>vpc-000000000000000a7</vpcId>
    <ownerId>000000000000</ownerId>
  </routeTable>
  <requestId>4af967bd-fb0a-4923-bfda-90258b98ea1e</requestId>
</CreateRouteTableResponse>
```

#### 7. CreateRoute

The route that makes a subnet public: everything that isn't local goes to the internet gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000b4
&DestinationCidrBlock=0.0.0.0%2F0
&GatewayId=igw-000000000000000b3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:31 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>3657f92f-d047-4f18-b9e5-ef90d3be93b2</requestId>
</CreateRouteResponse>
```

#### 8. AssociateRouteTable

Now the subnet is public. The association id is needed to undo it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000b4
&SubnetId=subnet-000000000000000af
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:31 GMT

<AssociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationId>rtbassoc-000000000000000b5</associationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>30060679-9da6-4e24-aaa1-f6ce4fdc4e56</requestId>
</AssociateRouteTableResponse>
```

#### 9. AllocateAddress

An Elastic IP for the NAT gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AllocateAddress
&Version=2016-11-15
&Domain=vpc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 351
date: Sat, 28 Nov 2026 16:44:31 GMT

<AllocateAddressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <allocationId>eipalloc-000000000000000b6</allocationId>
  <publicIpv4Pool>amazon</publicIpv4Pool>
  <networkBorderGroup>us-east-1</networkBorderGroup>
  <domain>vpc</domain>
  <publicIp>54.0.0.2</publicIp>
  <requestId>73d50a5c-40b4-4de5-98cc-74875e710c1d</requestId>
</AllocateAddressResponse>
```

#### 10. CreateNatGateway

The NAT gateway goes in the *public* subnet, with the Elastic IP. It starts as `pending`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164431Z
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNatGateway
&Version=2016-11-15
&SubnetId=subnet-000000000000000af
&AllocationId=eipalloc-000000000000000b6
&TagSpecification.1.ResourceType=natgateway
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-nat-a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1081
date: Sat, 28 Nov 2026 16:44:31 GMT

<CreateNatGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <natGateway xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <createTime>2026-11-28T16:44:31.890374Z</createTime>
    <natGatewayAddressSet>
      <item>
        <allocationId>eipalloc-000000000000000b6</allocationId>
        <networkInterfaceId>eni-000000000000000b7</networkInterfaceId>
        <privateIp>10.0.0.4</privateIp>
        <publicIp>54.0.0.2</publicIp>
        <associationId>eipassoc-000000000000000b9</associationId>
        <isPrimary>true</isPrimary>
        <status>associating</status>
        <availabilityZone>us-east-1a</availabilityZone>
        <availabilityZoneId>use1-az1</availabilityZoneId>
      </item>
    </natGatewayAddressSet>
    <natGatewayId>nat-000000000000000b8</natGatewayId>
    <state>pending</state>
    <subnetId>subnet-000000000000000af</subnetId>
    <vpcId>vpc-000000000000000a7</vpcId>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-nat-a</value>
      </item>
    </tagSet>
    <connectivityType>public</connectivityType>
    <availabilityMode>zonal</availabilityMode>
    <attachedApplianceSet></attachedApplianceSet>
  </natGateway>
  <requestId>89154818-0741-465b-a71a-443a21bc60a4</requestId>
</CreateNatGatewayResponse>
```

#### 11. DescribeNatGateways

(**waiter**, 1 s) A waiter, as `aws ec2 wait nat-gateway-available` does: poll until the state is `available`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNatGateways
&Version=2016-11-15
&NatGatewayId.1=nat-000000000000000b8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1106
date: Sat, 28 Nov 2026 16:44:32 GMT

<DescribeNatGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <natGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <createTime>2026-11-28T16:44:31.890374Z</createTime>
      <natGatewayAddressSet>
        <item>
          <allocationId>eipalloc-000000000000000b6</allocationId>
          <networkInterfaceId>eni-000000000000000b7</networkInterfaceId>
          <privateIp>10.0.0.4</privateIp>
          <publicIp>54.0.0.2</publicIp>
          <associationId>eipassoc-000000000000000b9</associationId>
          <isPrimary>true</isPrimary>
          <status>succeeded</status>
          <availabilityZone>us-east-1a</availabilityZone>
          <availabilityZoneId>use1-az1</availabilityZoneId>
        </item>
      </natGatewayAddressSet>
      <natGatewayId>nat-000000000000000b8</natGatewayId>
      <state>available</state>
      <subnetId>subnet-000000000000000af</subnetId>
      <vpcId>vpc-000000000000000a7</vpcId>
      <tagSet>
        <item>
          <key>Name</key>
          <value>docs-nat-a</value>
        </item>
      </tagSet>
      <connectivityType>public</connectivityType>
      <availabilityMode>zonal</availabilityMode>
      <attachedApplianceSet></attachedApplianceSet>
    </item>
  </natGatewaySet>
  <requestId>c64f5c1c-1e04-4068-9295-0a597a14e962</requestId>
</DescribeNatGatewaysResponse>
```

#### 12. CreateRouteTable

A route table for the private subnet.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 197
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRouteTable
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&TagSpecification.1.ResourceType=route-table
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-rt-private-a
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 671
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTable xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationSet></associationSet>
    <propagatingVgwSet></propagatingVgwSet>
    <routeTableId>rtb-000000000000000ba</routeTableId>
    <routeSet>
      <item>
        <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
        <gatewayId>local</gatewayId>
        <origin>CreateRouteTable</origin>
        <state>active</state>
      </item>
    </routeSet>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-rt-private-a</value>
      </item>
    </tagSet>
    <vpcId>vpc-000000000000000a7</vpcId>
    <ownerId>000000000000</ownerId>
  </routeTable>
  <requestId>0e564fb2-9771-45c3-814d-c5248b273276</requestId>
</CreateRouteTableResponse>
```

#### 13. CreateRoute

The private subnet's internet traffic goes to the NAT gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=0.0.0.0%2F0
&NatGatewayId=nat-000000000000000b8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>cdb7dc22-6011-4594-b518-bf781d0e3240</requestId>
</CreateRouteResponse>
```

#### 14. AssociateRouteTable

The private subnet uses it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&SubnetId=subnet-000000000000000b1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:32 GMT

<AssociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationId>rtbassoc-000000000000000bb</associationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>45e77130-52b8-45c1-b1e1-62b4421144d3</requestId>
</AssociateRouteTableResponse>
```

#### 15. CreateVpcEndpoint

A gateway endpoint for S3: it adds a route for S3's prefix list to the private route table.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcEndpoint
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&ServiceName=com.amazonaws.us-east-1.s3
&VpcEndpointType=Gateway
&RouteTableId.1=rtb-000000000000000ba
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1230
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateVpcEndpointResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcEndpoint xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <vpcEndpointId>vpce-000000000000000bc</vpcEndpointId>
    <vpcEndpointType>Gateway</vpcEndpointType>
    <vpcId>vpc-000000000000000a7</vpcId>
    <serviceName>com.amazonaws.us-east-1.s3</serviceName>
    <state>available</state>
    <policyDocument>{&quot;Version&quot;:&quot;2008-10-17&quot;,&quot;Statement&quot;:[{&quot;Effect&quot;:&quot;Allow&quot;,&quot;Principal&quot;:&quot;*&quot;,&quot;Action&quot;:&quot;*&quot;,&quot;Resource&quot;:&quot;*&quot;}]}</policyDocument>
    <routeTableIdSet>
      <item>rtb-000000000000000ba</item>
    </routeTableIdSet>
    <subnetIdSet></subnetIdSet>
    <groupSet></groupSet>
    <ipAddressType>ipv4</ipAddressType>
    <dnsOptions>
      <dnsRecordIpType>service-defined</dnsRecordIpType>
    </dnsOptions>
    <privateDnsEnabled>false</privateDnsEnabled>
    <requesterManaged>false</requesterManaged>
    <networkInterfaceIdSet></networkInterfaceIdSet>
    <dnsEntrySet></dnsEntrySet>
    <creationTimestamp>2026-11-28T16:44:32.936456Z</creationTimestamp>
    <tagSet></tagSet>
    <ownerId>000000000000</ownerId>
    <serviceRegion>us-east-1</serviceRegion>
  </vpcEndpoint>
  <requestId>fd4306df-7cc2-41f2-8928-2be437f92a61</requestId>
</CreateVpcEndpointResponse>
```

#### 16. CreateSecurityGroup

The load balancer's security group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&GroupName=docs-alb
&GroupDescription=load%20balancer
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-000000000000000bd</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-000000000000000bd</securityGroupArn>
  <return>true</return>
  <requestId>b2158d46-cb5a-441c-b74c-f583562db0cd</requestId>
</CreateSecurityGroupResponse>
```

#### 17. CreateSecurityGroup

The application's security group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSecurityGroup
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&GroupName=docs-app
&GroupDescription=app%20tasks
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 333
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <groupId>sg-000000000000000bf</groupId>
  <securityGroupArn>arn:aws:ec2:us-east-1:000000000000:security-group/sg-000000000000000bf</securityGroupArn>
  <return>true</return>
  <requestId>0dd385b4-1163-48fe-8c79-2d2fb6946336</requestId>
</CreateSecurityGroupResponse>
```

#### 18. AuthorizeSecurityGroupIngress

HTTPS from anywhere to the load balancer.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 280
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-000000000000000bd
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=443
&IpPermissions.1.ToPort=443
&IpPermissions.1.IpRanges.1.CidrIp=0.0.0.0%2F0
&IpPermissions.1.IpRanges.1.Description=HTTPS%20from%20anywhere
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 769
date: Sat, 28 Nov 2026 16:44:32 GMT

<AuthorizeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000c1</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>443</fromPort>
      <toPort>443</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
      <description>HTTPS from anywhere</description>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000c1</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>dc3c288b-f56b-494a-9e9a-71e9c0161c80</requestId>
</AuthorizeSecurityGroupIngressResponse>
```

#### 19. AuthorizeSecurityGroupIngress

Port 8080 on the app, from members of the load balancer's group: a rule that names a group, not addresses.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 293
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-000000000000000bf
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=8080
&IpPermissions.1.ToPort=8080
&IpPermissions.1.Groups.1.GroupId=sg-000000000000000bd
&IpPermissions.1.Groups.1.Description=from%20the%20load%20balancer
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 855
date: Sat, 28 Nov 2026 16:44:32 GMT

<AuthorizeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000c2</securityGroupRuleId>
      <groupId>sg-000000000000000bf</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8080</fromPort>
      <toPort>8080</toPort>
      <referencedGroupInfo>
        <groupId>sg-000000000000000bd</groupId>
        <userId>000000000000</userId>
      </referencedGroupInfo>
      <description>from the load balancer</description>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000c2</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>8a022c16-c28f-4755-893d-e68e6cd27c22</requestId>
</AuthorizeSecurityGroupIngressResponse>
```

#### 20. CreateNetworkAcl

A custom network ACL. Until it has entries, it denies everything.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkAcl
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&TagSpecification.1.ResourceType=network-acl
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-acl-public
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 904
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateNetworkAclResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkAcl xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <associationSet></associationSet>
    <entrySet>
      <item>
        <cidrBlock>0.0.0.0/0</cidrBlock>
        <egress>true</egress>
        <icmpTypeCode></icmpTypeCode>
        <portRange></portRange>
        <protocol>-1</protocol>
        <ruleAction>deny</ruleAction>
        <ruleNumber>32767</ruleNumber>
      </item>
      <item>
        <cidrBlock>0.0.0.0/0</cidrBlock>
        <egress>false</egress>
        <icmpTypeCode></icmpTypeCode>
        <portRange></portRange>
        <protocol>-1</protocol>
        <ruleAction>deny</ruleAction>
        <ruleNumber>32767</ruleNumber>
      </item>
    </entrySet>
    <default>false</default>
    <networkAclId>acl-000000000000000c3</networkAclId>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-acl-public</value>
      </item>
    </tagSet>
    <vpcId>vpc-000000000000000a7</vpcId>
    <ownerId>000000000000</ownerId>
  </networkAcl>
  <requestId>dc4a91d5-6ef4-4097-b39f-a474c6ea4275</requestId>
</CreateNetworkAclResponse>
```

#### 21. CreateNetworkAclEntry

Inbound rule 100: allow HTTPS. Protocol 6 is TCP.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 196
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=acl-000000000000000c3
&RuleNumber=100
&Protocol=6
&RuleAction=allow
&Egress=false
&CidrBlock=0.0.0.0%2F0
&PortRange.From=443
&PortRange.To=443
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateNetworkAclEntryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>3f48bbe5-a82c-4d9f-9eb9-b6e6045e0526</requestId>
</CreateNetworkAclEntryResponse>
```

#### 22. CreateNetworkAclEntry

Outbound rule 100: the replies, to the clients' ephemeral ports. A network ACL is stateless, so it needs this.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=acl-000000000000000c3
&RuleNumber=100
&Protocol=6
&RuleAction=allow
&Egress=true
&CidrBlock=0.0.0.0%2F0
&PortRange.From=1024
&PortRange.To=65535
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateNetworkAclEntryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e5f3b72b-8987-4d31-ab53-ad246c5168b4</requestId>
</CreateNetworkAclEntryResponse>
```

#### 23. CreateVpc

A second VPC, with a range that doesn't overlap, to peer with.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.1.0.0%2F16
&TagSpecification.1.ResourceType=vpc
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-vpc-peer
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 951
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-000000000000000c5</associationId>
        <cidrBlock>10.1.0.0/16</cidrBlock>
        <cidrBlockState>
          <state>associated</state>
        </cidrBlockState>
      </item>
    </cidrBlockAssociationSet>
    <isDefault>false</isDefault>
    <tagSet>
      <item>
        <key>Name</key>
        <value>docs-vpc-peer</value>
      </item>
    </tagSet>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <vpcId>vpc-000000000000000c4</vpcId>
    <state>pending</state>
    <cidrBlock>10.1.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>135d8068-6f0e-4063-91c5-42245fa2eaf4</requestId>
</CreateVpcResponse>
```

#### 24. CreateVpcPeeringConnection

Asks to peer the two VPCs. It stays `pending-acceptance` until the other side accepts.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcPeeringConnection
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&PeerVpcId=vpc-000000000000000c4
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 889
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateVpcPeeringConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcPeeringConnection xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <accepterVpcInfo>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000c4</vpcId>
      <region>us-east-1</region>
    </accepterVpcInfo>
    <expirationTime>2026-12-05T16:44:32.985072Z</expirationTime>
    <requesterVpcInfo>
      <cidrBlock>10.0.0.0/16</cidrBlock>
      <cidrBlockSet>
        <item>
          <cidrBlock>10.0.0.0/16</cidrBlock>
        </item>
      </cidrBlockSet>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000a7</vpcId>
      <region>us-east-1</region>
    </requesterVpcInfo>
    <status>
      <code>initiating-request</code>
      <message>Initiating Request to 000000000000</message>
    </status>
    <tagSet></tagSet>
    <vpcPeeringConnectionId>pcx-000000000000000cc</vpcPeeringConnectionId>
  </vpcPeeringConnection>
  <requestId>723954d5-5081-423a-9940-dee12e36cfa9</requestId>
</CreateVpcPeeringConnectionResponse>
```

#### 25. AcceptVpcPeeringConnection

The peer VPC's owner (here the same account) accepts.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptVpcPeeringConnection
&Version=2016-11-15
&VpcPeeringConnectionId=pcx-000000000000000cc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 899
date: Sat, 28 Nov 2026 16:44:32 GMT

<AcceptVpcPeeringConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcPeeringConnection xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <accepterVpcInfo>
      <cidrBlock>10.1.0.0/16</cidrBlock>
      <cidrBlockSet>
        <item>
          <cidrBlock>10.1.0.0/16</cidrBlock>
        </item>
      </cidrBlockSet>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000c4</vpcId>
      <region>us-east-1</region>
    </accepterVpcInfo>
    <requesterVpcInfo>
      <cidrBlock>10.0.0.0/16</cidrBlock>
      <cidrBlockSet>
        <item>
          <cidrBlock>10.0.0.0/16</cidrBlock>
        </item>
      </cidrBlockSet>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000a7</vpcId>
      <region>us-east-1</region>
    </requesterVpcInfo>
    <status>
      <code>active</code>
      <message>Active</message>
    </status>
    <tagSet></tagSet>
    <vpcPeeringConnectionId>pcx-000000000000000cc</vpcPeeringConnectionId>
  </vpcPeeringConnection>
  <requestId>f6852a11-701b-4945-991e-f05d53ce58de</requestId>
</AcceptVpcPeeringConnectionResponse>
```

#### 26. CreateRoute

Traffic for the other VPC's range goes over the peering connection. (The other VPC needs the reverse route.)

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=10.1.0.0%2F16
&VpcPeeringConnectionId=pcx-000000000000000cc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:32 GMT

<CreateRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c4c48a28-3473-47bc-9cef-9a956ed3553a</requestId>
</CreateRouteResponse>
```

### Update

#### 27. ModifyVpcAttribute

Turns on DNS hostnames for instances. One attribute per call.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164432Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcAttribute
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&EnableDnsHostnames.Value=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 185
date: Sat, 28 Nov 2026 16:44:32 GMT

<ModifyVpcAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>a0427546-54cb-44b2-bf32-ee473f1e06ac</requestId>
</ModifyVpcAttributeResponse>
```

#### 28. ModifySubnetAttribute

Instances launched in the public subnet get a public IPv4 address automatically.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySubnetAttribute
&Version=2016-11-15
&SubnetId=subnet-000000000000000af
&MapPublicIpOnLaunch.Value=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:33 GMT

<ModifySubnetAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e601a7f2-1ff6-4495-a0ba-6287dda852f2</requestId>
</ModifySubnetAttributeResponse>
```

#### 29. CreateTags

Tags are how most resources are renamed or labelled after creation.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTags
&Version=2016-11-15
&ResourceId.1=subnet-000000000000000b1
&Tag.1.Key=Tier
&Tag.1.Value=app
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 169
date: Sat, 28 Nov 2026 16:44:33 GMT

<CreateTagsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>425277db-513d-4b9c-8f8a-8de556dccb37</requestId>
</CreateTagsResponse>
```

#### 30. ReplaceRoute

Changes a route's target in place. Pointing the private subnet's default route at the internet gateway would make it public: that single route is the whole difference.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=0.0.0.0%2F0
&GatewayId=igw-000000000000000b3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:33 GMT

<ReplaceRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>bc9ad114-1e49-44b3-a642-0eee3fd66a98</requestId>
</ReplaceRouteResponse>
```

#### 31. ReplaceRoute

And back to the NAT gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=0.0.0.0%2F0
&NatGatewayId=nat-000000000000000b8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:33 GMT

<ReplaceRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>3d846d9e-d336-4035-82c5-4a0240d36133</requestId>
</ReplaceRouteResponse>
```

#### 32. DescribeRouteTables

Finds the main route table and its association id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteTables
&Version=2016-11-15
&Filter.1.Name=vpc-id
&Filter.1.Value.1=vpc-000000000000000a7
&Filter.2.Name=association.main
&Filter.2.Value.1=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 855
date: Sat, 28 Nov 2026 16:44:33 GMT

<DescribeRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTableSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <associationSet>
        <item>
          <main>true</main>
          <routeTableAssociationId>rtbassoc-000000000000000ab</routeTableAssociationId>
          <routeTableId>rtb-000000000000000aa</routeTableId>
          <associationState>
            <state>associated</state>
          </associationState>
        </item>
      </associationSet>
      <propagatingVgwSet></propagatingVgwSet>
      <routeTableId>rtb-000000000000000aa</routeTableId>
      <routeSet>
        <item>
          <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
          <gatewayId>local</gatewayId>
          <origin>CreateRouteTable</origin>
          <state>active</state>
        </item>
      </routeSet>
      <tagSet></tagSet>
      <vpcId>vpc-000000000000000a7</vpcId>
      <ownerId>000000000000</ownerId>
    </item>
  </routeTableSet>
  <requestId>78dfc142-419b-4ed0-944d-7c8ed742f8e5</requestId>
</DescribeRouteTablesResponse>
```

#### 33. ReplaceRouteTableAssociation

Makes the private route table the VPC's *main* table, so a subnet created later without an association is private, not accidentally public. A common hardening step.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRouteTableAssociation
&Version=2016-11-15
&AssociationId=rtbassoc-000000000000000ab
&RouteTableId=rtb-000000000000000ba
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 357
date: Sat, 28 Nov 2026 16:44:33 GMT

<ReplaceRouteTableAssociationResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <newAssociationId>rtbassoc-000000000000000cd</newAssociationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>c0492a8c-303f-4886-a4ac-b05f62d53395</requestId>
</ReplaceRouteTableAssociationResponse>
```

#### 34. AuthorizeSecurityGroupEgress

Outbound from the load balancer, only to the app group, on 8443.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 226
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeSecurityGroupEgress
&Version=2016-11-15
&GroupId=sg-000000000000000bd
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=8443
&IpPermissions.1.ToPort=8443
&IpPermissions.1.Groups.1.GroupId=sg-000000000000000bf
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 803
date: Sat, 28 Nov 2026 16:44:33 GMT

<AuthorizeSecurityGroupEgressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000ce</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>true</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8443</fromPort>
      <toPort>8443</toPort>
      <referencedGroupInfo>
        <groupId>sg-000000000000000bf</groupId>
        <userId>000000000000</userId>
      </referencedGroupInfo>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000ce</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>6c654ccf-0df4-44cd-bee2-98a0069f8255</requestId>
</AuthorizeSecurityGroupEgressResponse>
```

#### 35. DescribeSecurityGroupRules

Finds the rule ids: the default allow-all egress rule, and the one just added.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroupRules
&Version=2016-11-15
&Filter.1.Name=group-id
&Filter.1.Value.1=sg-000000000000000bd
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1666
date: Sat, 28 Nov 2026 16:44:33 GMT

<DescribeSecurityGroupRulesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000be</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>true</isEgress>
      <ipProtocol>-1</ipProtocol>
      <fromPort>-1</fromPort>
      <toPort>-1</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000be</securityGroupRuleArn>
    </item>
    <item>
      <securityGroupRuleId>sgr-000000000000000c1</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>443</fromPort>
      <toPort>443</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
      <description>HTTPS from anywhere</description>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000c1</securityGroupRuleArn>
    </item>
    <item>
      <securityGroupRuleId>sgr-000000000000000ce</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>true</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8443</fromPort>
      <toPort>8443</toPort>
      <referencedGroupInfo>
        <groupId>sg-000000000000000bf</groupId>
        <userId>000000000000</userId>
      </referencedGroupInfo>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000ce</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>8ca2521a-1cae-4065-a753-8ec59a606514</requestId>
</DescribeSecurityGroupRulesResponse>
```

#### 36. RevokeSecurityGroupEgress

Removes the default allow-all outbound rule, so the load balancer can only reach the app.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupEgress
&Version=2016-11-15
&GroupId=sg-000000000000000bd
&SecurityGroupRuleId.1=sgr-000000000000000be
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 546
date: Sat, 28 Nov 2026 16:44:33 GMT

<RevokeSecurityGroupEgressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <revokedSecurityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000be</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <isEgress>true</isEgress>
      <ipProtocol>-1</ipProtocol>
      <fromPort>-1</fromPort>
      <toPort>-1</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
    </item>
  </revokedSecurityGroupRuleSet>
  <requestId>fb94acb3-3515-43a7-867e-25bcdf1832fd</requestId>
</RevokeSecurityGroupEgressResponse>
```

#### 37. UpdateSecurityGroupRuleDescriptionsIngress

Only a rule's description can change in place this way; the rule is identified by its protocol, ports and source.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 299
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSecurityGroupRuleDescriptionsIngress
&Version=2016-11-15
&GroupId=sg-000000000000000bd
&IpPermissions.1.IpProtocol=tcp
&IpPermissions.1.FromPort=443
&IpPermissions.1.ToPort=443
&IpPermissions.1.IpRanges.1.CidrIp=0.0.0.0%2F0
&IpPermissions.1.IpRanges.1.Description=HTTPS%20from%20the%20internet
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 233
date: Sat, 28 Nov 2026 16:44:33 GMT

<UpdateSecurityGroupRuleDescriptionsIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>7612c0bc-8a4a-4e39-b283-c747718e5e89</requestId>
</UpdateSecurityGroupRuleDescriptionsIngressResponse>
```

#### 38. ModifySecurityGroupRules

Changes a whole rule, by its rule id: from port 8080 to 8443.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 458
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifySecurityGroupRules
&Version=2016-11-15
&GroupId=sg-000000000000000bf
&SecurityGroupRule.1.SecurityGroupRuleId=sgr-000000000000000c2
&SecurityGroupRule.1.SecurityGroupRule.IpProtocol=tcp
&SecurityGroupRule.1.SecurityGroupRule.FromPort=8443
&SecurityGroupRule.1.SecurityGroupRule.ToPort=8443
&SecurityGroupRule.1.SecurityGroupRule.ReferencedGroupId=sg-000000000000000bd
&SecurityGroupRule.1.SecurityGroupRule.Description=TLS%20from%20the%20load%20balancer
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 197
date: Sat, 28 Nov 2026 16:44:33 GMT

<ModifySecurityGroupRulesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>a30cb1bf-3781-4ea4-8899-c317886fcc54</requestId>
</ModifySecurityGroupRulesResponse>
```

#### 39. ReplaceNetworkAclEntry

Changes inbound rule 100 in place: HTTPS only from 203.0.113.0/24.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 202
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=acl-000000000000000c3
&RuleNumber=100
&Protocol=6
&RuleAction=allow
&Egress=false
&CidrBlock=203.0.113.0%2F24
&PortRange.From=443
&PortRange.To=443
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Sat, 28 Nov 2026 16:44:33 GMT

<ReplaceNetworkAclEntryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>6c3affee-54a4-49c4-92f6-3ad138b09a2e</requestId>
</ReplaceNetworkAclEntryResponse>
```

#### 40. DescribeNetworkAcls

Every subnet is associated with a network ACL, the default one until you change it. This finds the association id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNetworkAcls
&Version=2016-11-15
&Filter.1.Name=association.subnet-id
&Filter.1.Value.1=subnet-000000000000000af
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1431
date: Sat, 28 Nov 2026 16:44:33 GMT

<DescribeNetworkAclsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <networkAclSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <associationSet>
        <item>
          <networkAclAssociationId>aclassoc-000000000000000b0</networkAclAssociationId>
          <networkAclId>acl-000000000000000a9</networkAclId>
          <subnetId>subnet-000000000000000af</subnetId>
        </item>
        <item>
          <networkAclAssociationId>aclassoc-000000000000000b2</networkAclAssociationId>
          <networkAclId>acl-000000000000000a9</networkAclId>
          <subnetId>subnet-000000000000000b1</subnetId>
        </item>
      </associationSet>
      <entrySet>
        <item>
          <cidrBlock>0.0.0.0/0</cidrBlock>
          <egress>true</egress>
          <protocol>-1</protocol>
          <ruleAction>allow</ruleAction>
          <ruleNumber>100</ruleNumber>
        </item>
        <item>
          <cidrBlock>0.0.0.0/0</cidrBlock>
          <egress>true</egress>
          <protocol>-1</protocol>
          <ruleAction>deny</ruleAction>
          <ruleNumber>32767</ruleNumber>
        </item>
        <item>
          <cidrBlock>0.0.0.0/0</cidrBlock>
          <egress>false</egress>
          <protocol>-1</protocol>
          <ruleAction>allow</ruleAction>
          <ruleNumber>100</ruleNumber>
        </item>
        <item>
          <cidrBlock>0.0.0.0/0</cidrBlock>
          <egress>false</egress>
          <protocol>-1</protocol>
          <ruleAction>deny</ruleAction>
          <ruleNumber>32767</ruleNumber>
        </item>
      </entrySet>
      <default>true</default>
      <networkAclId>acl-000000000000000a9</networkAclId>
      <tagSet></tagSet>
      <vpcId>vpc-000000000000000a7</vpcId>
      <ownerId>000000000000</ownerId>
    </item>
  </networkAclSet>
  <requestId>acf70b03-b474-462b-aa37-369d038d9749</requestId>
</DescribeNetworkAclsResponse>
```

#### 41. ReplaceNetworkAclAssociation

Moves the public subnet from the default network ACL to the custom one. The answer is a new association id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceNetworkAclAssociation
&Version=2016-11-15
&AssociationId=aclassoc-000000000000000b0
&NetworkAclId=acl-000000000000000c3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 247
date: Sat, 28 Nov 2026 16:44:33 GMT

<ReplaceNetworkAclAssociationResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <newAssociationId>aclassoc-000000000000000cf</newAssociationId>
  <requestId>6f67fe0c-3edc-4463-9bfc-3af4b0603c0a</requestId>
</ReplaceNetworkAclAssociationResponse>
```

#### 42. ModifyVpcEndpoint

Adds the S3 route to the public route table too.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyVpcEndpoint
&Version=2016-11-15
&VpcEndpointId=vpce-000000000000000bc
&AddRouteTableId.1=rtb-000000000000000b4
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 183
date: Sat, 28 Nov 2026 16:44:33 GMT

<ModifyVpcEndpointResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>1732453e-1748-4fe6-8717-ac633b51aee7</requestId>
</ModifyVpcEndpointResponse>
```

### Check the effects

#### 43. DescribeVpcAttribute

`ModifyVpcAttribute` answered `true`; this shows the attribute really changed.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeVpcAttribute
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&Attribute=enableDnsHostnames
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 312
date: Sat, 28 Nov 2026 16:44:33 GMT

<DescribeVpcAttributeResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <enableDnsHostnames xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <value>true</value>
  </enableDnsHostnames>
  <vpcId>vpc-000000000000000a7</vpcId>
  <requestId>3d11a1a9-1c69-47ac-8ffe-f8fb0572e639</requestId>
</DescribeVpcAttributeResponse>
```

#### 44. RunInstances

An instance in the public subnet. Look at its addresses: the private IP is `10.0.0.4`, the first one after the four addresses AWS reserves at the start of every subnet; and because of `MapPublicIpOnLaunch` it also has a public `ipAddress`, with a public DNS name.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 264
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
&MinCount=1
&MaxCount=1
&SubnetId=subnet-000000000000000af
&TagSpecification.1.ResourceType=instance
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-public
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 5147
date: Sat, 28 Nov 2026 16:44:33 GMT

<RunInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationId>r-00000000000000001</reservationId>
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
          <association>
            <ipOwnerId>amazon</ipOwnerId>
            <publicDnsName>ec2-54-0-0-3.compute-1.amazonaws.com</publicDnsName>
            <publicIp>54.0.0.3</publicIp>
          </association>
          <attachment>
            <attachTime>2026-11-28T16:44:33.068941Z</attachTime>
            <attachmentId>eni-attach-000000000000000d1</attachmentId>
            <deleteOnTermination>true</deleteOnTermination>
            <deviceIndex>0</deviceIndex>
            <status>attaching</status>
            <networkCardIndex>0</networkCardIndex>
          </attachment>
          <description></description>
          <groupSet>
            <item>
              <groupId>sg-000000000000000ac</groupId>
              <groupName>default</groupName>
            </item>
          </groupSet>
          <ipv6AddressesSet></ipv6AddressesSet>
          <macAddress>02:00:00:00:00:d2</macAddress>
          <networkInterfaceId>eni-000000000000000d2</networkInterfaceId>
          <ownerId>000000000000</ownerId>
          <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
          <privateIpAddress>10.0.0.5</privateIpAddress>
          <privateIpAddressesSet>
            <item>
              <association>
                <ipOwnerId>amazon</ipOwnerId>
                <publicDnsName>ec2-54-0-0-3.compute-1.amazonaws.com</publicDnsName>
                <publicIp>54.0.0.3</publicIp>
              </association>
              <primary>true</primary>
              <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
              <privateIpAddress>10.0.0.5</privateIpAddress>
            </item>
          </privateIpAddressesSet>
          <sourceDestCheck>true</sourceDestCheck>
          <status>in-use</status>
          <subnetId>subnet-000000000000000af</subnetId>
          <vpcId>vpc-000000000000000a7</vpcId>
          <interfaceType>interface</interfaceType>
          <ipv4PrefixSet></ipv4PrefixSet>
          <ipv6PrefixSet></ipv6PrefixSet>
          <operator>
… (107 more lines)
```

#### 45. RunInstances

An instance in the private subnet, in the app group: a private IP (`10.0.10.4`) and no public address at all.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164433Z
Content-Length: 300
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RunInstances
&Version=2016-11-15
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
&MinCount=1
&MaxCount=1
&SubnetId=subnet-000000000000000b1
&SecurityGroupId.1=sg-000000000000000bf
&TagSpecification.1.ResourceType=instance
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-app
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 4388
date: Sat, 28 Nov 2026 16:44:33 GMT

<RunInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationId>r-00000000000000002</reservationId>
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
            <attachTime>2026-11-28T16:44:33.073753Z</attachTime>
            <attachmentId>eni-attach-000000000000000d4</attachmentId>
            <deleteOnTermination>true</deleteOnTermination>
            <deviceIndex>0</deviceIndex>
            <status>attaching</status>
            <networkCardIndex>0</networkCardIndex>
          </attachment>
          <description></description>
          <groupSet>
            <item>
              <groupId>sg-000000000000000bf</groupId>
              <groupName>docs-app</groupName>
            </item>
          </groupSet>
          <ipv6AddressesSet></ipv6AddressesSet>
          <macAddress>02:00:00:00:00:d5</macAddress>
          <networkInterfaceId>eni-000000000000000d5</networkInterfaceId>
          <ownerId>000000000000</ownerId>
          <privateDnsName>ip-10-0-10-4.ec2.internal</privateDnsName>
          <privateIpAddress>10.0.10.4</privateIpAddress>
          <privateIpAddressesSet>
            <item>
              <primary>true</primary>
              <privateDnsName>ip-10-0-10-4.ec2.internal</privateDnsName>
              <privateIpAddress>10.0.10.4</privateIpAddress>
            </item>
          </privateIpAddressesSet>
          <sourceDestCheck>true</sourceDestCheck>
          <status>in-use</status>
          <subnetId>subnet-000000000000000b1</subnetId>
          <vpcId>vpc-000000000000000a7</vpcId>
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
… (88 more lines)
```

#### 46. DescribeInstances

(**waiter**, 1 s) A waiter for both instances to be `running`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea31d8b466210
&InstanceId.2=i-0319ea3deb21a157d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 9936
date: Sat, 28 Nov 2026 16:44:34 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-00000000000000001</reservationId>
      <ownerId>000000000000</ownerId>
      <groupSet></groupSet>
      <instancesSet>
        <item>
          <architecture>x86_64</architecture>
          <blockDeviceMapping>
            <item>
              <deviceName>/dev/xvda</deviceName>
              <ebs>
                <attachTime>2026-11-28T16:44:33.068903Z</attachTime>
                <deleteOnTermination>true</deleteOnTermination>
                <status>attached</status>
                <volumeId>vol-000000000000000d0</volumeId>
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
              <association>
                <ipOwnerId>amazon</ipOwnerId>
                <publicDnsName>ec2-54-0-0-3.compute-1.amazonaws.com</publicDnsName>
                <publicIp>54.0.0.3</publicIp>
              </association>
              <attachment>
                <attachTime>2026-11-28T16:44:33.068941Z</attachTime>
                <attachmentId>eni-attach-000000000000000d1</attachmentId>
                <deleteOnTermination>true</deleteOnTermination>
                <deviceIndex>0</deviceIndex>
                <status>attached</status>
                <networkCardIndex>0</networkCardIndex>
              </attachment>
              <description></description>
              <groupSet>
                <item>
                  <groupId>sg-000000000000000ac</groupId>
                  <groupName>default</groupName>
                </item>
              </groupSet>
              <ipv6AddressesSet></ipv6AddressesSet>
              <macAddress>02:00:00:00:00:d2</macAddress>
              <networkInterfaceId>eni-000000000000000d2</networkInterfaceId>
              <ownerId>000000000000</ownerId>
              <privateDnsName>ip-10-0-0-5.ec2.internal</privateDnsName>
              <privateIpAddress>10.0.0.5</privateIpAddress>
              <privateIpAddressesSet>
                <item>
                  <association>
… (280 more lines)
```

### Rules AWS enforces

#### 47. DeleteVpc

(**expected error** `DependencyViolation`) A VPC with anything in it can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 292
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>The vpc &apos;vpc-000000000000000a7&apos; has dependencies and cannot be deleted.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000001</RequestID>
</Response>
```

#### 48. DeleteInternetGateway

(**expected error** `DependencyViolation`) An internet gateway that's still attached can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000b3
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 304
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>The internetGateway &apos;igw-000000000000000b3&apos; has dependencies and cannot be deleted.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000002</RequestID>
</Response>
```

#### 49. DeleteSecurityGroup

(**expected error** `DependencyViolation`) A security group that another group's rule refers to can't be deleted (the app group's ingress rule names it).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-000000000000000bd
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 263
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>resource sg-000000000000000bd has a dependent object</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000003</RequestID>
</Response>
```

#### 50. DeleteSubnet

(**expected error** `DependencyViolation`) A subnet with a running instance in it can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-000000000000000b1
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 298
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>The subnet &apos;subnet-000000000000000b1&apos; has dependencies and cannot be deleted.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000004</RequestID>
</Response>
```

#### 51. DeleteRouteTable

(**expected error** `DependencyViolation`) The main route table can't be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 299
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>DependencyViolation</Code>
      <Message>The routeTable &apos;rtb-000000000000000ba&apos; has dependencies and cannot be deleted.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000005</RequestID>
</Response>
```

#### 52. CreateSubnet

(**expected error** `InvalidSubnet.Range`) A subnet must be inside the VPC's range.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&CidrBlock=192.168.0.0%2F24
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 258
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnet.Range</Code>
      <Message>The CIDR &apos;192.168.0.0/24&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000006</RequestID>
</Response>
```

#### 53. CreateSubnet

(**expected error** `InvalidSubnet.Conflict`) Subnets can't overlap.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&CidrBlock=10.0.0.0%2F24
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 276
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnet.Conflict</Code>
      <Message>The CIDR &apos;10.0.0.0/24&apos; conflicts with another subnet</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000007</RequestID>
</Response>
```

#### 54. CreateSubnet

(**expected error** `InvalidSubnet.Range`) The smallest subnet is a `/28`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSubnet
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&CidrBlock=10.0.30.0%2F29
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 256
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidSubnet.Range</Code>
      <Message>The CIDR &apos;10.0.30.0/29&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000008</RequestID>
</Response>
```

#### 55. CreateVpc

(**expected error** `InvalidVpc.Range`) The largest VPC range is a `/16`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.0.0.0%2F8
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml;charset=UTF-8
content-length: 251
date: Sat, 28 Nov 2026 16:44:34 GMT

<Response xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <Errors>
    <Error>
      <Code>InvalidVpc.Range</Code>
      <Message>The CIDR &apos;10.0.0.0/8&apos; is invalid.</Message>
    </Error>
  </Errors>
  <RequestID>00000000-0000-0000-0000-000000000009</RequestID>
</Response>
```

#### 56. CreateVpc

Two VPCs *can* have the same range: they just can't be connected. This one overlaps the first.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpc
&Version=2016-11-15
&CidrBlock=10.0.0.0%2F16
&TagSpecification.1.ResourceType=vpc
&TagSpecification.1.Tag.1.Key=Name
&TagSpecification.1.Tag.1.Value=docs-vpc-overlap
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 954
date: Sat, 28 Nov 2026 16:44:34 GMT

<CreateVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpc xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <ownerId>000000000000</ownerId>
    <instanceTenancy>default</instanceTenancy>
    <ipv6CidrBlockAssociationSet></ipv6CidrBlockAssociationSet>
    <cidrBlockAssociationSet>
      <item>
        <associationId>vpc-cidr-assoc-000000000000000d9</associationId>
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
        <value>docs-vpc-overlap</value>
      </item>
    </tagSet>
    <blockPublicAccessStates>
      <internetGatewayBlockMode>off</internetGatewayBlockMode>
    </blockPublicAccessStates>
    <vpcId>vpc-000000000000000d8</vpcId>
    <state>pending</state>
    <cidrBlock>10.0.0.0/16</cidrBlock>
    <dhcpOptionsId>dopt-00000000000000003</dhcpOptionsId>
    <dhcpOptionsSource>vpc</dhcpOptionsSource>
  </vpc>
  <requestId>587d335c-f2e4-40eb-90fd-b16faf8e2e24</requestId>
</CreateVpcResponse>
```

#### 57. CreateVpcPeeringConnection

Peering overlapping VPCs: the request is accepted, but the connection is created already `failed`, with the reason in its status.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVpcPeeringConnection
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
&PeerVpcId=vpc-000000000000000d8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 852
date: Sat, 28 Nov 2026 16:44:34 GMT

<CreateVpcPeeringConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <vpcPeeringConnection xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <accepterVpcInfo>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000d8</vpcId>
      <region>us-east-1</region>
    </accepterVpcInfo>
    <requesterVpcInfo>
      <cidrBlock>10.0.0.0/16</cidrBlock>
      <cidrBlockSet>
        <item>
          <cidrBlock>10.0.0.0/16</cidrBlock>
        </item>
      </cidrBlockSet>
      <ownerId>000000000000</ownerId>
      <vpcId>vpc-000000000000000a7</vpcId>
      <region>us-east-1</region>
    </requesterVpcInfo>
    <status>
      <code>failed</code>
      <message>Failed due to incorrect VPC-ID, Account ID, or overlapping CIDR range</message>
    </status>
    <tagSet></tagSet>
    <vpcPeeringConnectionId>pcx-000000000000000e0</vpcPeeringConnectionId>
  </vpcPeeringConnection>
  <requestId>1bc82df9-f6f3-4730-a101-f4ad67c6994b</requestId>
</CreateVpcPeeringConnectionResponse>
```

### Inspect

#### 58. DescribeRouteTables

The private route table now: `local`, the NAT gateway, the S3 prefix list, the peering connection, and it's the main table.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRouteTables
&Version=2016-11-15
&RouteTableId.1=rtb-000000000000000ba
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1703
date: Sat, 28 Nov 2026 16:44:34 GMT

<DescribeRouteTablesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <routeTableSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <associationSet>
        <item>
          <main>false</main>
          <routeTableAssociationId>rtbassoc-000000000000000bb</routeTableAssociationId>
          <routeTableId>rtb-000000000000000ba</routeTableId>
          <subnetId>subnet-000000000000000b1</subnetId>
          <associationState>
            <state>associated</state>
          </associationState>
        </item>
        <item>
          <main>true</main>
          <routeTableAssociationId>rtbassoc-000000000000000cd</routeTableAssociationId>
          <routeTableId>rtb-000000000000000ba</routeTableId>
          <associationState>
            <state>associated</state>
          </associationState>
        </item>
      </associationSet>
      <propagatingVgwSet></propagatingVgwSet>
      <routeTableId>rtb-000000000000000ba</routeTableId>
      <routeSet>
        <item>
          <destinationCidrBlock>10.0.0.0/16</destinationCidrBlock>
          <gatewayId>local</gatewayId>
          <origin>CreateRouteTable</origin>
          <state>active</state>
        </item>
        <item>
          <destinationCidrBlock>0.0.0.0/0</destinationCidrBlock>
          <natGatewayId>nat-000000000000000b8</natGatewayId>
          <origin>CreateRoute</origin>
          <state>active</state>
        </item>
        <item>
          <destinationPrefixListId>pl-63a5400a</destinationPrefixListId>
          <gatewayId>vpce-000000000000000bc</gatewayId>
          <origin>CreateRoute</origin>
          <state>active</state>
        </item>
        <item>
          <destinationCidrBlock>10.1.0.0/16</destinationCidrBlock>
          <origin>CreateRoute</origin>
          <state>active</state>
          <vpcPeeringConnectionId>pcx-000000000000000cc</vpcPeeringConnectionId>
        </item>
      </routeSet>
      <tagSet>
        <item>
          <key>Name</key>
          <value>docs-rt-private-a</value>
        </item>
      </tagSet>
      <vpcId>vpc-000000000000000a7</vpcId>
      <ownerId>000000000000</ownerId>
    </item>
  </routeTableSet>
… (2 more lines)
```

#### 59. DescribeSecurityGroupRules

The app group's rules: the modified ingress rule on 8443, and the default allow-all egress rule.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSecurityGroupRules
&Version=2016-11-15
&Filter.1.Name=group-id
&Filter.1.Value.1=sg-000000000000000bf
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 1251
date: Sat, 28 Nov 2026 16:44:34 GMT

<DescribeSecurityGroupRulesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <securityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000c0</securityGroupRuleId>
      <groupId>sg-000000000000000bf</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>true</isEgress>
      <ipProtocol>-1</ipProtocol>
      <fromPort>-1</fromPort>
      <toPort>-1</toPort>
      <cidrIpv4>0.0.0.0/0</cidrIpv4>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000c0</securityGroupRuleArn>
    </item>
    <item>
      <securityGroupRuleId>sgr-000000000000000c2</securityGroupRuleId>
      <groupId>sg-000000000000000bf</groupId>
      <groupOwnerId>000000000000</groupOwnerId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8443</fromPort>
      <toPort>8443</toPort>
      <referencedGroupInfo>
        <groupId>sg-000000000000000bd</groupId>
        <userId>000000000000</userId>
      </referencedGroupInfo>
      <description>TLS from the load balancer</description>
      <tagSet></tagSet>
      <securityGroupRuleArn>arn:aws:ec2:us-east-1:000000000000:security-group-rule/sgr-000000000000000c2</securityGroupRuleArn>
    </item>
  </securityGroupRuleSet>
  <requestId>21ed89ed-7a11-4bd3-a818-afe21c0736ba</requestId>
</DescribeSecurityGroupRulesResponse>
```

### Delete

#### 60. TerminateInstances

Instances first: they hold addresses in the subnets.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164434Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea31d8b466210
&InstanceId.2=i-0319ea3deb21a157d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 627
date: Sat, 28 Nov 2026 16:44:34 GMT

<TerminateInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <instancesSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <instanceId>i-0319ea31d8b466210</instanceId>
      <currentState>
        <code>32</code>
        <name>shutting-down</name>
      </currentState>
      <previousState>
        <code>16</code>
        <name>running</name>
      </previousState>
    </item>
    <item>
      <instanceId>i-0319ea3deb21a157d</instanceId>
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
  <requestId>57e0edfb-0c6c-4b88-9240-ec9587b1ab52</requestId>
</TerminateInstancesResponse>
```

#### 61. DescribeInstances

(**waiter**, 1 s) A waiter for `terminated`; until then the subnets still have dependencies.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstances
&Version=2016-11-15
&InstanceId.1=i-0319ea31d8b466210
&InstanceId.2=i-0319ea3deb21a157d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 5917
date: Sat, 28 Nov 2026 16:44:35 GMT

<DescribeInstancesResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <reservationSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <reservationId>r-00000000000000001</reservationId>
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
          <tagSet>
            <item>
              <key>Name</key>
              <value>docs-public</value>
            </item>
          </tagSet>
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
… (137 more lines)
```

#### 62. ReplaceNetworkAclAssociation

A network ACL that subnets use can't be deleted, so the subnet goes back to the default one first.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceNetworkAclAssociation
&Version=2016-11-15
&AssociationId=aclassoc-000000000000000cf
&NetworkAclId=acl-000000000000000a9
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 247
date: Sat, 28 Nov 2026 16:44:35 GMT

<ReplaceNetworkAclAssociationResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <newAssociationId>aclassoc-000000000000000e1</newAssociationId>
  <requestId>11345dc8-71d6-42fb-858c-c9b49075a7e5</requestId>
</ReplaceNetworkAclAssociationResponse>
```

#### 63. DeleteNetworkAclEntry

Removes inbound rule 100. (Deleting the ACL would remove its entries anyway.)

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkAclEntry
&Version=2016-11-15
&NetworkAclId=acl-000000000000000c3
&RuleNumber=100
&Egress=false
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteNetworkAclEntryResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>eb45cb72-fde9-4523-996e-184e04a95672</requestId>
</DeleteNetworkAclEntryResponse>
```

#### 64. DeleteNetworkAcl

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNetworkAcl
&Version=2016-11-15
&NetworkAclId=acl-000000000000000c3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteNetworkAclResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>e5180d35-ff30-46ff-9c43-8e19910c5621</requestId>
</DeleteNetworkAclResponse>
```

#### 65. RevokeSecurityGroupEgress

The two groups refer to each other, so both references go before either group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupEgress
&Version=2016-11-15
&GroupId=sg-000000000000000bd
&SecurityGroupRuleId.1=sgr-000000000000000ce
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 580
date: Sat, 28 Nov 2026 16:44:35 GMT

<RevokeSecurityGroupEgressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <revokedSecurityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000ce</securityGroupRuleId>
      <groupId>sg-000000000000000bd</groupId>
      <isEgress>true</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8443</fromPort>
      <toPort>8443</toPort>
      <referencedGroupId>sg-000000000000000bf</referencedGroupId>
    </item>
  </revokedSecurityGroupRuleSet>
  <requestId>1db63f7e-e241-4a0c-ad3b-683b3d72858c</requestId>
</RevokeSecurityGroupEgressResponse>
```

#### 66. RevokeSecurityGroupIngress

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeSecurityGroupIngress
&Version=2016-11-15
&GroupId=sg-000000000000000bf
&SecurityGroupRuleId.1=sgr-000000000000000c2
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 636
date: Sat, 28 Nov 2026 16:44:35 GMT

<RevokeSecurityGroupIngressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <revokedSecurityGroupRuleSet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <securityGroupRuleId>sgr-000000000000000c2</securityGroupRuleId>
      <groupId>sg-000000000000000bf</groupId>
      <isEgress>false</isEgress>
      <ipProtocol>tcp</ipProtocol>
      <fromPort>8443</fromPort>
      <toPort>8443</toPort>
      <referencedGroupId>sg-000000000000000bd</referencedGroupId>
      <description>TLS from the load balancer</description>
    </item>
  </revokedSecurityGroupRuleSet>
  <requestId>18a5b168-67d2-4fc8-8293-870a61a08e4f</requestId>
</RevokeSecurityGroupIngressResponse>
```

#### 67. DeleteSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-000000000000000bf
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 226
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <groupId>sg-000000000000000bf</groupId>
  <requestId>4e590004-2425-41e4-8f2c-a6e29a37007f</requestId>
</DeleteSecurityGroupResponse>
```

#### 68. DeleteSecurityGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSecurityGroup
&Version=2016-11-15
&GroupId=sg-000000000000000bd
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 226
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteSecurityGroupResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <groupId>sg-000000000000000bd</groupId>
  <requestId>a32620a9-d36d-496e-ba0c-6b0fb720260a</requestId>
</DeleteSecurityGroupResponse>
```

#### 69. DeleteVpcEndpoints

Also removes its routes from both route tables.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcEndpoints
&Version=2016-11-15
&VpcEndpointId.1=vpce-000000000000000bc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 193
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteVpcEndpointsResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <unsuccessful></unsuccessful>
  <requestId>8a3f98fc-ed12-42c7-83a9-50ba979aaa60</requestId>
</DeleteVpcEndpointsResponse>
```

#### 70. DeleteVpcPeeringConnection

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpcPeeringConnection
&Version=2016-11-15
&VpcPeeringConnectionId=pcx-000000000000000cc
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 201
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteVpcPeeringConnectionResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>92e26a47-1265-4c47-bab1-157be9795bd7</requestId>
</DeleteVpcPeeringConnectionResponse>
```

#### 71. DeleteRoute

The route to the peer VPC, now that the peering is gone.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=10.1.0.0%2F16
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>9bbb134a-e96f-4897-ba77-0185451b3c69</requestId>
</DeleteRouteResponse>
```

#### 72. DeleteRoute

The route to the NAT gateway.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
&DestinationCidrBlock=0.0.0.0%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>5d56ecbb-5ae9-4469-85fe-4629d38530cf</requestId>
</DeleteRouteResponse>
```

#### 73. ReplaceRouteTableAssociation

The original main route table becomes main again, so the private one can be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReplaceRouteTableAssociation
&Version=2016-11-15
&AssociationId=rtbassoc-000000000000000cd
&RouteTableId=rtb-000000000000000aa
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 357
date: Sat, 28 Nov 2026 16:44:35 GMT

<ReplaceRouteTableAssociationResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <newAssociationId>rtbassoc-000000000000000e2</newAssociationId>
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>associated</state>
  </associationState>
  <requestId>84b8ad9f-d4c1-4014-9fbc-3ae1784d3472</requestId>
</ReplaceRouteTableAssociationResponse>
```

#### 74. DisassociateRouteTable

The private subnet falls back to the main route table.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteTable
&Version=2016-11-15
&AssociationId=rtbassoc-000000000000000bb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 307
date: Sat, 28 Nov 2026 16:44:35 GMT

<DisassociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>disassociating</state>
  </associationState>
  <return>true</return>
  <requestId>7d626b02-14f8-4005-a43e-924c49a2035b</requestId>
</DisassociateRouteTableResponse>
```

#### 75. DeleteRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000ba
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>175ff4d3-4ebd-4dbd-8e45-2a517d7b0925</requestId>
</DeleteRouteTableResponse>
```

#### 76. DeleteNatGateway

The NAT gateway goes to `deleting`, then `deleted`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNatGateway
&Version=2016-11-15
&NatGatewayId=nat-000000000000000b8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 210
date: Sat, 28 Nov 2026 16:44:35 GMT

<DeleteNatGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <natGatewayId>nat-000000000000000b8</natGatewayId>
  <requestId>2c5ab517-528c-4d3b-a9ce-6adbf5d06b22</requestId>
</DeleteNatGatewayResponse>
```

#### 77. DescribeNatGateways

(**waiter**, 1 s) A waiter: the Elastic IP stays associated until the NAT gateway is `deleted`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNatGateways
&Version=2016-11-15
&NatGatewayId.1=nat-000000000000000b8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 918
date: Sat, 28 Nov 2026 16:44:36 GMT

<DescribeNatGatewaysResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <natGatewaySet>
    <item xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
      <createTime>2026-11-28T16:44:31.890374Z</createTime>
      <deleteTime>2026-11-28T16:44:35.26136Z</deleteTime>
      <natGatewayAddressSet>
        <item>
          <networkInterfaceId>eni-000000000000000b7</networkInterfaceId>
          <privateIp>10.0.0.4</privateIp>
          <isPrimary>true</isPrimary>
          <status>succeeded</status>
        </item>
      </natGatewayAddressSet>
      <natGatewayId>nat-000000000000000b8</natGatewayId>
      <state>deleted</state>
      <subnetId>subnet-000000000000000af</subnetId>
      <vpcId>vpc-000000000000000a7</vpcId>
      <tagSet>
        <item>
          <key>Name</key>
          <value>docs-nat-a</value>
        </item>
      </tagSet>
      <connectivityType>public</connectivityType>
      <availabilityMode>zonal</availabilityMode>
      <attachedApplianceSet></attachedApplianceSet>
    </item>
  </natGatewaySet>
  <requestId>df0ea1ae-062b-4021-a12a-cba1aa05b627</requestId>
</DescribeNatGatewaysResponse>
```

#### 78. ReleaseAddress

The Elastic IP goes back to AWS.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ReleaseAddress
&Version=2016-11-15
&AllocationId=eipalloc-000000000000000b6
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 177
date: Sat, 28 Nov 2026 16:44:36 GMT

<ReleaseAddressResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>2c2cfc47-2484-4dab-9048-555471b68f77</requestId>
</ReleaseAddressResponse>
```

#### 79. DisassociateRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateRouteTable
&Version=2016-11-15
&AssociationId=rtbassoc-000000000000000b5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 307
date: Sat, 28 Nov 2026 16:44:36 GMT

<DisassociateRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <associationState xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <state>disassociating</state>
  </associationState>
  <return>true</return>
  <requestId>12511c73-5882-4f36-b28d-408ae7874229</requestId>
</DisassociateRouteTableResponse>
```

#### 80. DeleteRoute

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRoute
&Version=2016-11-15
&RouteTableId=rtb-000000000000000b4
&DestinationCidrBlock=0.0.0.0%2F0
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 171
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteRouteResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4f5c5f96-f4ec-4eb4-934c-04baffac4390</requestId>
</DeleteRouteResponse>
```

#### 81. DeleteRouteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRouteTable
&Version=2016-11-15
&RouteTableId=rtb-000000000000000b4
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 181
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteRouteTableResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>0d2ae01c-29e2-4860-92d5-8564620598f0</requestId>
</DeleteRouteTableResponse>
```

#### 82. DetachInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000b3
&VpcId=vpc-000000000000000a7
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:36 GMT

<DetachInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>f3e10a27-eaed-4a6a-99a4-7b03ffa21781</requestId>
</DetachInternetGatewayResponse>
```

#### 83. DeleteInternetGateway

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInternetGateway
&Version=2016-11-15
&InternetGatewayId=igw-000000000000000b3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 191
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteInternetGatewayResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4eab72f1-551c-44bc-aee8-85ab36a21180</requestId>
</DeleteInternetGatewayResponse>
```

#### 84. DeleteSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-000000000000000b1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>4fefc88f-57d7-4b0d-b1b8-469945b032d5</requestId>
</DeleteSubnetResponse>
```

#### 85. DeleteSubnet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSubnet
&Version=2016-11-15
&SubnetId=subnet-000000000000000af
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 173
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteSubnetResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>26c5e6c4-9013-40b9-87c9-335fef956079</requestId>
</DeleteSubnetResponse>
```

#### 86. DeleteVpc

Last: its default route table, network ACL and security group go with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-000000000000000a7
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>0b4ab6bb-1765-4fbc-a972-5aaaf8def1b4</requestId>
</DeleteVpcResponse>
```

#### 87. DeleteVpc

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-000000000000000c4
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>c2707bec-0dd8-43b2-b447-f3457c83e311</requestId>
</DeleteVpcResponse>
```

#### 88. DeleteVpc

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261128T164436Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261128/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVpc
&Version=2016-11-15
&VpcId=vpc-000000000000000d8
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 167
date: Sat, 28 Nov 2026 16:44:36 GMT

<DeleteVpcResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <return>true</return>
  <requestId>730b7031-418d-4773-ac94-b27c83b71f07</requestId>
</DeleteVpcResponse>
```
<!-- END captured calls -->

## Glossary

| Term | Meaning |
|---|---|
| CIDR | An address range written as base/prefix length: `10.0.0.0/16` is the 65,536 addresses starting at `10.0.0.0` |
| ENI | Elastic network interface: a virtual network card with a private IP, security groups and a subnet |
| Elastic IP | A static public IPv4 address owned by your account |
| IGW | Internet gateway: the VPC's door to the internet, translating public to private IPv4 addresses |
| NAT gateway | Lets private subnets start outbound connections, using its own public address |
| Route table | Destination → target rules, one table per subnet, most specific match wins |
| Security group | Stateful allow-list on a network interface |
| Network ACL | Stateless, numbered allow/deny list on a subnet |
| Prefix list | A named set of CIDR blocks (such as S3's), usable in routes and security group rules |
| VPC endpoint | A private path to an AWS service: gateway (a route) or interface (an ENI) |
| Peering | A private link between two VPCs; not transitive |
| Transit Gateway | A regional hub routing between many VPCs and on-premises networks |
