# AWS VPC networking

A **VPC** (Virtual Private Cloud) is your own private network inside an AWS Region. Everything that has an IP address in AWS, such as EC2 instances, ECS and EKS tasks, load balancers, RDS databases and Lambda functions attached to a VPC, lives in one. This page explains the parts and how a packet moves between them: subnets, route tables, the internet gateway, NAT gateways, security groups, network ACLs, VPC endpoints, and the ways to connect VPCs to each other.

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

A security group is a **stateful firewall attached to a network interface** (an instance, a task, a load balancer, a database). It decides which traffic may reach that interface and leave it.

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
