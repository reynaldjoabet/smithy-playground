#!/usr/bin/env python3
"""Captures the "Every call against the emulator" section of docs/aws-networking/vpc.md.

Runs a full VPC lifecycle against a running AWS Emulator (https://127.0.0.1:9297): create every resource
the page describes, update the ones that can change, inspect a few, then delete everything in dependency
order. Later calls use the ids earlier responses returned. Each exchange is shown exactly as it went over
the wire, redacted and pretty-printed the same way as docs/aws-emulator (it reuses the signing, sending,
formatting and redaction of scripts/recapture-emulator-docs.py).

Start from an emulator that has just started, so ids and counts are stable:

  docker restart <container>
  scripts/capture-vpc-docs.py                                         # run, and print each status
  scripts/capture-vpc-docs.py --write --emulator-version 1.0.629      # also rewrite the page section

Needs only the Python standard library.
"""
import argparse, datetime, http.client, importlib.util, re, sys, urllib.parse
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PAGE = ROOT / "docs" / "aws-networking" / "vpc.md"
BEGIN, END = "<!-- BEGIN captured calls: scripts/capture-vpc-docs.py -->", "<!-- END captured calls -->"

spec = importlib.util.spec_from_file_location("recapture", ROOT / "scripts" / "recapture-emulator-docs.py")
rc = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rc)


class Redaction:
    real_secrets: set = set()


# ------------------------------------------------------------------------------------------------ calling EC2

def text(xml, tag):
    """The first element with this local name, anywhere in the response."""
    for e in ET.fromstring(xml).iter():
        if e.tag.split("}")[-1] == tag: return e.text
    return None


def items(xml, tag):
    """Every element with this local name, as {child local name: text} for its direct children."""
    return [{c.tag.split("}")[-1]: c.text for c in e} for e in ET.fromstring(xml).iter() if e.tag.split("}")[-1] == tag]


def call(action, params):
    form = [("Action", action), ("Version", "2016-11-15")] + params
    body = "&".join(f"{k}={urllib.parse.quote(str(v), safe='')}" for k, v in form).encode()
    headers = rc.sign("POST", "/", [("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")], body, "ec2",
                      datetime.datetime.now(datetime.timezone.utc))
    conn = http.client.HTTPSConnection(rc.HOST, rc.PORT, context=rc.CTX)
    try: resp = rc.send(conn, "POST", "/", headers, body)
    finally: conn.close()
    return headers, body.decode(), resp


def render(headers, body, resp):
    st = Redaction()
    req = ["POST / HTTP/1.1"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in headers]
    req_text = rc.redact_text("\n".join(req) + "\n\n" + rc.pretty(body, "application/x-www-form-urlencoded"), st)
    ct = next((v for k, v in resp["headers"] if k.lower() == "content-type"), "")
    out = [f"{resp['version']} {resp['status']} {resp['reason']}"] + [f"{k}: {rc.redact_header(k, v)}" for k, v in resp["headers"]]
    rb = resp["body"].decode("utf-8", "replace")
    resp_text = rc.redact_text("\n".join(out) + ("\n\n" + rc.truncate(rc.pretty(rb, ct), 60) if rb else ""), st)
    return req_text, resp_text


# ------------------------------------------------------------------------------------------------ the lifecycle

def tags(kind, name):
    return [("TagSpecification.1.ResourceType", kind), ("TagSpecification.1.Tag.1.Key", "Name"),
            ("TagSpecification.1.Tag.1.Value", name)]


def steps(s):
    """(group, action, params, note, after) in order. `params` and `note` may read state `s`; `after(xml)`
    stores the ids a response returned. Lambdas, because each step needs ids from earlier ones."""
    def keep(**paths):
        return lambda xml: s.update({k: text(xml, tag) for k, tag in paths.items()})

    def nacl_assoc(xml):
        for a in items(xml, "item"):
            if a.get("subnetId") == s["subnet_public"] and a.get("networkAclAssociationId"):
                s["acl_assoc"], s["acl_default"] = a["networkAclAssociationId"], a["networkAclId"]

    C, U, R, D = "Create", "Update", "Inspect", "Delete"
    return [
        (C, "CreateVpc", lambda: [("CidrBlock", "10.0.0.0/16")] + tags("vpc", "docs-vpc"),
         "The VPC and its address range. EC2 also creates its main route table, default network ACL and default security group.",
         keep(vpc="vpcId")),
        (C, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.0.0/24"), ("AvailabilityZone", "us-east-1a")]
         + tags("subnet", "docs-public-a"), "The public subnet. Nothing makes it public yet: that's the route table's job.",
         keep(subnet_public="subnetId")),
        (C, "CreateSubnet", lambda: [("VpcId", s["vpc"]), ("CidrBlock", "10.0.10.0/24"), ("AvailabilityZone", "us-east-1a")]
         + tags("subnet", "docs-app-a"), "The private subnet, for application servers.", keep(subnet_app="subnetId")),
        (C, "CreateInternetGateway", lambda: tags("internet-gateway", "docs-igw"),
         "An internet gateway exists on its own until it's attached to a VPC.", keep(igw="internetGatewayId")),
        (C, "AttachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])],
         "One internet gateway per VPC.", None),
        (C, "CreateRouteTable", lambda: [("VpcId", s["vpc"])] + tags("route-table", "docs-rt-public"),
         "A route table for the public subnet. It starts with only the `local` route.", keep(rt_public="routeTableId")),
        (C, "CreateRoute", lambda: [("RouteTableId", s["rt_public"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("GatewayId", s["igw"])],
         "The route that makes a subnet public: everything that isn't local goes to the internet gateway.", None),
        (C, "AssociateRouteTable", lambda: [("RouteTableId", s["rt_public"]), ("SubnetId", s["subnet_public"])],
         "Now the subnet is public. The association id is needed to undo it.", keep(rt_public_assoc="associationId")),
        (C, "AllocateAddress", lambda: [("Domain", "vpc")],
         "An Elastic IP for the NAT gateway.", keep(eip="allocationId")),
        (C, "CreateNatGateway", lambda: [("SubnetId", s["subnet_public"]), ("AllocationId", s["eip"])] + tags("natgateway", "docs-nat-a"),
         "The NAT gateway goes in the *public* subnet, with the Elastic IP.", keep(nat="natGatewayId")),
        (C, "CreateRouteTable", lambda: [("VpcId", s["vpc"])] + tags("route-table", "docs-rt-private-a"),
         "A route table for the private subnet.", keep(rt_private="routeTableId")),
        (C, "CreateRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0"), ("NatGatewayId", s["nat"])],
         "The private subnet's internet traffic goes to the NAT gateway.", None),
        (C, "AssociateRouteTable", lambda: [("RouteTableId", s["rt_private"]), ("SubnetId", s["subnet_app"])],
         "The private subnet uses it.", keep(rt_private_assoc="associationId")),
        (C, "CreateVpcEndpoint", lambda: [("VpcId", s["vpc"]), ("ServiceName", "com.amazonaws.us-east-1.s3"), ("VpcEndpointType", "Gateway"),
                                           ("RouteTableId.1", s["rt_private"])],
         "A gateway endpoint for S3: it adds a route for S3's prefix list to the private route table.", keep(vpce="vpcEndpointId")),
        (C, "CreateSecurityGroup", lambda: [("VpcId", s["vpc"]), ("GroupName", "docs-alb"), ("GroupDescription", "load balancer")],
         "The load balancer's security group.", keep(sg_alb="groupId")),
        (C, "CreateSecurityGroup", lambda: [("VpcId", s["vpc"]), ("GroupName", "docs-app"), ("GroupDescription", "app tasks")],
         "The application's security group.", keep(sg_app="groupId")),
        (C, "AuthorizeSecurityGroupIngress", lambda: [("GroupId", s["sg_alb"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                       ("IpPermissions.1.FromPort", "443"), ("IpPermissions.1.ToPort", "443"),
                                                       ("IpPermissions.1.IpRanges.1.CidrIp", "0.0.0.0/0"),
                                                       ("IpPermissions.1.IpRanges.1.Description", "HTTPS from anywhere")],
         "HTTPS from anywhere to the load balancer.", None),
        (C, "AuthorizeSecurityGroupIngress", lambda: [("GroupId", s["sg_app"]), ("IpPermissions.1.IpProtocol", "tcp"),
                                                       ("IpPermissions.1.FromPort", "8080"), ("IpPermissions.1.ToPort", "8080"),
                                                       ("IpPermissions.1.Groups.1.GroupId", s["sg_alb"]),
                                                       ("IpPermissions.1.Groups.1.Description", "from the load balancer")],
         "Port 8080 on the app, from members of the load balancer's group: a rule that names a group, not addresses.",
         keep(sg_app_rule="securityGroupRuleId")),
        (C, "CreateNetworkAcl", lambda: [("VpcId", s["vpc"])] + tags("network-acl", "docs-acl-public"),
         "A custom network ACL. Until it has entries, it denies everything.", keep(acl="networkAclId")),
        (C, "CreateNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                               ("Egress", "false"), ("CidrBlock", "0.0.0.0/0"), ("PortRange.From", "443"), ("PortRange.To", "443")],
         "Inbound rule 100: allow HTTPS. Protocol 6 is TCP.", None),
        (C, "CreateNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                               ("Egress", "true"), ("CidrBlock", "0.0.0.0/0"), ("PortRange.From", "1024"), ("PortRange.To", "65535")],
         "Outbound rule 100: the replies, to the clients' ephemeral ports. A network ACL is stateless, so it needs this.", None),
        (C, "CreateVpc", lambda: [("CidrBlock", "10.1.0.0/16")] + tags("vpc", "docs-vpc-peer"),
         "A second VPC, with a range that doesn't overlap, to peer with.", keep(vpc_peer="vpcId")),
        (C, "CreateVpcPeeringConnection", lambda: [("VpcId", s["vpc"]), ("PeerVpcId", s["vpc_peer"])],
         "Asks to peer the two VPCs. It stays `pending-acceptance` until the other side accepts.", keep(pcx="vpcPeeringConnectionId")),
        (C, "AcceptVpcPeeringConnection", lambda: [("VpcPeeringConnectionId", s["pcx"])],
         "The peer VPC's owner (here the same account) accepts.", None),
        (C, "CreateRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "10.1.0.0/16"),
                                     ("VpcPeeringConnectionId", s["pcx"])],
         "Traffic for the other VPC's range goes over the peering connection. (The other VPC needs the reverse route.)", None),

        (U, "ModifyVpcAttribute", lambda: [("VpcId", s["vpc"]), ("EnableDnsHostnames.Value", "true")],
         "Turns on DNS hostnames for instances. One attribute per call.", None),
        (U, "ModifySubnetAttribute", lambda: [("SubnetId", s["subnet_public"]), ("MapPublicIpOnLaunch.Value", "true")],
         "Instances launched in the public subnet get a public IPv4 address automatically.", None),
        (U, "CreateTags", lambda: [("ResourceId.1", s["subnet_app"]), ("Tag.1.Key", "Tier"), ("Tag.1.Value", "app")],
         "Tags are how most resources are renamed or labelled after creation.", None),
        (U, "ModifySecurityGroupRules", lambda: [("GroupId", s["sg_app"]), ("SecurityGroupRule.1.SecurityGroupRuleId", s["sg_app_rule"]),
                                                  ("SecurityGroupRule.1.SecurityGroupRule.IpProtocol", "tcp"),
                                                  ("SecurityGroupRule.1.SecurityGroupRule.FromPort", "8443"),
                                                  ("SecurityGroupRule.1.SecurityGroupRule.ToPort", "8443"),
                                                  ("SecurityGroupRule.1.SecurityGroupRule.ReferencedGroupId", s["sg_alb"]),
                                                  ("SecurityGroupRule.1.SecurityGroupRule.Description", "TLS from the load balancer")],
         "Changes the existing rule, by its rule id, from port 8080 to 8443.", None),
        (U, "ReplaceNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Protocol", "6"), ("RuleAction", "allow"),
                                                ("Egress", "false"), ("CidrBlock", "203.0.113.0/24"), ("PortRange.From", "443"), ("PortRange.To", "443")],
         "Changes inbound rule 100 in place: HTTPS only from 203.0.113.0/24.", None),
        (U, "DescribeNetworkAcls", lambda: [("Filter.1.Name", "association.subnet-id"), ("Filter.1.Value.1", s["subnet_public"])],
         "Every subnet is associated with a network ACL, the default one until you change it. This finds the association id.",
         nacl_assoc),
        (U, "ReplaceNetworkAclAssociation", lambda: [("AssociationId", s["acl_assoc"]), ("NetworkAclId", s["acl"])],
         "Moves the public subnet from the default network ACL to the custom one. The answer is a new association id.",
         keep(acl_assoc="newAssociationId")),
        (U, "ModifyVpcEndpoint", lambda: [("VpcEndpointId", s["vpce"]), ("AddRouteTableId.1", s["rt_public"])],
         "Adds the S3 route to the public route table too.", None),

        (R, "DescribeRouteTables", lambda: [("RouteTableId.1", s["rt_private"])],
         "The private route table now: `local`, the NAT gateway, the peering connection and the S3 prefix list.", None),
        (R, "DescribeSecurityGroupRules", lambda: [("Filter.1.Name", "group-id"), ("Filter.1.Value.1", s["sg_app"])],
         "The app group's rules: the modified ingress rule, and the default allow-all egress rule.", None),

        (D, "ReplaceNetworkAclAssociation", lambda: [("AssociationId", s["acl_assoc"]), ("NetworkAclId", s["acl_default"])],
         "A network ACL that subnets use can't be deleted, so the subnet goes back to the default one first.",
         keep(acl_assoc="newAssociationId")),
        (D, "DeleteNetworkAclEntry", lambda: [("NetworkAclId", s["acl"]), ("RuleNumber", "100"), ("Egress", "false")],
         "Removes inbound rule 100. (Deleting the ACL would remove its entries anyway.)", None),
        (D, "DeleteNetworkAcl", lambda: [("NetworkAclId", s["acl"])], "", None),
        (D, "RevokeSecurityGroupIngress", lambda: [("GroupId", s["sg_app"]), ("SecurityGroupRuleId.1", s["sg_app_rule"])],
         "Removes a rule by its id. The app group refers to the load balancer's group, which can't be deleted while it's referred to.", None),
        (D, "DeleteSecurityGroup", lambda: [("GroupId", s["sg_app"])], "", None),
        (D, "DeleteSecurityGroup", lambda: [("GroupId", s["sg_alb"])], "", None),
        (D, "DeleteVpcEndpoints", lambda: [("VpcEndpointId.1", s["vpce"])], "Also removes its routes from both route tables.", None),
        (D, "DeleteVpcPeeringConnection", lambda: [("VpcPeeringConnectionId", s["pcx"])], "", None),
        (D, "DeleteRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "10.1.0.0/16")],
         "The route to the peer VPC, now that the peering is gone.", None),
        (D, "DeleteRoute", lambda: [("RouteTableId", s["rt_private"]), ("DestinationCidrBlock", "0.0.0.0/0")],
         "The route to the NAT gateway.", None),
        (D, "DisassociateRouteTable", lambda: [("AssociationId", s["rt_private_assoc"])],
         "The private subnet falls back to the main route table.", None),
        (D, "DeleteRouteTable", lambda: [("RouteTableId", s["rt_private"])], "", None),
        (D, "DeleteNatGateway", lambda: [("NatGatewayId", s["nat"])],
         "On AWS this takes a minute or so (`deleting`, then `deleted`), and the Elastic IP stays associated until then.", None),
        (D, "ReleaseAddress", lambda: [("AllocationId", s["eip"])], "The Elastic IP goes back to AWS.", None),
        (D, "DisassociateRouteTable", lambda: [("AssociationId", s["rt_public_assoc"])], "", None),
        (D, "DeleteRoute", lambda: [("RouteTableId", s["rt_public"]), ("DestinationCidrBlock", "0.0.0.0/0")], "", None),
        (D, "DeleteRouteTable", lambda: [("RouteTableId", s["rt_public"])], "", None),
        (D, "DetachInternetGateway", lambda: [("InternetGatewayId", s["igw"]), ("VpcId", s["vpc"])],
         "An attached internet gateway can't be deleted.", None),
        (D, "DeleteInternetGateway", lambda: [("InternetGatewayId", s["igw"])], "", None),
        (D, "DeleteSubnet", lambda: [("SubnetId", s["subnet_app"])], "", None),
        (D, "DeleteSubnet", lambda: [("SubnetId", s["subnet_public"])], "", None),
        (D, "DeleteVpc", lambda: [("VpcId", s["vpc"])],
         "Last: a VPC can't be deleted while anything is in it. Its main route table, default ACL and default group go with it.", None),
        (D, "DeleteVpc", lambda: [("VpcId", s["vpc_peer"])], "", None),
    ]


GROUP_INTRO = {
    "Create": "Everything in the big picture, for one Availability Zone, plus a peering connection to a second VPC.",
    "Update": "Changing resources in place: attributes, tags, a security group rule, a network ACL rule and its association, and an endpoint.",
    "Inspect": "Two reads, to show the state the earlier calls built.",
    "Delete": "Tear-down in dependency order: each call removes something nothing else still needs.",
}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--emulator-version")
    a = ap.parse_args()
    if a.write and not a.emulator_version: sys.exit("--write needs --emulator-version")
    rc.load_credentials()
    state, out, group, n, failures = {}, [], None, 0, 0
    for g, action, params, note, after in steps(state):
        headers, body, resp = call(action, params())
        n += 1
        ok = 200 <= resp["status"] < 300
        failures += not ok
        print(f"{n:2}. {g:7} {action:32} {resp['status']} {'' if ok else rc.error_code(resp)}")
        if ok and after: after(resp["body"].decode())
        if g != group:
            out.append(f"### {g}\n\n{GROUP_INTRO[g]}\n")
            group = g
        req, res = render(headers, body, resp)
        out.append(f"#### {n}. {action}\n\n" + (f"{note}\n\n" if note else "") +
                   f"**Request**\n\n```http\n{req}\n```\n\n**Response**\n\n```http\n{res}\n```\n")
    print(f"{n} calls, {failures} not 2xx")
    if a.write:
        today = datetime.date.today().isoformat()
        head = (f"Every request and response below was sent to and returned by AWS Emulator {a.emulator_version} at "
                f"`https://127.0.0.1:9297` on {today}, by [scripts/capture-vpc-docs.py](../../scripts/capture-vpc-docs.py), in "
                f"this order: {n} calls, each using the ids earlier responses returned. They're signed with SigV4 for "
                f"`us-east-1` and signing name `ec2`; the access key and signatures are replaced with placeholders, and "
                f"bodies are pretty-printed (on the wire a form body is one `&`-joined line). See [Calling the emulator]"
                f"(../aws-emulator/ec2.md#calling-the-emulator) to send them yourself.\n")
        section = f"{BEGIN}\n{head}\n" + "\n".join(out) + f"{END}"
        page = PAGE.read_text()
        if BEGIN in page:
            page = re.sub(re.escape(BEGIN) + r".*?" + re.escape(END), lambda _: section, page, flags=re.S)
        else:
            sys.exit(f"{PAGE} has no {BEGIN!r} marker")
        PAGE.write_text(page)
        print(f"wrote {PAGE}")


if __name__ == "__main__":
    main()
