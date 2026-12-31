#!/usr/bin/env python3
"""Captures the emulator sections of docs/aws-networking/vpc.md and vpc-advanced.md.

Each page has a lifecycle: a list of calls run against a running AWS Emulator (https://127.0.0.1:9297)
in order, each using the ids earlier responses returned. vpc.md builds the core VPC, updates it, checks
the effects, shows the rules AWS enforces (calls that must fail), and tears it all down. vpc-advanced.md
does the same for IPv6, interface endpoints, prefix lists, flow logs, DHCP options, Transit Gateway, VPN
and Reachability Analyzer.

Every exchange is shown as it went over the wire, redacted and pretty-printed like docs/aws-emulator: the
script reuses the signing, sending, formatting and redaction of scripts/recapture-emulator-docs.py.

Steps can:
  - expect an error: the step passes only if the call fails with that error code;
  - wait: poll a Describe call every second until a condition holds, like an SDK waiter, and record the
    last poll (asynchronous resources, such as a NAT gateway or a transit gateway, start as `pending`).

Usage, from an emulator that has just started (so ids and counts are stable):

  docker restart <container>
  scripts/capture-vpc-docs.py                                    # run both lifecycles, print each result
  scripts/capture-vpc-docs.py --check                            # also compare with the pages; exit 1 if any differ
  scripts/capture-vpc-docs.py --write --emulator-version 1.0.629 # rewrite the pages' captured sections
  scripts/capture-vpc-docs.py --page advanced ...                # one page only

--check compares each step's action, status and error code with what the page shows, so an emulator
upgrade that changes behaviour shows up without rewriting the page. Needs only the Python standard library.
"""
import argparse, base64, datetime, hashlib, http.client, importlib.util, re, sys, time, urllib.parse, uuid
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable, Optional

ROOT = Path(__file__).resolve().parent.parent
PAGES = {"basic": ROOT / "docs" / "aws-networking" / "vpc.md", "advanced": ROOT / "docs" / "aws-networking" / "vpc-advanced.md"}
BEGIN, END = "<!-- BEGIN captured calls: scripts/capture-vpc-docs.py -->", "<!-- END captured calls -->"

spec = importlib.util.spec_from_file_location("recapture", ROOT / "scripts" / "recapture-emulator-docs.py")
rc = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rc)


class Redaction:
    real_secrets: set = set()


# ------------------------------------------------------------------------------------------------ steps

@dataclass
class Step:
    group: str
    action: str
    params: Callable[[], list] = lambda: []
    note: str = ""
    after: Optional[Callable[[str], None]] = None     # stores ids from a successful response
    expect: Optional[str] = None                      # the error code this call must fail with
    until: Optional[Callable[[str], bool]] = None     # makes it a waiter: poll until this holds
    s3: Optional[tuple] = None                        # (method, path): an S3 call instead of EC2
    s3_body: Callable[[], str] = lambda: ""           # the S3 call's XML body
    gone: Optional[str] = None                        # for a waiter: this error code means the resource is gone, so done
    waited: float = field(default=0.0, init=False)


def local(tag): return tag.split("}")[-1]


def text(xml, tag):
    """The first element with this local name, anywhere in the response."""
    for e in ET.fromstring(xml).iter():
        if local(e.tag) == tag: return e.text
    return None


def texts(xml, tag): return [e.text for e in ET.fromstring(xml).iter() if local(e.tag) == tag]


def items(xml, tag):
    """Every element with this local name, as {child local name: text} for its direct children."""
    return [{local(c.tag): c.text for c in e} for e in ET.fromstring(xml).iter() if local(e.tag) == tag]


def state_is(tag, *values): return lambda xml: bool(texts(xml, tag)) and all(v in values for v in texts(xml, tag))


def tags(kind, name):
    return [("TagSpecification.1.ResourceType", kind), ("TagSpecification.1.Tag.1.Key", "Name"),
            ("TagSpecification.1.Tag.1.Value", name)]


# ------------------------------------------------------------------------------------------------ calling

def ec2(action, params):
    form = [("Action", action), ("Version", "2016-11-15")] + params
    body = "&".join(f"{k}={urllib.parse.quote(str(v), safe='')}" for k, v in form).encode()
    return send("POST", "/", [("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")], body, "ec2")


def send(method, target, headers, body, service):
    headers = rc.sign(method, target, headers, body, service, datetime.datetime.now(datetime.timezone.utc))
    conn = http.client.HTTPSConnection(rc.HOST, rc.PORT, context=rc.CTX)
    try: return method, target, headers, body.decode(), rc.send(conn, method, target, headers, body)
    finally: conn.close()


def run(step):
    """Sends the step (polling, for a waiter) and returns the exchange to show."""
    def once():
        if step.s3:
            body = step.s3_body().encode()
            headers = [("Content-Type", "application/xml"),
                       ("Content-MD5", base64.b64encode(hashlib.md5(body).digest()).decode())] if body else []
            return send(step.s3[0], step.s3[1], headers, body, "s3")
        return ec2(step.action, step.params())
    if not step.until: return once()
    start = time.monotonic()
    while True:
        ex = once()
        r = ex[-1]
        finished = 200 <= r["status"] < 300 and step.until(r["body"].decode()) or step.gone and rc.error_code(r) == step.gone
        if finished or time.monotonic() - start > 180:
            step.waited = time.monotonic() - start
            return ex
        time.sleep(1)


VPN_CONFIG = re.compile(r"(<customerGatewayConfiguration>).*?(</customerGatewayConfiguration>)", re.S)
SECRET_MARK = "REDACTED-SECRET-MARK"
PRE_SHARED_KEY = re.compile(r"(<preSharedKey>)[^<]*(</preSharedKey>)", re.I)   # each VPN tunnel's key, in tunnelOptionSet


def render(method, target, headers, body, resp):
    st = Redaction()
    req = [f"{method} {target} HTTP/1.1"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in headers]
    req_text = rc.redact_text("\n".join(req) + ("\n\n" + rc.pretty(body, next(v for k, v in headers if k == "Content-Type")) if body else ""), st)
    ct = next((v for k, v in resp["headers"] if k.lower() == "content-type"), "")
    out = [f"{resp['version']} {resp['status']} {resp['reason']}"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in resp["headers"]]
    # Secrets are swapped for a marker before pretty-printing (an XML formatter would take "<redacted>" for a tag),
    # and the marker for "<redacted>" after.
    rb = VPN_CONFIG.sub(r"\1" + SECRET_MARK + r"\2", resp["body"].decode("utf-8", "replace"))
    rb = PRE_SHARED_KEY.sub(r"\1" + SECRET_MARK + r"\2", rb)
    resp_text = rc.redact_text("\n".join(out) + ("\n\n" + rc.truncate(rc.pretty(rb, ct), 60) if rb else ""), st)
    resp_text = resp_text.replace(SECRET_MARK, "<redacted>")
    return req_text, resp_text


# ------------------------------------------------------------------------------------------------ vpc.md

def basic(s):
    def keep(**paths): return lambda xml: s.update({k: text(xml, tag) for k, tag in paths.items()})

    def nacl_assoc(xml):
        for a in items(xml, "item"):
            if a.get("subnetId") == s["subnet_public"] and a.get("networkAclAssociationId"):
                s["acl_assoc"], s["acl_default"] = a["networkAclAssociationId"], a["networkAclId"]

    def main_assoc(xml):
        for a in items(xml, "item"):
            if a.get("main") == "true" and a.get("routeTableAssociationId"):
                s["main_assoc"], s["rt_main"] = a["routeTableAssociationId"], a["routeTableId"]

    def alb_rules(xml):
        for r in items(xml, "item"):
            if r.get("isEgress") == "true" and r.get("cidrIpv4") == "0.0.0.0/0": s["alb_default_egress"] = r["securityGroupRuleId"]
            if r.get("isEgress") == "true" and r.get("referencedGroupInfo") is not None or r.get("isEgress") == "true" and r.get("fromPort") == "8443":
                s["alb_egress_app"] = r["securityGroupRuleId"]

    C, U, V, R, I, D = "Create", "Update", "Check the effects", "Rules AWS enforces", "Inspect", "Delete"
    ids = lambda *names: [(f"InstanceId.{i + 1}", s[n]) for i, n in enumerate(names)]
    return [
        Step(C, "CreateVpc", lambda: [("CidrBlock", "10.0.0.0/16")] + tags("vpc", "docs-vpc"),
             "The VPC and its address range. EC2 also creates its main route table, default network ACL and default security group.",
             keep(vpc="vpcId")),
        Step(C, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.0.0/24"), ("AvailabilityZone", "us-east-1a")]
             + tags("subnet", "docs-public-a"), "The public subnet. Nothing makes it public yet: that's the route table's job.",
             keep(subnet_public="subnetId")),
        Step(C, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.10.0/24"), ("AvailabilityZone", "us-east-1a")]
             + tags("subnet", "docs-app-a"), "The private subnet, for application servers.", keep(subnet_app="subnetId")),
        Step(C, "CreateInternetGateway", lambda: tags("internet-gateway", "docs-igw"),
             "An internet gateway exists on its own until it's attached to a VPC.", keep(igw="internetGatewayId")),
        Step(C, "AttachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])], "One internet gateway per VPC."),
        Step(C, "CreateRouteTable", lambda: [("VpcId", s["vpc"])] + tags("route-table", "docs-rt-public"),
             "A route table for the public subnet. It starts with only the `local` route.", keep(rt_public="routeTableId")),
        Step(C, "CreateRoute", lambda: [("RouteTableId", s["rt_public"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("GatewayId", s["igw"])],
             "The route that makes a subnet public: everything that isn't local goes to the internet gateway."),
        Step(C, "AssociateRouteTable", lambda: [("RouteTableId", s["rt_public"]), ("SubnetId", s["subnet_public"])],
             "Now the subnet is public. The association id is needed to undo it.", keep(rt_public_assoc="associationId")),
        Step(C, "AllocateAddress", lambda: [("Domain", "vpc")], "An Elastic IP for the NAT gateway.", keep(eip="allocationId")),
        Step(C, "CreateNatGateway", lambda: [("SubnetId", s["subnet_public"]), ("AllocationId", s["eip"])] + tags("natgateway", "docs-nat-a"),
             "The NAT gateway goes in the *public* subnet, with the Elastic IP. It starts as `pending`.", keep(nat="natGatewayId")),
        Step(C, "DescribeNatGateways", lambda: [("NatGatewayId.1", s["nat"])],
             "A waiter, as `aws ec2 wait nat-gateway-available` does: poll until the state is `available`.",
             until=state_is("state", "available")),
        Step(C, "CreateRouteTable", lambda: [("VpcId", s["vpc"])] + tags("route-table", "docs-rt-private-a"),
             "A route table for the private subnet.", keep(rt_private="routeTableId")),
        Step(C, "CreateRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("NatGatewayId", s["nat"])],
             "The private subnet's internet traffic goes to the NAT gateway."),
        Step(C, "AssociateRouteTable", lambda: [("RouteTableId", s["rt_private"]), ("SubnetId", s["subnet_app"])],
             "The private subnet uses it.", keep(rt_private_assoc="associationId")),
        Step(C, "CreateVpcEndpoint", lambda: [("VpcId", s["vpc"]), ("ServiceName", "com.amazonaws.us-east-1.s3"), ("VpcEndpointType", "Gateway"),
                                               ("RouteTableId.1", s["rt_private"])],
             "A gateway endpoint for S3: it adds a route for S3's prefix list to the private route table.", keep(vpce="vpcEndpointId")),
        Step(C, "CreateSecurityGroup", lambda: [("VpcId", s["vpc"]), ("GroupName", "docs-alb"), ("GroupDescription", "load balancer")],
             "The load balancer's security group.", keep(sg_alb="groupId")),
        Step(C, "CreateSecurityGroup", lambda: [("VpcId", s["vpc"]), ("GroupName", "docs-app"), ("GroupDescription", "app tasks")],
             "The application's security group.", keep(sg_app="groupId")),
        Step(C, "AuthorizeSecurityGroupIngress", lambda: [("GroupId", s["sg_alb"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                           ("IpPermissions.1.FromPort", "443"), ("IpPermissions.1.ToPort", "443"),
                                                           ("IpPermissions.1.IpRanges.1.CidrIp", "0.0.0.0/0"),
                                                           ("IpPermissions.1.IpRanges.1.Description", "HTTPS from anywhere")],
             "HTTPS from anywhere to the load balancer."),
        Step(C, "AuthorizeSecurityGroupIngress", lambda: [("GroupId", s["sg_app"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                           ("IpPermissions.1.FromPort", "8080"), ("IpPermissions.1.ToPort", "8080"),
                                                           ("IpPermissions.1.Groups.1.GroupId", s["sg_alb"]),
                                                           ("IpPermissions.1.Groups.1.Description", "from the load balancer")],
             "Port 8080 on the app, from members of the load balancer's group: a rule that names a group, not addresses.",
             keep(sg_app_rule="securityGroupRuleId")),
        Step(C, "CreateNetworkAcl", lambda: [("VpcId", s["vpc"])] + tags("network-acl", "docs-acl-public"),
             "A custom network ACL. Until it has entries, it denies everything.", keep(acl="networkAclId")),
        Step(C, "CreateNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                                   ("Egress", "false"), ("CidrBlock", "0.0.0.0/0"), ("PortRange.From", "443"), ("PortRange.To", "443")],
             "Inbound rule 100: allow HTTPS. Protocol 6 is TCP."),
        Step(C, "CreateNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                                   ("Egress", "true"), ("CidrBlock", "0.0.0.0/0"), ("PortRange.From", "1024"), ("PortRange.To", "65535")],
             "Outbound rule 100: the replies, to the clients' ephemeral ports. A network ACL is stateless, so it needs this."),
        Step(C, "CreateVpc", lambda: [("CidrBlock", "10.1.0.0/16")] + tags("vpc", "docs-vpc-peer"),
             "A second VPC, with a range that doesn't overlap, to peer with.", keep(vpc_peer="vpcId")),
        Step(C, "CreateVpcPeeringConnection", lambda: [("VpcId", s["vpc"]), ("PeerVpcId", s["vpc_peer"])],
             "Asks to peer the two VPCs. It stays `pending-acceptance` until the other side accepts.", keep(pcx="vpcPeeringConnectionId")),
        Step(C, "AcceptVpcPeeringConnection", lambda: [("VpcPeeringConnectionId", s["pcx"])],
             "The peer VPC's owner (here the same account) accepts."),
        Step(C, "CreateRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "10.1.0.0/16"),
                                         ("VpcPeeringConnectionId", s["pcx"])],
             "Traffic for the other VPC's range goes over the peering connection. (The other VPC needs the reverse route.)"),

        Step(U, "ModifyVpcAttribute", lambda: [("VpcId", s["vpc"]), ("EnableDnsHostnames.Value", "true")],
             "Turns on DNS hostnames for instances. One attribute per call."),
        Step(U, "ModifySubnetAttribute", lambda: [("SubnetId", s["subnet_public"]), ("MapPublicIpOnLaunch.Value", "true")],
             "Instances launched in the public subnet get a public IPv4 address automatically."),
        Step(U, "CreateTags", lambda: [("ResourceId.1", s["subnet_app"]), ("Tag.1.Key", "Tier"), ("Tag.1.Value", "app")],
             "Tags are how most resources are renamed or labelled after creation."),
        Step(U, "ReplaceRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("GatewayId", s["igw"])],
             "Changes a route's target in place. Pointing the private subnet's default route at the internet gateway would make "
             "it public: that single route is the whole difference."),
        Step(U, "ReplaceRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("NatGatewayId", s["nat"])],
             "And back to the NAT gateway."),
        Step(U, "DescribeRouteTables", lambda: [("Filter.1.Name", "vpc-id"), ("Filter.1.Value.1", s["vpc"]),
                                                 ("Filter.2.Name", "association.main"), ("Filter.2.Value.1", "true")],
             "Finds the main route table and its association id.", main_assoc),
        Step(U, "ReplaceRouteTableAssociation", lambda: [("AssociationId", s["main_assoc"]), ("RouteTableId", s["rt_private"])],
             "Makes the private route table the VPC's *main* table, so a subnet created later without an association is private, "
             "not accidentally public. A common hardening step.", keep(main_assoc="newAssociationId")),
        Step(U, "AuthorizeSecurityGroupEgress", lambda: [("GroupId", s["sg_alb"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                          ("IpPermissions.1.FromPort", "8443"), ("IpPermissions.1.ToPort", "8443"),
                                                          ("IpPermissions.1.Groups.1.GroupId", s["sg_app"])],
             "Outbound from the load balancer, only to the app group, on 8443."),
        Step(U, "DescribeSecurityGroupRules", lambda: [("Filter.1.Name", "group-id"), ("Filter.1.Value.1", s["sg_alb"])],
             "Finds the rule ids: the default allow-all egress rule, and the one just added.", alb_rules),
        Step(U, "RevokeSecurityGroupEgress", lambda: [("GroupId", s["sg_alb"]), ("SecurityGroupRuleId.1", s["alb_default_egress"])],
             "Removes the default allow-all outbound rule, so the load balancer can only reach the app."),
        Step(U, "UpdateSecurityGroupRuleDescriptionsIngress", lambda: [
            ("GroupId", s["sg_alb"]), ("IpPermissions.1.IpProtocol", "tcp"), ("IpPermissions.1.FromPort", "443"),
            ("IpPermissions.1.ToPort", "443"), ("IpPermissions.1.IpRanges.1.CidrIp", "0.0.0.0/0"),
            ("IpPermissions.1.IpRanges.1.Description", "HTTPS from the internet")],
             "Only a rule's description can change in place this way; the rule is identified by its protocol, ports and source."),
        Step(U, "ModifySecurityGroupRules", lambda: [("GroupId", s["sg_app"]), ("SecurityGroupRule.1.SecurityGroupRuleId", s["sg_app_rule"]),
                                                      ("SecurityGroupRule.1.SecurityGroupRule.IpProtocol", "tcp"),
                                                      ("SecurityGroupRule.1.SecurityGroupRule.FromPort", "8443"),
                                                      ("SecurityGroupRule.1.SecurityGroupRule.ToPort", "8443"),
                                                      ("SecurityGroupRule.1.SecurityGroupRule.ReferencedGroupId", s["sg_alb"]),
                                                      ("SecurityGroupRule.1.SecurityGroupRule.Description", "TLS from the load balancer")],
             "Changes a whole rule, by its rule id: from port 8080 to 8443."),
        Step(U, "ReplaceNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                                    ("Egress", "false"), ("CidrBlock", "203.0.113.0/24"), ("PortRange.From", "443"), ("PortRange.To", "443")],
             "Changes inbound rule 100 in place: HTTPS only from 203.0.113.0/24."),
        Step(U, "DescribeNetworkAcls", lambda: [("Filter.1.Name", "association.subnet-id"), ("Filter.1.Value.1", s["subnet_public"])],
             "Every subnet is associated with a network ACL, the default one until you change it. This finds the association id.",
             nacl_assoc),
        Step(U, "ReplaceNetworkAclAssociation", lambda: [("AssociationId", s["acl_assoc"]), ("NetworkAclId", s["acl"])],
             "Moves the public subnet from the default network ACL to the custom one. The answer is a new association id.",
             keep(acl_assoc="newAssociationId")),
        Step(U, "ModifyVpcEndpoint", lambda: [("VpcEndpointId", s["vpce"]), ("AddRouteTableId.1", s["rt_public"])],
             "Adds the S3 route to the public route table too."),

        Step(V, "DescribeVpcAttribute", lambda: [("VpcId", s["vpc"]), ("Attribute", "enableDnsHostnames")],
             "`ModifyVpcAttribute` answered `true`; this shows the attribute really changed."),
        Step(V, "RunInstances", lambda: [("ImageId", "ami-0000000000000003c"), ("InstanceType", "t3.micro"), ("MinCount", "1"),
                                          ("MaxCount", "1"), ("SubnetId", s["subnet_public"])] + tags("instance", "docs-public"),
             "An instance in the public subnet. Look at its addresses: the private IP is `10.0.0.4`, the first one after the four "
             "addresses AWS reserves at the start of every subnet; and because of `MapPublicIpOnLaunch` it also has a public "
             "`ipAddress`, with a public DNS name.", keep(i_public="instanceId")),
        Step(V, "RunInstances", lambda: [("ImageId", "ami-0000000000000003c"), ("InstanceType", "t3.micro"), ("MinCount", "1"),
                                          ("MaxCount", "1"), ("SubnetId", s["subnet_app"]), ("SecurityGroupId.1", s["sg_app"])]
             + tags("instance", "docs-app"),
             "An instance in the private subnet, in the app group: a private IP (`10.0.10.4`) and no public address at all.",
             keep(i_app="instanceId")),
        Step(V, "DescribeInstances", lambda: ids("i_public", "i_app"),
             "A waiter for both instances to be `running`.", until=state_is("name", "running")),

        Step(R, "DeleteVpc", lambda: [("VpcId", s["vpc"])],
             "A VPC with anything in it can't be deleted.", expect="DependencyViolation"),
        Step(R, "DeleteInternetGateway", lambda: [("InternetGatewayId", s["igw"])],
             "An internet gateway that's still attached can't be deleted.", expect="DependencyViolation"),
        Step(R, "DeleteSecurityGroup", lambda: [("GroupId", s["sg_alb"])],
             "A security group that another group's rule refers to can't be deleted (the app group's ingress rule names it).",
             expect="DependencyViolation"),
        Step(R, "DeleteSubnet", lambda: [("SubnetId", s["subnet_app"])],
             "A subnet with a running instance in it can't be deleted.", expect="DependencyViolation"),
        Step(R, "DeleteRouteTable", lambda: [("RouteTableId", s["rt_private"])],
             "The main route table can't be deleted.", expect="DependencyViolation"),
        Step(R, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "192.168.0.0/24")],
             "A subnet must be inside the VPC's range.", expect="InvalidSubnet.Range"),
        Step(R, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.0.0/24")],
             "Subnets can't overlap.", expect="InvalidSubnet.Conflict"),
        Step(R, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.30.0/29")],
             "The smallest subnet is a `/28`.", expect="InvalidSubnet.Range"),
        Step(R, "CreateVpc", lambda: [("CidrBlock", "10.0.0.0/8")],
             "The largest VPC range is a `/16`.", expect="InvalidVpc.Range"),
        Step(R, "CreateVpc", lambda: [("CidrBlock", "10.0.0.0/16")] + tags("vpc", "docs-vpc-overlap"),
             "Two VPCs *can* have the same range: they just can't be connected. This one overlaps the first.",
             keep(vpc_overlap="vpcId")),
        Step(R, "CreateVpcPeeringConnection", lambda: [("VpcId", s["vpc"]), ("PeerVpcId", s["vpc_overlap"])],
             "Peering overlapping VPCs: the request is accepted, but the connection is created already `failed`, with the reason in "
             "its status.", keep(pcx_overlap="vpcPeeringConnectionId")),

        Step(I, "DescribeRouteTables", lambda: [("RouteTableId.1", s["rt_private"])],
             "The private route table now: `local`, the NAT gateway, the S3 prefix list, the peering connection, and it's the main table."),
        Step(I, "DescribeSecurityGroupRules", lambda: [("Filter.1.Name", "group-id"), ("Filter.1.Value.1", s["sg_app"])],
             "The app group's rules: the modified ingress rule on 8443, and the default allow-all egress rule."),

        Step(D, "TerminateInstances", lambda: ids("i_public", "i_app"), "Instances first: they hold addresses in the subnets."),
        Step(D, "DescribeInstances", lambda: ids("i_public", "i_app"),
             "A waiter for `terminated`; until then the subnets still have dependencies.", until=state_is("name", "terminated")),
        Step(D, "ReplaceNetworkAclAssociation", lambda: [("AssociationId", s["acl_assoc"]), ("NetworkAclId", s["acl_default"])],
             "A network ACL that subnets use can't be deleted, so the subnet goes back to the default one first.",
             keep(acl_assoc="newAssociationId")),
        Step(D, "DeleteNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Egress", "false")],
             "Removes inbound rule 100. (Deleting the ACL would remove its entries anyway.)"),
        Step(D, "DeleteNetworkAcl", lambda: [("NetworkAclId", s["acl"])]),
        Step(D, "RevokeSecurityGroupEgress", lambda: [("GroupId", s["sg_alb"]), ("SecurityGroupRuleId.1", s["alb_egress_app"])],
             "The two groups refer to each other, so both references go before either group."),
        Step(D, "RevokeSecurityGroupIngress", lambda: [("GroupId", s["sg_app"]), ("SecurityGroupRuleId.1", s["sg_app_rule"])]),
        Step(D, "DeleteSecurityGroup", lambda: [("GroupId", s["sg_app"])]),
        Step(D, "DeleteSecurityGroup", lambda: [("GroupId", s["sg_alb"])]),
        Step(D, "DeleteVpcEndpoints", lambda: [("VpcEndpointId.1", s["vpce"])], "Also removes its routes from both route tables."),
        Step(D, "DeleteVpcPeeringConnection", lambda: [("VpcPeeringConnectionId", s["pcx"])]),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "10.1.0.0/16")],
             "The route to the peer VPC, now that the peering is gone."),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0")],
             "The route to the NAT gateway."),
        Step(D, "ReplaceRouteTableAssociation", lambda: [("AssociationId", s["main_assoc"]), ("RouteTableId", s["rt_main"])],
             "The original main route table becomes main again, so the private one can be deleted."),
        Step(D, "DisassociateRouteTable", lambda: [("AssociationId", s["rt_private_assoc"])],
             "The private subnet falls back to the main route table."),
        Step(D, "DeleteRouteTable", lambda: [("RouteTableId", s["rt_private"])]),
        Step(D, "DeleteNatGateway", lambda: [("NatGatewayId", s["nat"])], "The NAT gateway goes to `deleting`, then `deleted`."),
        Step(D, "DescribeNatGateways", lambda: [("NatGatewayId.1", s["nat"])],
             "A waiter: the Elastic IP stays associated until the NAT gateway is `deleted`.", until=state_is("state", "deleted")),
        Step(D, "ReleaseAddress", lambda: [("AllocationId", s["eip"])], "The Elastic IP goes back to AWS."),
        Step(D, "DisassociateRouteTable", lambda: [("AssociationId", s["rt_public_assoc"])]),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt_public"]), ("DestinationCidrBlock", "0.0.0.0/0")]),
        Step(D, "DeleteRouteTable", lambda: [("RouteTableId", s["rt_public"])]),
        Step(D, "DetachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])]),
        Step(D, "DeleteInternetGateway", lambda: [("InternetGatewayId", s["igw"])]),
        Step(D, "DeleteSubnet", lambda: [("SubnetId", s["subnet_app"])]),
        Step(D, "DeleteSubnet", lambda: [("SubnetId", s["subnet_public"])]),
        Step(D, "DeleteVpc", lambda: [("VpcId", s["vpc"])],
             "Last: its default route table, network ACL and security group go with it."),
        Step(D, "DeleteVpc", lambda: [("VpcId", s["vpc_peer"])]),
        Step(D, "DeleteVpc", lambda: [("VpcId", s["vpc_overlap"])]),
    ]


# ------------------------------------------------------------------------------------------------ vpc-advanced.md

def advanced(s):
    def keep(**paths): return lambda xml: s.update({k: text(xml, tag) for k, tag in paths.items()})

    def ipv6(xml):
        s["ipv6_assoc"], block = text(xml, "associationId"), text(xml, "ipv6CidrBlock")
        s["ipv6_block"] = block
        s["ipv6_subnet"] = block.split("::/")[0] + "::/64"          # the first /64 of the VPC's /56

    token = lambda: str(uuid.uuid4())
    B, SIX, EP, PL, FL, DH, TG, VP, RA, D = ("Set up", "IPv6 and a secondary range", "Interface endpoint", "Managed prefix list",
                                            "Flow logs", "DHCP options", "Transit Gateway", "Site-to-Site VPN",
                                            "Reachability Analyzer", "Delete")
    return [
        Step(B, "CreateVpc", lambda: [("CidrBlock", "10.0.0.0/16")] + tags("vpc", "docs-adv-vpc"),
             "A VPC to build on, as on the main page.", keep(vpc="vpcId")),
        Step(B, "ModifyVpcAttribute", lambda: [("VpcId", s["vpc"]), ("EnableDnsHostnames.Value", "true")],
             "Interface endpoints with private DNS need DNS hostnames."),
        Step(B, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.0.0/24"), ("AvailabilityZone", "us-east-1a")]
             + tags("subnet", "docs-adv-a"), "", keep(subnet="subnetId")),
        Step(B, "CreateInternetGateway", lambda: [], "", keep(igw="internetGatewayId")),
        Step(B, "AttachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])]),
        Step(B, "CreateRouteTable", lambda: [("VpcId", s["vpc"])], "", keep(rt="routeTableId")),
        Step(B, "CreateRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("GatewayId", s["igw"])]),
        Step(B, "AssociateRouteTable", lambda: [("RouteTableId", s["rt"]), ("SubnetId", s["subnet"])], "", keep(rt_assoc="associationId")),
        Step(B, "CreateSecurityGroup", lambda: [("VpcId", s["vpc"]), ("GroupName", "docs-adv"), ("GroupDescription", "advanced demo")],
             "", keep(sg="groupId")),

        Step(SIX, "AssociateVpcCidrBlock", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.1.0.0/16")],
             "A secondary IPv4 range: how a VPC grows when the first range fills up.", keep(cidr2_assoc="associationId")),
        Step(SIX, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.1.0.0/24"), ("AvailabilityZone", "us-east-1a")],
             "A subnet in the secondary range.", keep(subnet2="subnetId")),
        Step(SIX, "AssociateVpcCidrBlock", lambda: [("VpcId", s["vpc"]), ("AmazonProvidedIpv6CidrBlock", "true")],
             "An IPv6 range from Amazon's pool: always a `/56`, and public (IPv6 has no private ranges).", ipv6),
        Step(SIX, "AssociateSubnetCidrBlock", lambda: [("SubnetId", s["subnet"]), ("Ipv6CidrBlock", s["ipv6_subnet"])],
             "IPv6 subnets are always `/64`: here the first `/64` of the VPC's `/56`.", keep(subnet_ipv6_assoc="associationId")),
        Step(SIX, "CreateEgressOnlyInternetGateway", lambda: [("VpcId", s["vpc"])],
             "For IPv6, an egress-only internet gateway does what a NAT gateway does for IPv4: outbound connections only. There's "
             "no address translation, because IPv6 addresses are public.", keep(eigw="egressOnlyInternetGatewayId")),
        Step(SIX, "CreateRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationIpv6CidrBlock", "::/0"),
                                           ("EgressOnlyInternetGatewayId", s["eigw"])],
             "`::/0` is IPv6's \"everything\"."),

        Step(EP, "CreateVpcEndpoint", lambda: [("VpcId", s["vpc"]), ("ServiceName", "com.amazonaws.us-east-1.secretsmanager"),
                                                ("VpcEndpointType", "Interface"), ("SubnetId.1", s["subnet"]),
                                                ("SecurityGroupId.1", s["sg"]), ("PrivateDnsEnabled", "true")],
             "An interface endpoint for Secrets Manager: a network interface in the subnet, guarded by a security group. With "
             "private DNS, `secretsmanager.us-east-1.amazonaws.com` resolves to it from inside the VPC, so SDKs need no change.",
             keep(vpce="vpcEndpointId")),
        Step(EP, "DescribeVpcEndpoints", lambda: [("VpcEndpointId.1", s["vpce"])],
             "A waiter for `available`.", until=state_is("state", "available")),

        Step(PL, "CreateManagedPrefixList", lambda: [("PrefixListName", "docs-offices"), ("MaxEntries", "5"), ("AddressFamily", "IPv4"),
                                                      ("Entry.1.Cidr", "203.0.113.0/24"), ("Entry.1.Description", "London office")],
             "A named list of address ranges, usable in security groups and route tables. Changing the list changes every rule "
             "that uses it.", keep(pl="prefixListId")),
        Step(PL, "DescribeManagedPrefixLists", lambda: [("PrefixListId.1", s["pl"])],
             "A waiter: a prefix list can't be changed until it's `create-complete`.", until=state_is("state", "create-complete")),
        Step(PL, "ModifyManagedPrefixList", lambda: [("PrefixListId", s["pl"]), ("CurrentVersion", "1"),
                                                      ("AddEntry.1.Cidr", "198.51.100.0/24"), ("AddEntry.1.Description", "Paris office")],
             "Adds an entry. `CurrentVersion` guards against two editors overwriting each other."),
        Step(PL, "DescribeManagedPrefixLists", lambda: [("PrefixListId.1", s["pl"])],
             "Waits for `modify-complete`: version 2.", until=state_is("state", "modify-complete")),
        Step(PL, "GetManagedPrefixListEntries", lambda: [("PrefixListId", s["pl"])], "Both offices."),
        Step(PL, "AuthorizeSecurityGroupIngress", lambda: [("GroupId", s["sg"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                            ("IpPermissions.1.FromPort", "22"), ("IpPermissions.1.ToPort", "22"),
                                                            ("IpPermissions.1.PrefixListIds.1.PrefixListId", s["pl"])],
             "SSH from the offices: one rule, whatever the list contains.", keep(sg_pl_rule="securityGroupRuleId")),

        Step(FL, "CreateBucket", note="Flow logs need a destination: an S3 bucket (an S3 `PUT`, not an EC2 call).",
             s3=("PUT", "/docs-flow-logs")),
        Step(FL, "CreateFlowLogs", lambda: [("ResourceType", "VPC"), ("ResourceId.1", s["vpc"]), ("TrafficType", "ALL"),
                                             ("LogDestinationType", "s3"), ("LogDestination", "arn:aws:s3:::docs-flow-logs")],
             "Records accepted and rejected traffic for the whole VPC. Errors per resource come back inside a `200` response, in "
             "`unsuccessful`, so check it.", lambda xml: s.update(flow=texts(xml, "item")[0])),
        Step(FL, "DescribeFlowLogs", lambda: [("FlowLogId.1", s["flow"])], ""),

        Step(DH, "CreateDhcpOptions", lambda: [("DhcpConfiguration.1.Key", "domain-name"), ("DhcpConfiguration.1.Value.1", "corp.example.com"),
                                                ("DhcpConfiguration.2.Key", "domain-name-servers"),
                                                ("DhcpConfiguration.2.Value.1", "AmazonProvidedDNS")],
             "What instances get from DHCP: here a search domain, with Amazon's resolver.", keep(dopt="dhcpOptionsId")),
        Step(DH, "AssociateDhcpOptions", lambda: [("DhcpOptionsId", s["dopt"]), ("VpcId", s["vpc"])],
             "One DHCP options set per VPC. A set can't be changed, only replaced."),

        Step(TG, "CreateTransitGateway", lambda: [("Description", "docs hub"), ("Options.DefaultRouteTableAssociation", "disable"),
                                                   ("Options.DefaultRouteTablePropagation", "disable")],
             "A regional hub. Default association and propagation are off here, so the routing below is explicit.",
             keep(tgw="transitGatewayId")),
        Step(TG, "DescribeTransitGateways", lambda: [("TransitGatewayIds.1", s["tgw"])], "A waiter for `available`.",
             until=state_is("state", "available")),
        Step(TG, "CreateTransitGatewayVpcAttachment", lambda: [("TransitGatewayId", s["tgw"]), ("VpcId", s["vpc"]), ("SubnetIds.1", s["subnet"])],
             "Attaches the VPC, through a network interface in one subnet per AZ.", keep(attach="transitGatewayAttachmentId")),
        Step(TG, "DescribeTransitGatewayVpcAttachments", lambda: [("TransitGatewayAttachmentIds.1", s["attach"])], "A waiter for `available`.",
             until=state_is("state", "available")),
        Step(TG, "CreateTransitGatewayRouteTable", lambda: [("TransitGatewayId", s["tgw"])], "", keep(tgw_rt="transitGatewayRouteTableId")),
        Step(TG, "DescribeTransitGatewayRouteTables", lambda: [("TransitGatewayRouteTableIds.1", s["tgw_rt"])], "A waiter for `available`.",
             until=state_is("state", "available")),
        Step(TG, "AssociateTransitGatewayRouteTable", lambda: [("TransitGatewayRouteTableId", s["tgw_rt"]),
                                                                ("TransitGatewayAttachmentId", s["attach"])],
             "Traffic arriving from the VPC is routed with this table."),
        Step(TG, "CreateTransitGatewayRoute", lambda: [("DestinationCidrBlock", "10.0.0.0/16"), ("TransitGatewayRouteTableId", s["tgw_rt"]),
                                                        ("TransitGatewayAttachmentId", s["attach"])],
             "A route on the transit gateway: this VPC's range is reached through its attachment."),
        Step(TG, "CreateRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "172.16.0.0/12"), ("TransitGatewayId", s["tgw"])],
             "And in the VPC: other networks (here `172.16.0.0/12`) go to the transit gateway."),

        Step(VP, "CreateCustomerGateway", lambda: [("Type", "ipsec.1"), ("BgpAsn", "65000"), ("IpAddress", "203.0.113.10")],
             "Describes your side: the office router's public IP and BGP number.", keep(cgw="customerGatewayId")),
        Step(VP, "CreateVpnGateway", lambda: [("Type", "ipsec.1")], "The AWS side, attached to the VPC.", keep(vgw="vpnGatewayId")),
        Step(VP, "AttachVpnGateway", lambda: [("VpcId", s["vpc"]), ("VpnGatewayId", s["vgw"])]),
        Step(VP, "CreateVpnConnection", lambda: [("Type", "ipsec.1"), ("CustomerGatewayId", s["cgw"]), ("VpnGatewayId", s["vgw"]),
                                                  ("Options.StaticRoutesOnly", "true")],
             "Two IPsec tunnels between them. The response includes each tunnel's pre-shared key and a configuration for your "
             "router; both are redacted here.", keep(vpn="vpnConnectionId")),
        Step(VP, "DescribeVpnConnections", lambda: [("VpnConnectionId.1", s["vpn"])], "A waiter for `available`.",
             until=lambda xml: (text(xml, "state") or "") == "available"),
        Step(VP, "CreateVpnConnectionRoute", lambda: [("VpnConnectionId", s["vpn"]), ("DestinationCidrBlock", "192.168.0.0/16")],
             "With static routing, AWS needs to be told the office's range."),
        Step(VP, "CreateRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "192.168.0.0/16"), ("GatewayId", s["vgw"])],
             "And the VPC side: the office's range goes to the VPN gateway. (`EnableVgwRoutePropagation` adds the routes a VPN "
             "gateway knows to a route table automatically, which matters with BGP, where they change.)"),

        Step(RA, "RunInstances", lambda: [("ImageId", "ami-0000000000000003c"), ("InstanceType", "t3.micro"), ("MinCount", "1"),
                                           ("MaxCount", "1"), ("SubnetId", s["subnet"]), ("SecurityGroupId.1", s["sg"])],
             "Something to reach.", keep(instance="instanceId")),
        Step(RA, "DescribeInstances", lambda: [("InstanceId.1", s["instance"])], "A waiter for `running`.",
             until=state_is("name", "running")),
        Step(RA, "CreateNetworkInsightsPath", lambda: [("Source", s["igw"]), ("Destination", s["instance"]), ("Protocol", "tcp"),
                                                        ("DestinationPort", "22"), ("ClientToken", token())],
             "The question to answer: can SSH get from the internet gateway to the instance? `ClientToken` is an idempotency token: "
             "SDKs fill it in themselves (it's `@idempotencyToken` in the Smithy model), but a raw request must send one.",
             keep(path="networkInsightsPathId")),
        Step(RA, "StartNetworkInsightsAnalysis", lambda: [("NetworkInsightsPathId", s["path"]), ("ClientToken", token())],
             "Analyses the configuration (routes, gateways, security groups, ACLs) without sending any traffic.",
             keep(analysis="networkInsightsAnalysisId")),
        Step(RA, "DescribeNetworkInsightsAnalyses", lambda: [("NetworkInsightsAnalysisId.1", s["analysis"])],
             "A waiter for the analysis to finish. The answer is in `networkPathFound`: `true`, followed by the hops on the way to the "
             "instance (cut short here).",
             until=lambda xml: (text(xml, "status") or "") in ("succeeded", "failed")),

        Step(D, "DeleteNetworkInsightsAnalysis", lambda: [("NetworkInsightsAnalysisId", s["analysis"])]),
        Step(D, "DeleteNetworkInsightsPath", lambda: [("NetworkInsightsPathId", s["path"])]),
        Step(D, "TerminateInstances", lambda: [("InstanceId.1", s["instance"])]),
        Step(D, "DescribeInstances", lambda: [("InstanceId.1", s["instance"])], "A waiter for `terminated`.",
             until=state_is("name", "terminated")),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "192.168.0.0/16")]),
        Step(D, "DeleteVpnConnection", lambda: [("VpnConnectionId", s["vpn"])], "Its routes go with it."),
        Step(D, "DetachVpnGateway", lambda: [("VpcId", s["vpc"]), ("VpnGatewayId", s["vgw"])]),
        Step(D, "DeleteVpnGateway", lambda: [("VpnGatewayId", s["vgw"])]),
        Step(D, "DeleteCustomerGateway", lambda: [("CustomerGatewayId", s["cgw"])]),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "172.16.0.0/12")]),
        Step(D, "DeleteTransitGatewayRoute", lambda: [("DestinationCidrBlock", "10.0.0.0/16"), ("TransitGatewayRouteTableId", s["tgw_rt"])]),
        Step(D, "DisassociateTransitGatewayRouteTable", lambda: [("TransitGatewayRouteTableId", s["tgw_rt"]),
                                                                  ("TransitGatewayAttachmentId", s["attach"])],
             "The association goes to `disassociating` first."),
        Step(D, "GetTransitGatewayRouteTableAssociations", lambda: [("TransitGatewayRouteTableId", s["tgw_rt"])],
             "A waiter: a route table with associations can't be deleted (`IncorrectState`), even one still disassociating.",
             until=lambda xml: not texts(xml, "state")),
        Step(D, "DeleteTransitGatewayRouteTable", lambda: [("TransitGatewayRouteTableId", s["tgw_rt"])]),
        Step(D, "DeleteTransitGatewayVpcAttachment", lambda: [("TransitGatewayAttachmentId", s["attach"])]),
        Step(D, "DescribeTransitGatewayVpcAttachments", lambda: [("TransitGatewayAttachmentIds.1", s["attach"])],
             "A waiter: the transit gateway can't be deleted while it has attachments.", until=state_is("state", "deleted")),
        Step(D, "DeleteTransitGateway", lambda: [("TransitGatewayId", s["tgw"])]),
        Step(D, "AssociateDhcpOptions", lambda: [("DhcpOptionsId", "default"), ("VpcId", s["vpc"])],
             "Back to the default DHCP options, so the custom set can be deleted."),
        Step(D, "DeleteDhcpOptions", lambda: [("DhcpOptionsId", s["dopt"])]),
        Step(D, "DeleteFlowLogs", lambda: [("FlowLogId.1", s["flow"])]),
        Step(D, "ListObjectsV2", note="The flow log delivered objects meanwhile, and a bucket that isn't empty can't be deleted "
             "(`BucketNotEmpty`).", s3=("GET", "/docs-flow-logs?list-type=2"), after=lambda xml: s.update(objects=texts(xml, "Key"))),
        Step(D, "DeleteObjects", s3=("POST", "/docs-flow-logs?delete="), s3_body=lambda: "<Delete><Quiet>true</Quiet>" + "".join(
             f"<Object><Key>{key}</Key></Object>" for key in s["objects"]) + "</Delete>"),
        Step(D, "DeleteBucket", s3=("DELETE", "/docs-flow-logs")),
        Step(D, "RevokeSecurityGroupIngress", lambda: [("GroupId", s["sg"]), ("SecurityGroupRuleId.1", s["sg_pl_rule"])],
             "A prefix list that a rule uses can't be deleted."),
        Step(D, "DeleteManagedPrefixList", lambda: [("PrefixListId", s["pl"])]),
        Step(D, "DeleteVpcEndpoints", lambda: [("VpcEndpointId.1", s["vpce"])]),
        Step(D, "DescribeVpcEndpoints", lambda: [("VpcEndpointId.1", s["vpce"])],
             "A waiter: the endpoint's network interface holds the subnet and the security group until it's gone. Here the "
             "answer is `InvalidVpcEndpointId.NotFound`, which is what the waiter waits for.",
             until=state_is("state", "deleted"), gone="InvalidVpcEndpointId.NotFound"),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationIpv6CidrBlock", "::/0")]),
        Step(D, "DeleteEgressOnlyInternetGateway", lambda: [("EgressOnlyInternetGatewayId", s["eigw"])]),
        Step(D, "DisassociateSubnetCidrBlock", lambda: [("AssociationId", s["subnet_ipv6_assoc"])]),
        Step(D, "DisassociateVpcCidrBlock", lambda: [("AssociationId", s["ipv6_assoc"])],
             "The IPv6 range, now that no subnet uses it."),
        Step(D, "DeleteSubnet", lambda: [("SubnetId", s["subnet2"])]),
        Step(D, "DisassociateVpcCidrBlock", lambda: [("AssociationId", s["cidr2_assoc"])],
             "And the secondary range. The first range can't be removed: it lives as long as the VPC."),
        Step(D, "DeleteSecurityGroup", lambda: [("GroupId", s["sg"])]),
        Step(D, "DisassociateRouteTable", lambda: [("AssociationId", s["rt_assoc"])]),
        Step(D, "DeleteRoute", lambda: [("RouteTableId", s["rt"]), ("DestinationCidrBlock", "0.0.0.0/0")]),
        Step(D, "DeleteRouteTable", lambda: [("RouteTableId", s["rt"])]),
        Step(D, "DetachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])]),
        Step(D, "DeleteInternetGateway", lambda: [("InternetGatewayId", s["igw"])]),
        Step(D, "DeleteSubnet", lambda: [("SubnetId", s["subnet"])]),
        Step(D, "DeleteVpc", lambda: [("VpcId", s["vpc"])]),
    ]


LIFECYCLES = {"basic": basic, "advanced": advanced}

# ------------------------------------------------------------------------------------------------ running, checking, writing


def outcome(step, resp):
    code = None if 200 <= resp["status"] < 300 else rc.error_code(resp)
    if step.expect: ok = code == step.expect
    elif step.gone: ok = code in (None, step.gone)
    else: ok = code is None
    return ok, code


def run_lifecycle(name):
    state, results = {}, []
    for n, step in enumerate(LIFECYCLES[name](state), 1):
        method, target, headers, body, resp = run(step)
        ok, code = outcome(step, resp)
        if ok and step.after and not step.expect: step.after(resp["body"].decode())
        wait = f"  (waited {step.waited:.0f}s)" if step.until else ""
        print(f"{name:8} {n:3}. {step.group[:18]:18} {step.action:40} {resp['status']} {code or ''}"
              f"{'' if ok else '   <-- expected ' + (step.expect or '2xx')}{wait}")
        results.append((n, step, (method, target, headers, body, resp), ok, code))
    return results


def section(name, results, version):
    today = datetime.date.today().isoformat()
    n = len(results)
    out = [f"Every request and response below was sent to and returned by AWS Emulator {version} at `https://127.0.0.1:9297` on "
           f"{today}, by [scripts/capture-vpc-docs.py](../../scripts/capture-vpc-docs.py), in this order: {n} calls, each using "
           f"the ids earlier responses returned. They're signed with SigV4 for `us-east-1` (signing name `ec2`, or `s3` for the "
           f"bucket); the access key and signatures are replaced with placeholders, and bodies are pretty-printed (on the wire a "
           f"form body is one `&`-joined line). Steps marked **waiter** polled a `Describe` call every second until the state "
           f"was reached, as `aws ec2 wait` does; only the last poll is shown. Steps marked **expected error** must fail: they "
           f"show a rule AWS enforces. See [Calling the emulator](../aws-emulator/ec2.md#calling-the-emulator) to send them "
           f"yourself.\n"]
    group = None
    for i, step, ex, ok, code in results:
        if step.group != group:
            out.append(f"### {step.group}\n")
            group = step.group
        marks = []
        if step.until: marks.append(f"**waiter**, {step.waited:.0f} s")
        if step.expect: marks.append(f"**expected error** `{step.expect}`")
        note = (" ".join(f"({m})" for m in marks) + " " if marks else "") + step.note
        req, res = render(*ex)
        out.append(f"#### {i}. {step.action}\n\n" + (f"{note.strip()}\n\n" if note.strip() else "") +
                   f"**Request**\n\n```http\n{req}\n```\n\n**Response**\n\n```http\n{res}\n```\n")
    return f"{BEGIN}\n" + "\n".join(out) + f"{END}"


PAGE_EXCHANGE = re.compile(r"^#### (\d+)\. (\w+)\n.*?\*\*Response\*\*\n\n```http\nHTTP/1\.1 (\d{3}) [^\n]*\n(.*?)```", re.S | re.M)


def check(name, results):
    """Compares each step's action, status and error code with what the page shows."""
    page = PAGES[name].read_text()
    m = re.search(re.escape(BEGIN) + r"(.*?)" + re.escape(END), page, re.S)
    shown = {}
    for n, action, status, rest in PAGE_EXCHANGE.findall(m.group(1) if m else ""):
        code = re.search(r"<Code>([^<]+)</Code>", rest)
        shown[int(n)] = (action, int(status), code.group(1) if code and not status.startswith("2") else None)
    diffs = []
    for i, step, ex, ok, code in results:
        now = (step.action, ex[-1]["status"], code)
        if shown.get(i) != now: diffs.append(f"  {i}. page {shown.get(i)}  now {now}")
    if len(shown) != len(results): diffs.append(f"  the page shows {len(shown)} calls, the lifecycle has {len(results)}")
    print(f"{name}: " + ("matches the page" if not diffs else f"{len(diffs)} differences:\n" + "\n".join(diffs)))
    return not diffs


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--page", choices=["basic", "advanced", "all"], default="all")
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--check", action="store_true")
    ap.add_argument("--emulator-version")
    a = ap.parse_args()
    if a.write and not a.emulator_version: sys.exit("--write needs --emulator-version")
    rc.load_credentials()
    all_ok = True
    for name in (["basic", "advanced"] if a.page == "all" else [a.page]):
        results = run_lifecycle(name)
        failed = [r for r in results if not r[3]]
        print(f"{name}: {len(results)} calls, {len(failed)} not as expected")
        all_ok &= not failed
        if a.check: all_ok &= check(name, results)
        if a.write:
            if failed: sys.exit(f"{name}: not writing, {len(failed)} calls didn't behave as expected")
            page = PAGES[name].read_text()
            if BEGIN not in page: sys.exit(f"{PAGES[name]} has no {BEGIN!r} marker")
            page = re.sub(re.escape(BEGIN) + r".*?" + re.escape(END), lambda _: section(name, results, a.emulator_version), page, flags=re.S)
            PAGES[name].write_text(page)
            print(f"wrote {PAGES[name]}")
    sys.exit(0 if all_ok else 1)


if __name__ == "__main__":
    main()
