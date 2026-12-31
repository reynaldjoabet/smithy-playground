#!/usr/bin/env python3
"""Provisions the design in docs/aws-architecture/README.md on a running AWS Emulator, step by step.

Each step is one AWS CLI call, logged as OK or with the error, so a refused step doesn't stop the rest.
After building, it exercises the behaviour the design relies on: SNS-to-SQS fan-out, the DLQ redrive,
DynamoDB idempotency keys and pre-signed S3 URLs.

Start the emulator first (see docs/aws-emulator/README.md), ideally fresh, with EMULATOR_TELEMETRY=off:

    scripts/provision-architecture.py

    scripts/provision-architecture.py --env nonprod   # the cheaper non-production profile

`--env nonprod` changes only what costs money while idle: one NAT gateway for all three AZs and no interface
endpoints, a single Aurora Serverless v2 instance that scales to zero (so no RDS Proxy, which would keep it awake),
one small cache node, one task per service, and Fargate Spot as the cluster's default capacity.

It needs only Python 3, the AWS CLI v2 and openssl. Nothing is sent anywhere but the emulator, https://127.0.0.1:9297 unless
`--port` says otherwise.
"""
import argparse, json, os, subprocess, sys, tempfile, time, urllib.error, urllib.request, ssl

ARGS = argparse.ArgumentParser(description=__doc__.splitlines()[0])
ARGS.add_argument("--env", choices=["prod", "nonprod"], default="prod")
ARGS.add_argument("--port", type=int, default=9297, help="port of the running emulator (default 9297)")
OPTIONS = ARGS.parse_args()
PROD, PORT = OPTIONS.env == "prod", OPTIONS.port

HOME = os.path.expanduser("~")
ENV = dict(os.environ)
for k in ["AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "AWS_SESSION_TOKEN", "AWS_PROFILE"]:
    ENV.pop(k, None)
ENV.update({
    "AWS_ENDPOINT_URL": f"https://127.0.0.1:{PORT}",
    "AWS_SHARED_CREDENTIALS_FILE": f"{HOME}/.aws/emulator/{PORT}/emulator_credentials",
    "AWS_CONFIG_FILE": f"{HOME}/.aws/emulator/{PORT}/config",
    "AWS_EC2_METADATA_DISABLED": "true",
    "AWS_DISABLE_HOST_PREFIX_INJECTION": "true",
    "AWS_REGION": "us-east-1", "AWS_DEFAULT_REGION": "us-east-1",
    "AWS_PAGER": "",
})
CA = f"{HOME}/.aws/emulator/{PORT}/ca.pem"
RESULTS = []
SECTION = [""]

def section(name):
    SECTION[0] = name
    print(f"\n== {name}")

def aws(label, *args, expect_fail=False):
    args = [str(a) for a in args]
    p = subprocess.run(["aws", *args, "--output", "json"], env=ENV, capture_output=True, text=True)
    ok = p.returncode == 0
    out = None
    if ok and p.stdout.strip():
        try: out = json.loads(p.stdout)
        except json.JSONDecodeError: out = p.stdout
    err = p.stderr.strip().splitlines()[-1] if p.stderr.strip() else ""
    status = ("OK (refused as expected)" if not ok else "UNEXPECTED SUCCESS") if expect_fail else ("OK" if ok else "FAIL")
    RESULTS.append((SECTION[0], label, status, "" if ok else err))
    print(f"  [{status}] {label}" + (f"  -- {err}" if not ok else ""))
    return out if ok else None

def j(o): return json.dumps(o, separators=(",", ":"))

def g(o, *path):
    for k in path:
        if o is None: return None
        o = o[k] if isinstance(k, int) or k in o else None
    return o

def check(label, ok, detail=""):
    RESULTS.append((SECTION[0], label, "OK" if ok else "FAIL", "" if ok else str(detail)[:200]))
    print(f"  [{'OK' if ok else 'FAIL'}] {label}" + ("" if ok else f"  -- {detail}"))

ACCOUNT = "000000000000"
DOMAIN  = "app.example.com"
AZS = ["us-east-1a", "us-east-1b", "us-east-1c"]
ECS_TRUST = {"Version": "2012-10-17", "Statement": [{"Effect": "Allow",
             "Principal": {"Service": "ecs-tasks.amazonaws.com"}, "Action": "sts:AssumeRole"}]}

# ---------------------------------------------------------------- network
section("Network: VPC, 3 AZs, three subnet tiers")
vpc = g(aws("create VPC 10.0.0.0/16", "ec2", "create-vpc", "--cidr-block", "10.0.0.0/16",
            "--tag-specifications", "ResourceType=vpc,Tags=[{Key=Name,Value=app}]"), "Vpc", "VpcId")
aws("enable DNS hostnames", "ec2", "modify-vpc-attribute", "--vpc-id", vpc, "--enable-dns-hostnames", '{"Value":true}')
subnets = {"public": [], "app": [], "data": []}
for i, az in enumerate(AZS):
    for tier, base in [("public", 0), ("app", 10), ("data", 20)]:
        cidr = f"10.0.{base + i}.0/24"
        sid = g(aws(f"{tier} subnet {az} {cidr}", "ec2", "create-subnet", "--vpc-id", vpc,
                    "--cidr-block", cidr, "--availability-zone", az), "Subnet", "SubnetId")
        subnets[tier].append(sid)
igw = g(aws("internet gateway", "ec2", "create-internet-gateway"), "InternetGateway", "InternetGatewayId")
aws("attach internet gateway", "ec2", "attach-internet-gateway", "--vpc-id", vpc, "--internet-gateway-id", igw)
rt_pub = g(aws("public route table", "ec2", "create-route-table", "--vpc-id", vpc), "RouteTable", "RouteTableId")
aws("public route 0.0.0.0/0 -> IGW", "ec2", "create-route", "--route-table-id", rt_pub,
    "--destination-cidr-block", "0.0.0.0/0", "--gateway-id", igw)
for s in subnets["public"]:
    aws("associate public subnet", "ec2", "associate-route-table", "--route-table-id", rt_pub, "--subnet-id", s)
app_rts = []
nats = []
# Production: a NAT gateway per AZ, so losing an AZ doesn't cut the others off. Non-production: one, shared.
for i, az in enumerate(AZS if PROD else AZS[:1]):
    eip = g(aws(f"elastic IP for NAT {az}", "ec2", "allocate-address", "--domain", "vpc"), "AllocationId")
    nats.append(g(aws(f"NAT gateway {az}", "ec2", "create-nat-gateway", "--subnet-id", subnets["public"][i],
                      "--allocation-id", eip), "NatGateway", "NatGatewayId"))
for i, az in enumerate(AZS):
    nat = nats[i] if PROD else nats[0]
    rt = g(aws(f"app route table {az}", "ec2", "create-route-table", "--vpc-id", vpc), "RouteTable", "RouteTableId")
    app_rts.append(rt)
    aws(f"app route 0.0.0.0/0 -> {nat}", "ec2", "create-route", "--route-table-id", rt,
        "--destination-cidr-block", "0.0.0.0/0", "--nat-gateway-id", nat)
    aws(f"associate app subnet {az}", "ec2", "associate-route-table", "--route-table-id", rt, "--subnet-id", subnets["app"][i])
rt_data = g(aws("data route table (no internet route)", "ec2", "create-route-table", "--vpc-id", vpc), "RouteTable", "RouteTableId")
for s in subnets["data"]:
    aws("associate data subnet", "ec2", "associate-route-table", "--route-table-id", rt_data, "--subnet-id", s)

section("Security groups: CloudFront -> alb -> tasks -> proxy -> db, one hop each")
def sg(name, desc):
    return g(aws(f"security group {name}", "ec2", "create-security-group", "--vpc-id", vpc,
                 "--group-name", name, "--description", desc), "GroupId")
sg_alb, sg_app, sg_migrate = sg("app-alb", "load balancer"), sg("app-tasks", "ECS tasks"), sg("app-migrate", "migration task")
sg_db, sg_cache = sg("app-db", "Aurora"), sg("app-cache", "Valkey")
sg_proxy = sg("app-db-proxy", "RDS Proxy") if PROD else None
sg_vpce  = sg("app-vpce", "interface endpoints") if PROD else None
cf = aws("find CloudFront origin-facing prefix list", "ec2", "describe-managed-prefix-lists",
         "--filters", "Name=prefix-list-name,Values=com.amazonaws.global.cloudfront.origin-facing")
cf_pl = g(cf, "PrefixLists", 0, "PrefixListId")
aws("alb: 443 from CloudFront prefix list only", "ec2", "authorize-security-group-ingress", "--group-id", sg_alb,
    "--ip-permissions", j([{"IpProtocol": "tcp", "FromPort": 443, "ToPort": 443, "PrefixListIds": [{"PrefixListId": cf_pl}]}]))
rules = [(sg_app, 8080, sg_alb, "app-tasks: 8080 from app-alb"), (sg_cache, 6379, sg_app, "app-cache: 6379 from app-tasks"),
         (sg_db, 5432, sg_migrate, "app-db: 5432 from app-migrate")]
if PROD:
    # The proxy is a network hop of its own: without a rule from its group, it can't reach the cluster.
    rules += [(sg_proxy, 5432, sg_app, "app-db-proxy: 5432 from app-tasks"), (sg_db, 5432, sg_proxy, "app-db: 5432 from app-db-proxy"),
              (sg_vpce, 443, sg_app, "app-vpce: 443 from app-tasks"), (sg_vpce, 443, sg_migrate, "app-vpce: 443 from app-migrate")]
else:
    rules += [(sg_db, 5432, sg_app, "app-db: 5432 from app-tasks (no proxy)")]
for (grp, port, src, label) in rules:
    aws(label, "ec2", "authorize-security-group-ingress", "--group-id", grp, "--protocol", "tcp",
        "--port", str(port), "--source-group", src)

section("VPC endpoints")
aws("gateway endpoint S3", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--service-name", "com.amazonaws.us-east-1.s3",
    "--route-table-ids", *app_rts)
aws("gateway endpoint DynamoDB", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--service-name",
    "com.amazonaws.us-east-1.dynamodb", "--route-table-ids", *app_rts)
# Interface endpoints are billed per AZ and hour, used or not: these seven in three AZs cost more than the one NAT
# gateway non-production has, so there that traffic goes through the NAT gateway.
for svc in ["sqs", "ecr.api", "ecr.dkr", "logs", "secretsmanager", "kms", "sts"] if PROD else []:
    aws(f"interface endpoint {svc}", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--vpc-endpoint-type", "Interface",
        "--service-name", f"com.amazonaws.us-east-1.{svc}", "--subnet-ids", *subnets["app"],
        "--security-group-ids", sg_vpce, "--private-dns-enabled")

section("Account defaults from the security baseline")
aws("IMDSv2 required by default", "ec2", "modify-instance-metadata-defaults", "--http-tokens", "required",
    "--http-put-response-hop-limit", "2")
aws("EBS encryption by default", "ec2", "enable-ebs-encryption-by-default")
# S3 Block Public Access for the whole account is S3 Control, where the CLI puts the account id in the host name, which
# doesn't resolve here: set per bucket below.

# ---------------------------------------------------------------- data
section("Data: KMS key, Aurora PostgreSQL, RDS Proxy, Valkey, DynamoDB, S3")
# A customer managed key, because a cluster under the AWS managed key can't be copied to a backup account, and a cluster's
# key can't be changed later.
data_key = g(aws("KMS key for the database (customer managed)", "kms", "create-key", "--description", "app-data"), "KeyMetadata", "Arn")
aws("KMS key: yearly rotation", "kms", "enable-key-rotation", "--key-id", data_key)
aws("KMS key: alias app-data", "kms", "create-alias", "--alias-name", "alias/app-data", "--target-key-id", data_key)
aws("DB subnet group (data subnets)", "rds", "create-db-subnet-group", "--db-subnet-group-name", "app-data",
    "--db-subnet-group-description", "data tier", "--subnet-ids", *subnets["data"])
cluster = aws("Aurora PostgreSQL cluster (managed master password, IAM auth, encrypted)", "rds", "create-db-cluster",
              "--db-cluster-identifier", "app-db", "--engine", "aurora-postgresql", "--engine-version", "17.7",
              "--database-name", "app",
              "--master-username", "app_admin", "--manage-master-user-password",
              "--db-subnet-group-name", "app-data", "--vpc-security-group-ids", sg_db,
              "--enable-iam-database-authentication", "--storage-encrypted", "--kms-key-id", data_key,
              "--copy-tags-to-snapshot", "--backup-retention-period", "7",
              *(["--deletion-protection"] if PROD else
                ["--serverless-v2-scaling-configuration", "MinCapacity=0,MaxCapacity=4,SecondsUntilAutoPause=900"]))
master_secret = g(cluster, "DBCluster", "MasterUserSecret", "SecretArn")
cluster_id = g(cluster, "DBCluster", "DbClusterResourceId")
# One database user per service. The first migration creates them (CREATE ROLE app_api LOGIN; GRANT rds_iam TO app_api).
DB_USERS = {"api": "app_api", "workers": "app_workers", "outbox": "app_outbox"}
def db_connect(resource_id, users):
    return {"Effect": "Allow", "Action": "rds-db:connect",
            "Resource": [f"arn:aws:rds-db:us-east-1:{ACCOUNT}:dbuser:{resource_id}/{u}" for u in users]}
# Production: a writer and a reader, each pinned to its own AZ. Non-production: one Serverless v2 instance.
for name, az in ([("app-db-1", "us-east-1a"), ("app-db-2", "us-east-1b")] if PROD else [("app-db-1", "us-east-1a")]):
    aws(f"Aurora instance {name} in {az}", "rds", "create-db-instance", "--db-instance-identifier", name,
        "--db-cluster-identifier", "app-db", "--engine", "aurora-postgresql",
        "--db-instance-class", "db.r7g.large" if PROD else "db.serverless", "--availability-zone", az)
db_endpoint = g(cluster, "DBCluster", "Endpoint")
app_db_host, app_db_id = db_endpoint, cluster_id  # what the services connect to: the cluster, or the proxy in front of it
if PROD:
    # End-to-end IAM: tasks sign in to the proxy, and the proxy to the cluster, with IAM. No password is stored for either.
    proxy_role = g(aws("IAM role for RDS Proxy", "iam", "create-role", "--role-name", "app-rds-proxy",
                       "--assume-role-policy-document", j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow",
                       "Principal": {"Service": "rds.amazonaws.com"}, "Action": "sts:AssumeRole"}]})), "Role", "Arn")
    aws("RDS Proxy role: may connect as the services' database users", "iam", "put-role-policy", "--role-name", "app-rds-proxy",
        "--policy-name", "connect", "--policy-document",
        j({"Version": "2012-10-17", "Statement": [db_connect(cluster_id, DB_USERS.values())]}))
    proxy = aws("RDS Proxy (IAM auth end to end, TLS required)", "rds", "create-db-proxy", "--db-proxy-name", "app-db-proxy",
                "--engine-family", "POSTGRESQL", "--role-arn", proxy_role, "--vpc-subnet-ids", *subnets["data"],
                "--vpc-security-group-ids", sg_proxy, "--require-tls", "--default-auth-scheme", "IAM_AUTH")
    app_db_host = g(proxy, "DBProxy", "Endpoint")
    app_db_id = (g(proxy, "DBProxy", "DBProxyArn") or "").split(":")[-1]  # prx-...
    aws("RDS Proxy target: the cluster", "rds", "register-db-proxy-targets", "--db-proxy-name", "app-db-proxy",
        "--db-cluster-identifiers", "app-db")
    aws("RDS Proxy pool: 90% of max_connections, wait 5 s for a connection", "rds", "modify-db-proxy-target-group",
        "--db-proxy-name", "app-db-proxy", "--target-group-name", "default",
        "--connection-pool-config", "MaxConnectionsPercent=90,MaxIdleConnectionsPercent=50,ConnectionBorrowTimeout=5")
aws("ElastiCache subnet group", "elasticache", "create-cache-subnet-group", "--cache-subnet-group-name", "app-cache",
    "--cache-subnet-group-description", "data tier", "--subnet-ids", *subnets["data"])
aws("Valkey replication group (" + ("Multi-AZ, failover, " if PROD else "one small node, ") + "TLS, encrypted)", "elasticache", "create-replication-group",
    "--replication-group-id", "app-cache", "--replication-group-description", "cache and rate limits",
    "--engine", "valkey", "--transit-encryption-enabled", "--at-rest-encryption-enabled",
    *(["--cache-node-type", "cache.r7g.large", "--num-cache-clusters", "2", "--multi-az-enabled", "--automatic-failover-enabled"]
      if PROD else ["--cache-node-type", "cache.t4g.micro", "--num-cache-clusters", "1"]),
    "--cache-subnet-group-name", "app-cache", "--security-group-ids", sg_cache)
aws("DynamoDB idempotency table (on demand)", "dynamodb", "create-table", "--table-name", "idempotency",
    "--attribute-definitions", "AttributeName=key,AttributeType=S", "--key-schema", "AttributeName=key,KeyType=HASH",
    "--billing-mode", "PAY_PER_REQUEST", *(["--deletion-protection-enabled"] if PROD else []))
aws("wait for the table to be ACTIVE", "dynamodb", "wait", "table-exists", "--table-name", "idempotency")
aws("DynamoDB TTL on expiresAt", "dynamodb", "update-time-to-live", "--table-name", "idempotency",
    "--time-to-live-specification", "Enabled=true,AttributeName=expiresAt")
aws("DynamoDB point-in-time recovery", "dynamodb", "update-continuous-backups", "--table-name", "idempotency",
    "--point-in-time-recovery-specification", "PointInTimeRecoveryEnabled=true")
# app-web holds public files, and CloudFront can't read objects under the AWS managed KMS key (its policy can't be
# edited), so it uses SSE-S3.
for b, encryption in [("app-web", {"ApplyServerSideEncryptionByDefault": {"SSEAlgorithm": "AES256"}}),
                      ("app-uploads", {"ApplyServerSideEncryptionByDefault": {"SSEAlgorithm": "aws:kms"}, "BucketKeyEnabled": True})]:
    aws(f"S3 bucket {b}", "s3api", "create-bucket", "--bucket", b)
    aws(f"{b}: block public access", "s3api", "put-public-access-block", "--bucket", b,
        "--public-access-block-configuration",
        "BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true")
    aws(f"{b}: default encryption {encryption['ApplyServerSideEncryptionByDefault']['SSEAlgorithm']}", "s3api",
        "put-bucket-encryption", "--bucket", b, "--server-side-encryption-configuration", j({"Rules": [encryption]}))
aws("app-uploads: versioning", "s3api", "put-bucket-versioning", "--bucket", "app-uploads",
    "--versioning-configuration", "Status=Enabled")
aws("app-uploads: drop old versions after 30 days, unfinished uploads after 7", "s3api", "put-bucket-lifecycle-configuration",
    "--bucket", "app-uploads", "--lifecycle-configuration",
    j({"Rules": [{"ID": "clean-up", "Status": "Enabled", "Filter": {"Prefix": ""},
                  "NoncurrentVersionExpiration": {"NoncurrentDays": 30},
                  "AbortIncompleteMultipartUpload": {"DaysAfterInitiation": 7}}]}))
aws("app-web: public bucket policy is refused", "s3api", "put-bucket-policy", "--bucket", "app-web", "--policy",
    j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow", "Principal": "*", "Action": "s3:GetObject",
       "Resource": "arn:aws:s3:::app-web/*"}]}), expect_fail=True)

# ---------------------------------------------------------------- async
section("Async: SNS fan-out to SQS with DLQs")
topic = g(aws("SNS topic app-events", "sns", "create-topic", "--name", "app-events"), "TopicArn")
queues = {}
queue_arns = {}
for consumer in ["billing", "notifications"]:
    dlq_url = g(aws(f"{consumer} DLQ", "sqs", "create-queue", "--queue-name", f"{consumer}-dlq",
                    "--attributes", j({"MessageRetentionPeriod": "1209600"})), "QueueUrl")
    dlq_arn = g(aws(f"{consumer} DLQ arn", "sqs", "get-queue-attributes", "--queue-url", dlq_url,
                    "--attribute-names", "QueueArn"), "Attributes", "QueueArn")
    q_url = g(aws(f"{consumer} queue, redrive after 3 receives", "sqs", "create-queue", "--queue-name", consumer,
                  "--attributes", j({"VisibilityTimeout": "60", "ReceiveMessageWaitTimeSeconds": "20",
                  "RedrivePolicy": j({"deadLetterTargetArn": dlq_arn, "maxReceiveCount": "3"})})), "QueueUrl")
    q_arn = g(aws(f"{consumer} queue arn", "sqs", "get-queue-attributes", "--queue-url", q_url,
                  "--attribute-names", "QueueArn"), "Attributes", "QueueArn")
    aws(f"{consumer} queue policy: only app-events may send", "sqs", "set-queue-attributes", "--queue-url", q_url,
        "--attributes", j({"Policy": j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow",
        "Principal": {"Service": "sns.amazonaws.com"}, "Action": "sqs:SendMessage", "Resource": q_arn,
        "Condition": {"ArnEquals": {"aws:SourceArn": topic}}}]})}))
    aws(f"subscribe {consumer} (raw delivery)", "sns", "subscribe", "--topic-arn", topic, "--protocol", "sqs",
        "--notification-endpoint", q_arn, "--attributes", "RawMessageDelivery=true")
    queues[consumer] = (q_url, dlq_url)
    queue_arns[consumer] = (q_arn, dlq_arn)

# ---------------------------------------------------------------- identity, registry, compute
section("Identity: Cognito user pool")
pool = g(aws("Cognito user pool (strong passwords)", "cognito-idp", "create-user-pool", "--pool-name", "app-users",
             "--deletion-protection", "ACTIVE" if PROD else "INACTIVE",
             "--policies",
             j({"PasswordPolicy": {"MinimumLength": 12, "RequireUppercase": True, "RequireLowercase": True,
                                   "RequireNumbers": True, "RequireSymbols": False}})), "UserPool", "Id")
aws("Cognito MFA optional, authenticator apps (TOTP)", "cognito-idp", "set-user-pool-mfa-config", "--user-pool-id", pool,
    "--software-token-mfa-configuration", "Enabled=true", "--mfa-configuration", "OPTIONAL")
aws("Cognito app client (no secret, SRP)", "cognito-idp", "create-user-pool-client", "--user-pool-id", pool,
    "--client-name", "web", "--explicit-auth-flows", "ALLOW_USER_SRP_AUTH", "ALLOW_REFRESH_TOKEN_AUTH",
    "--prevent-user-existence-errors", "ENABLED")
section("Load balancer: internal ALB in the app subnets")
# In AWS, request the certificate from ACM (`aws acm request-certificate --validation-method DNS`), which also renews it.
# That needs a domain of yours in public DNS, so here a certificate from a throwaway CA is imported instead.
with tempfile.TemporaryDirectory() as tmp:
    def openssl(*args): subprocess.run(["openssl", *args], cwd=tmp, check=True, capture_output=True)
    openssl("req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "30", "-subj", "/CN=throwaway CA", "-keyout", "ca.key", "-out", "ca.crt")
    openssl("req", "-newkey", "rsa:2048", "-nodes", "-subj", f"/CN={DOMAIN}", "-keyout", "site.key", "-out", "site.csr")
    with open(f"{tmp}/san", "w") as san: san.write(f"subjectAltName=DNS:{DOMAIN}")
    openssl("x509", "-req", "-in", "site.csr", "-CA", "ca.crt", "-CAkey", "ca.key", "-CAcreateserial", "-days", "30",
            "-extfile", "san", "-out", "site.crt")
    cert = g(aws(f"TLS certificate for {DOMAIN} (ACM, imported)", "acm", "import-certificate", "--certificate", f"fileb://{tmp}/site.crt",
                 "--private-key", f"fileb://{tmp}/site.key", "--certificate-chain", f"fileb://{tmp}/ca.crt"), "CertificateArn")
alb = g(aws("ALB (internal, 3 app subnets)", "elbv2", "create-load-balancer", "--name", "app-alb", "--scheme", "internal",
            "--subnets", *subnets["app"], "--security-groups", sg_alb), "LoadBalancers", 0)
alb, alb_dns = g(alb, "LoadBalancerArn"), g(alb, "DNSName")
aws("ALB: drop invalid header fields" + (", deletion protection" if PROD else ""), "elbv2", "modify-load-balancer-attributes", "--load-balancer-arn", alb,
    "--attributes", "Key=routing.http.drop_invalid_header_fields.enabled,Value=true",
    f"Key=deletion_protection.enabled,Value={str(PROD).lower()}")
tg = g(aws("target group: ip targets, port 8080, readiness check", "elbv2", "create-target-group", "--name", "app-api",
           "--protocol", "HTTP", "--port", "8080", "--vpc-id", vpc, "--target-type", "ip",
           "--health-check-path", "/health/ready", "--health-check-interval-seconds", "10",
           "--healthy-threshold-count", "2"), "TargetGroups", 0, "TargetGroupArn")
aws("target group: deregistration delay 30 s", "elbv2", "modify-target-group-attributes", "--target-group-arn", tg,
    "--attributes", "Key=deregistration_delay.timeout_seconds,Value=30")
aws("HTTPS listener 443, TLS 1.3 policy", "elbv2", "create-listener", "--load-balancer-arn", alb, "--protocol", "HTTPS",
    "--port", "443", "--certificates", f"CertificateArn={cert}", "--ssl-policy", "ELBSecurityPolicy-TLS13-1-2-2021-06",
    "--default-actions", f"Type=forward,TargetGroupArn={tg}")

section("Edge: WAF, CloudFront, a VPC origin for the ALB, OAC for the web app")
waf = aws("WAF web ACL: AWS common rules + rate limit 2000/5 min per IP", "wafv2", "create-web-acl", "--name", "app-waf",
          "--scope", "CLOUDFRONT", "--default-action", "Allow={}", "--visibility-config",
          "SampledRequestsEnabled=true,CloudWatchMetricsEnabled=true,MetricName=app-waf", "--rules", j([
              {"Name": "common", "Priority": 0, "OverrideAction": {"None": {}},
               "Statement": {"ManagedRuleGroupStatement": {"VendorName": "AWS", "Name": "AWSManagedRulesCommonRuleSet"}},
               "VisibilityConfig": {"SampledRequestsEnabled": True, "CloudWatchMetricsEnabled": True, "MetricName": "common"}},
              {"Name": "rate", "Priority": 1, "Action": {"Block": {}},
               "Statement": {"RateBasedStatement": {"Limit": 2000, "AggregateKeyType": "IP"}},
               "VisibilityConfig": {"SampledRequestsEnabled": True, "CloudWatchMetricsEnabled": True, "MetricName": "rate"}}]))
waf_arn = g(waf, "Summary", "ARN")
vpc_origin = g(aws("CloudFront VPC origin: the internal ALB, HTTPS only", "cloudfront", "create-vpc-origin", "--vpc-origin-endpoint-config",
                   j({"Name": "app-alb", "Arn": alb, "HTTPPort": 80, "HTTPSPort": 443, "OriginProtocolPolicy": "https-only",
                      "OriginSslProtocols": {"Quantity": 1, "Items": ["TLSv1.2"]}})), "VpcOrigin", "Id")
oac = g(aws("origin access control for app-web", "cloudfront", "create-origin-access-control", "--origin-access-control-config",
            j({"Name": "app-web", "SigningProtocol": "sigv4", "SigningBehavior": "always", "OriginAccessControlOriginType": "s3"})),
        "OriginAccessControl", "Id")
# AWS's managed policies: CachingOptimized for the files; CachingDisabled and AllViewer (which forwards Host, so the
# ALB's certificate is checked against the site's own domain) for the API.
CACHING_OPTIMIZED, CACHING_DISABLED = "658327ea-f89d-4fab-a63d-7e88639e58f6", "4135ea2d-6df8-44a3-9df3-4b5a84be39ad"
ALL_VIEWER = "216adef6-5c7f-47e4-b989-5492eafa07d3"
READ, ALL = ["GET", "HEAD"], ["GET", "HEAD", "OPTIONS", "PUT", "POST", "PATCH", "DELETE"]
def behavior(origin, methods, cache_policy):
    return {"TargetOriginId": origin, "ViewerProtocolPolicy": "redirect-to-https", "Compress": True, "CachePolicyId": cache_policy,
            "AllowedMethods": {"Quantity": len(methods), "Items": methods, "CachedMethods": {"Quantity": 2, "Items": READ}}}
dist = g(aws("CloudFront distribution: app-web by default, /api/* to the ALB, WAF attached", "cloudfront", "create-distribution",
             "--distribution-config", j({
                 "CallerReference": "app-1", "Comment": "app", "Enabled": True, "HttpVersion": "http2and3", "WebACLId": waf_arn,
                 "DefaultRootObject": "index.html", "Aliases": {"Quantity": 1, "Items": [DOMAIN]},
                 "ViewerCertificate": {"ACMCertificateArn": cert, "SSLSupportMethod": "sni-only", "MinimumProtocolVersion": "TLSv1.2_2021"},
                 "Origins": {"Quantity": 2, "Items": [
                     {"Id": "web", "DomainName": "app-web.s3.us-east-1.amazonaws.com", "OriginAccessControlId": oac,
                      "S3OriginConfig": {"OriginAccessIdentity": ""}},
                     {"Id": "api", "DomainName": alb_dns, "VpcOriginConfig": {"VpcOriginId": vpc_origin}}]},
                 "DefaultCacheBehavior": behavior("web", READ, CACHING_OPTIMIZED),
                 "CacheBehaviors": {"Quantity": 1, "Items": [
                     {"PathPattern": "/api/*", "OriginRequestPolicyId": ALL_VIEWER, **behavior("api", ALL, CACHING_DISABLED)}]}})),
         "Distribution")
aws("app-web: only this distribution may read", "s3api", "put-bucket-policy", "--bucket", "app-web", "--policy",
    j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow", "Principal": {"Service": "cloudfront.amazonaws.com"},
       "Action": "s3:GetObject", "Resource": "arn:aws:s3:::app-web/*",
       "Condition": {"StringEquals": {"AWS:SourceArn": g(dist, "ARN")}}}]}))

section("Alarms: symptoms, sent to on-call")
ops = g(aws("SNS topic ops-alerts", "sns", "create-topic", "--name", "ops-alerts"), "TopicArn")
def alarm(name, namespace, metric, dims, stat, op, threshold, periods=1, period=60):
    stat_args = ["--extended-statistic", stat] if stat.startswith("p") else ["--statistic", stat]
    aws(f"alarm {name}", "cloudwatch", "put-metric-alarm", "--alarm-name", name, "--namespace", namespace, "--metric-name", metric,
        "--dimensions", *[f"Name={k},Value={v}" for k, v in dims.items()], *stat_args, "--period", period,
        "--evaluation-periods", periods, "--threshold", threshold, "--comparison-operator", op,
        "--treat-missing-data", "notBreaching", "--alarm-actions", ops)
for consumer in queues:
    alarm(f"{consumer}-dlq-not-empty", "AWS/SQS", "ApproximateNumberOfMessagesVisible", {"QueueName": f"{consumer}-dlq"},
          "Maximum", "GreaterThanThreshold", 0)
    alarm(f"{consumer}-queue-age", "AWS/SQS", "ApproximateAgeOfOldestMessage", {"QueueName": consumer},
          "Maximum", "GreaterThanThreshold", 300, periods=3)
alb_dims = {"LoadBalancer": (alb or "").split("loadbalancer/")[-1], "TargetGroup": (tg or "").split(":")[-1]}
alarm("api-5xx", "AWS/ApplicationELB", "HTTPCode_Target_5XX_Count", alb_dims, "Sum", "GreaterThanThreshold", 10, periods=2)
alarm("api-p99-latency", "AWS/ApplicationELB", "TargetResponseTime", alb_dims, "p99", "GreaterThanThreshold", 1, periods=5)
if PROD:
    alarm("db-proxy-borrow-latency", "AWS/RDS", "DatabaseConnectionsBorrowLatency", {"ProxyName": "app-db-proxy"},
          "Average", "GreaterThanThreshold", 100000, periods=3)  # microseconds: requests are queuing for a connection

section("Registry and compute: ECR, IAM task roles, ECS on Fargate")
repo = g(aws("ECR repository (scan on push, immutable tags)", "ecr", "create-repository", "--repository-name", "app",
             "--image-scanning-configuration", "scanOnPush=true", "--image-tag-mutability", "IMMUTABLE"),
         "repository", "repositoryUri")
aws("registry: enhanced scanning (Inspector), continuous, every repository", "ecr", "put-registry-scanning-configuration",
    "--scan-type", "ENHANCED", "--rules",
    j([{"scanFrequency": "CONTINUOUS_SCAN", "repositoryFilters": [{"filter": "*", "filterType": "WILDCARD"}]}]))
aws("ECR lifecycle: keep the last 50 images", "ecr", "put-lifecycle-policy", "--repository-name", "app", "--lifecycle-policy-text",
    j({"rules": [{"rulePriority": 1, "selection": {"tagStatus": "any", "countType": "imageCountMoreThan", "countNumber": 50},
                  "action": {"type": "expire"}}]}))
# The awslogs driver doesn't create log groups, and a task whose group is missing doesn't start.
for svc in ["api", "workers", "outbox", "migrate"]:
    aws(f"log group /app/{svc}", "logs", "create-log-group", "--log-group-name", f"/app/{svc}")
    aws(f"log group /app/{svc}: keep {30 if PROD else 7} days", "logs", "put-retention-policy", "--log-group-name", f"/app/{svc}",
        "--retention-in-days", "30" if PROD else "7")
exec_role = g(aws("task execution role", "iam", "create-role", "--role-name", "app-task-execution",
                  "--assume-role-policy-document", j(ECS_TRUST)), "Role", "Arn")
aws("execution role: AWS managed policy", "iam", "attach-role-policy", "--role-name", "app-task-execution",
    "--policy-arn", "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy")
# Only the migration task may read the master password, so it has an execution role of its own.
migrate_exec_role = g(aws("migration execution role", "iam", "create-role", "--role-name", "app-migrate-execution",
                          "--assume-role-policy-document", j(ECS_TRUST)), "Role", "Arn")
aws("migration execution role: AWS managed policy", "iam", "attach-role-policy", "--role-name", "app-migrate-execution",
    "--policy-arn", "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy")
aws("migration execution role: read the master secret", "iam", "put-role-policy", "--role-name", "app-migrate-execution",
    "--policy-name", "master-secret", "--policy-document", j({"Version": "2012-10-17", "Statement": [
        {"Effect": "Allow", "Action": "secretsmanager:GetSecretValue", "Resource": master_secret}]}))
roles = {}
IDEMPOTENCY = {"Effect": "Allow", "Action": ["dynamodb:PutItem", "dynamodb:GetItem", "dynamodb:UpdateItem"],
               "Resource": f"arn:aws:dynamodb:us-east-1:{ACCOUNT}:table/idempotency"}
for svc, stmt in [
    ("api", [IDEMPOTENCY,
             {"Effect": "Allow", "Action": ["s3:PutObject", "s3:GetObject"], "Resource": "arn:aws:s3:::app-uploads/*"}]),
    ("workers", [IDEMPOTENCY,
                 {"Effect": "Allow", "Action": ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:ChangeMessageVisibility"],
                  "Resource": [arn for arn, _ in queue_arns.values()]}]),
    ("outbox", [{"Effect": "Allow", "Action": "sns:Publish", "Resource": topic}]),
]:
    stmt.append(db_connect(app_db_id, [DB_USERS[svc]]))
    roles[svc] = g(aws(f"task role {svc}", "iam", "create-role", "--role-name", f"app-{svc}",
                       "--assume-role-policy-document", j(ECS_TRUST)), "Role", "Arn")
    aws(f"task role {svc}: least-privilege inline policy", "iam", "put-role-policy", "--role-name", f"app-{svc}",
        "--policy-name", "app", "--policy-document", j({"Version": "2012-10-17", "Statement": stmt}))
aws("ECS cluster (Container Insights)", "ecs", "create-cluster", "--cluster-name", "app",
    "--settings", "name=containerInsights,value=enhanced", "--capacity-providers", "FARGATE", "FARGATE_SPOT",
    "--default-capacity-provider-strategy",
    "capacityProvider=FARGATE,weight=1,base=1" if PROD else "capacityProvider=FARGATE_SPOT,weight=1")
def task_definition(svc, container):
    # JVM libraries unpack native code into /tmp, which a read-only root file system refuses: /tmp is a volume. The image
    # declares it (VOLUME /tmp, owned by user 1000), or it belongs to root.
    return g(aws(f"task definition {svc}: arm64, 1 vCPU / 2 GB, read-only root, IAM database user", "ecs",
                 "register-task-definition", "--family", f"app-{svc}", "--network-mode", "awsvpc",
                 "--requires-compatibilities", "FARGATE", "--cpu", "1024", "--memory", "2048",
                 "--runtime-platform", "cpuArchitecture=ARM64,operatingSystemFamily=LINUX",
                 "--execution-role-arn", exec_role, "--task-role-arn", roles[svc], "--volumes", j([{"name": "tmp"}]),
                 "--container-definitions", j([{
                     "name": svc, "image": f"{repo}:1.0.0", "essential": True, "command": [svc],
                     "environment": [{"name": "JAVA_TOOL_OPTIONS", "value": "-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"},
                                     {"name": "DB_HOST", "value": app_db_host}, {"name": "DB_NAME", "value": "app"},
                                     {"name": "DB_USER", "value": DB_USERS[svc]}],
                     "mountPoints": [{"sourceVolume": "tmp", "containerPath": "/tmp"}],
                     "stopTimeout": 120, "readonlyRootFilesystem": True, "user": "1000",
                     "healthCheck": {"command": ["CMD-SHELL", "curl -fs localhost:8080/health/live || exit 1"],
                                     "interval": 15, "timeout": 5, "retries": 3, "startPeriod": 60},
                     "logConfiguration": {"logDriver": "awslogs", "options": {"awslogs-group": f"/app/{svc}",
                                          "awslogs-region": "us-east-1", "awslogs-stream-prefix": svc}},
                     **container}])), "taskDefinition", "taskDefinitionArn")
task_definitions = {"api": task_definition("api", {"portMappings": [{"containerPort": 8080, "protocol": "tcp"}]}),
                    "workers": task_definition("workers", {}), "outbox": task_definition("outbox", {})}
# Migrations run as a one-off task before each deploy (`aws ecs run-task`, in the app-migrate security group), straight to
# the cluster endpoint, not through RDS Proxy: DDL pins a proxied session, and a migration wants one plain connection.
# The image is ours, built from a pinned Flyway image with the release's SQL files in it.
aws("task definition migrate: Flyway, one-off, credentials from the managed master secret", "ecs",
    "register-task-definition", "--family", "app-migrate", "--network-mode", "awsvpc",
    "--requires-compatibilities", "FARGATE", "--cpu", "512", "--memory", "1024",
    "--runtime-platform", "cpuArchitecture=ARM64,operatingSystemFamily=LINUX", "--execution-role-arn", migrate_exec_role,
    "--container-definitions", j([{
        "name": "flyway", "image": f"{repo}:migrate-1.0.0", "essential": True,
        "command": ["migrate"],
        "environment": [{"name": "FLYWAY_URL", "value": f"jdbc:postgresql://{db_endpoint}:5432/app?sslmode=require"},
                        {"name": "FLYWAY_LOCATIONS", "value": "filesystem:/flyway/sql"},
                        {"name": "FLYWAY_CONNECT_RETRIES", "value": "5"}],
        "secrets": [{"name": "FLYWAY_USER", "valueFrom": f"{master_secret}:username::"},
                    {"name": "FLYWAY_PASSWORD", "valueFrom": f"{master_secret}:password::"}],
        "logConfiguration": {"logDriver": "awslogs", "options": {"awslogs-group": "/app/migrate",
                             "awslogs-region": "us-east-1", "awslogs-stream-prefix": "migrate"}}}]))
# A rolling deployment that ECS stops and rolls back when tasks don't start (circuit breaker) or an alarm fires.
def service(svc, count, *extra, alarms=()):
    aws(f"ECS service {svc}: {count} task(s), private subnets, rollback on failure" + (" or alarm" if alarms else ""), "ecs",
        "create-service", "--cluster", "app", "--service-name", svc, "--task-definition", task_definitions[svc],
        "--desired-count", count, "--network-configuration",
        j({"awsvpcConfiguration": {"subnets": subnets["app"], "securityGroups": [sg_app], "assignPublicIp": "DISABLED"}}),
        "--deployment-configuration", j({"deploymentCircuitBreaker": {"enable": True, "rollback": True},
                                         "maximumPercent": 200, "minimumHealthyPercent": 100,
                                         **({"alarms": {"alarmNames": list(alarms), "enable": True, "rollback": True}} if alarms else {})}),
        *extra)
service("api", 3 if PROD else 1, "--load-balancers", j([{"targetGroupArn": tg, "containerName": "api", "containerPort": 8080}]),
        "--health-check-grace-period-seconds", "60", alarms=["api-5xx", "api-p99-latency"])
service("workers", 2 if PROD else 1)
service("outbox", 1)  # one poller, which keeps the events of an aggregate in order
API_MIN, API_MAX = (3, 30) if PROD else (1, 3)
aws(f"auto scaling target: api {API_MIN}..{API_MAX} tasks", "application-autoscaling", "register-scalable-target",
    "--service-namespace", "ecs", "--resource-id", "service/app/api", "--scalable-dimension", "ecs:service:DesiredCount",
    "--min-capacity", str(API_MIN), "--max-capacity", str(API_MAX))
if alb and tg:
    label = alb.split("loadbalancer/")[1] + "/" + tg.split(":")[-1]
    aws("scale on ALB requests per target (1000)", "application-autoscaling", "put-scaling-policy",
        "--service-namespace", "ecs", "--resource-id", "service/app/api", "--scalable-dimension", "ecs:service:DesiredCount",
        "--policy-name", "requests", "--policy-type", "TargetTrackingScaling", "--target-tracking-scaling-policy-configuration",
        j({"TargetValue": 1000.0, "PredefinedMetricSpecification": {"PredefinedMetricType": "ALBRequestCountPerTarget",
           "ResourceLabel": label}, "ScaleInCooldown": 120, "ScaleOutCooldown": 30}))
WORKERS_MIN, WORKERS_MAX = (2, 10) if PROD else (1, 2)
aws(f"auto scaling target: workers {WORKERS_MIN}..{WORKERS_MAX} tasks", "application-autoscaling", "register-scalable-target",
    "--service-namespace", "ecs", "--resource-id", "service/app/workers", "--scalable-dimension", "ecs:service:DesiredCount",
    "--min-capacity", WORKERS_MIN, "--max-capacity", WORKERS_MAX)
def queue_depth(consumer):
    return {"Id": consumer, "ReturnData": False, "MetricStat": {"Stat": "Sum", "Metric": {
        "Namespace": "AWS/SQS", "MetricName": "ApproximateNumberOfMessagesVisible",
        "Dimensions": [{"Name": "QueueName", "Value": consumer}]}}}
aws("scale on waiting messages per task (100)", "application-autoscaling", "put-scaling-policy",
    "--service-namespace", "ecs", "--resource-id", "service/app/workers", "--scalable-dimension", "ecs:service:DesiredCount",
    "--policy-name", "backlog", "--policy-type", "TargetTrackingScaling", "--target-tracking-scaling-policy-configuration",
    j({"TargetValue": 100.0, "CustomizedMetricSpecification": {"Metrics": [
        *[queue_depth(consumer) for consumer in queues],
        {"Id": "tasks", "ReturnData": False, "MetricStat": {"Stat": "Average", "Metric": {
            "Namespace": "ECS/ContainerInsights", "MetricName": "RunningTaskCount",
            "Dimensions": [{"Name": "ClusterName", "Value": "app"}, {"Name": "ServiceName", "Value": "workers"}]}}},
        {"Id": "backlog", "Expression": f"({' + '.join(queues)}) / tasks", "ReturnData": True}]},
       "ScaleInCooldown": 120, "ScaleOutCooldown": 30}))

# ---------------------------------------------------------------- behaviour
section("Behaviour: what the design relies on")
# Work is claimed for a limited time, then marked COMPLETED. A claim succeeds when the key is new, or when an earlier
# claim ran out without completing: its owner died. A COMPLETED key is never claimed again.
DAY = 86400
def claim(label, key, owner, now, days, expect_fail=False, lease=60, **fields):
    aws(label, "dynamodb", "put-item", "--table-name", "idempotency",
        "--item", j({"key": {"S": key}, "status": {"S": "IN_PROGRESS"}, "owner": {"S": owner}, "lockedUntil": {"N": str(now + lease)},
                     "expiresAt": {"N": str(now + days * DAY)}, **fields}),
        "--condition-expression", "attribute_not_exists(#k) OR (#s = :running AND lockedUntil < :now)",
        "--expression-attribute-names", '{"#k":"key","#s":"status"}',
        "--expression-attribute-values", j({":running": {"S": "IN_PROGRESS"}, ":now": {"N": str(now)}}), expect_fail=expect_fail)
def complete(label, key, owner, response="", expect_fail=False):
    aws(label, "dynamodb", "update-item", "--table-name", "idempotency", "--key", j({"key": {"S": key}}),
        "--update-expression", "SET #s = :done, #r = :response", "--condition-expression", "#s = :running AND #o = :owner",
        "--expression-attribute-names", '{"#s":"status","#r":"response","#o":"owner"}',
        "--expression-attribute-values", j({":done": {"S": "COMPLETED"}, ":running": {"S": "IN_PROGRESS"},
                                            ":owner": {"S": owner}, ":response": {"S": response}}), expect_fail=expect_fail)
now = int(time.time())
msg = j({"eventId": "evt-7d1c", "type": "OrderPlaced", "orderId": "o-1001", "amount": "42.50"})
aws("outbox publishes OrderPlaced to app-events", "sns", "publish", "--topic-arn", topic, "--message", msg)
for consumer, (q_url, _) in queues.items():
    r = aws(f"{consumer} receives it", "sqs", "receive-message", "--queue-url", q_url, "--wait-time-seconds", "2")
    body = g(r, "Messages", 0, "Body")
    RESULTS.append((SECTION[0], f"{consumer} body is the raw event", "OK" if body == msg else "FAIL", f"got {body!r}"[:120]))
    print(f"  [{'OK' if body == msg else 'FAIL'}] {consumer} body is the raw event: {body}")
    # At-least-once delivery: claim the event, handle it, complete it. Recording it as handled before the work is done would
    # lose the event when the task dies in between. Keys outlive the DLQ's 14 days, so a late redrive is recognised too.
    event_key = f"consumer#{consumer}#evt-7d1c"
    claim(f"{consumer} claims evt-7d1c", event_key, "task-1", now, 15)
    claim(f"{consumer}: a second delivery while it runs is refused", event_key, "task-2", now, 15, expect_fail=True)
    claim(f"{consumer}: task-1 died; after its lease, task-2 takes the event over", event_key, "task-2", now + 61, 15)
    complete(f"{consumer}: task-2 completes it", event_key, "task-2")
    claim(f"{consumer}: a redelivery after that is recognised and dropped", event_key, "task-3", now + 200, 15, expect_fail=True)
    if r:
        aws(f"{consumer} deletes it after processing", "sqs", "delete-message", "--queue-url", q_url,
            "--receipt-handle", g(r, "Messages", 0, "ReceiptHandle"))

q_url, dlq_url = queues["billing"]
aws("billing: a poison message", "sqs", "send-message", "--queue-url", q_url, "--message-body", "not json")
for n in range(1, 4):
    r = aws(f"billing: receive #{n}, fail, release at once", "sqs", "receive-message", "--queue-url", q_url,
            "--wait-time-seconds", "2", "--visibility-timeout", "0", "--attribute-names", "ApproximateReceiveCount")
    print(f"        ApproximateReceiveCount = {g(r, 'Messages', 0, 'Attributes', 'ApproximateReceiveCount')}")
time.sleep(1)
r = aws("billing: 4th receive finds nothing (moved to DLQ)", "sqs", "receive-message", "--queue-url", q_url,
        "--wait-time-seconds", "1")
print(f"        main queue now returns: {g(r, 'Messages')}")
r = aws("billing-dlq: holds the poison message", "sqs", "receive-message", "--queue-url", dlq_url,
        "--wait-time-seconds", "2", "--visibility-timeout", "0")
print(f"        DLQ returns: {g(r, 'Messages', 0, 'Body')!r}")
# After the bug is fixed, the DLQ's messages go back to the queue they came from.
aws("redrive: move billing-dlq back to billing", "sqs", "start-message-move-task", "--source-arn", queue_arns["billing"][1])
status = None
for _ in range(20):
    t = aws("redrive: task status", "sqs", "list-message-move-tasks", "--source-arn", queue_arns["billing"][1])
    status = g(t, "Results", 0, "Status")
    if status in ("COMPLETED", "FAILED", "CANCELLED"): break
    RESULTS.pop()  # keep only the last status poll in the log
    time.sleep(1)
print(f"        move task: {status}, moved {g(t, 'Results', 0, 'ApproximateNumberOfMessagesMoved')}")
r = aws("billing: the redriven message is back", "sqs", "receive-message", "--queue-url", q_url, "--wait-time-seconds", "2")
back = g(r, "Messages", 0, "Body")
RESULTS.append((SECTION[0], "redrive: billing receives the poison message again", "OK" if back == "not json" else "FAIL", repr(back)))
print(f"  [{'OK' if back == 'not json' else 'FAIL'}] redrive: billing receives the poison message again: {back!r}")
if r:
    aws("billing: delete it (handled after the fix)", "sqs", "delete-message", "--queue-url", q_url,
        "--receipt-handle", g(r, "Messages", 0, "ReceiptHandle"))

# Idempotency in two phases: claim the key as IN_PROGRESS, then store the response as COMPLETED, so a retry gets
# the original answer back. The key is the client's Idempotency-Key header, scoped to the operation.
request_key = "POST /orders#client-key-7f3a"
ikey = j({"key": {"S": request_key}})
request_hash = {"requestHash": {"S": "sha256:5e0f"}}
claim("idempotency: the first request claims the key as IN_PROGRESS", request_key, "req-1", now, 1, **request_hash)
claim("idempotency: a retry while it runs is refused", request_key, "req-2", now, 1, expect_fail=True, **request_hash)
st = g(aws("idempotency: the retry reads the key's state", "dynamodb", "get-item", "--table-name", "idempotency",
           "--key", ikey, "--consistent-read"), "Item", "status", "S")
check("idempotency: state is IN_PROGRESS, so the retry gets 409", st == "IN_PROGRESS", st)
claim("idempotency: after the lease ran out, a retry takes the claim over", request_key, "req-3", now + 61, 1, **request_hash)
complete("idempotency: the first request comes back too late to store its answer", request_key, "req-1", expect_fail=True)
response = j({"status": 201, "body": {"orderId": "o-1001"}})
complete("idempotency: the retry stores its response as COMPLETED", request_key, "req-3", response)
claim("idempotency: a later retry is refused a new claim", request_key, "req-4", now + 200, 1, expect_fail=True, **request_hash)
done = aws("idempotency: and reads the stored response", "dynamodb", "get-item", "--table-name", "idempotency",
           "--key", ikey, "--consistent-read")
check("idempotency: the later retry gets the stored 201 response",
      g(done, "Item", "status", "S") == "COMPLETED" and g(done, "Item", "response", "S") == response, done)

url = subprocess.run(["aws", "s3", "presign", "s3://app-uploads/u/42/avatar.png", "--expires-in", "300"],
                     env=ENV, capture_output=True, text=True).stdout.strip()
ctx = ssl.create_default_context(cafile=CA)
ok_get = False
try:
    # A pre-signed PUT needs the SDK; boto3 isn't assumed, so upload with the CLI and fetch with the pre-signed GET.
    subprocess.run(["aws", "s3", "cp", "-", "s3://app-uploads/u/42/avatar.png"], input=b"PNG-bytes", env=ENV, check=True,
                   capture_output=True)
    with urllib.request.urlopen(url, context=ctx) as resp:
        ok_get = resp.read() == b"PNG-bytes"
except Exception as e:
    print("        pre-signed GET error:", e)
RESULTS.append((SECTION[0], "S3 pre-signed GET returns the object, no credentials", "OK" if ok_get else "FAIL", ""))
print(f"  [{'OK' if ok_get else 'FAIL'}] S3 pre-signed GET returns the object, no credentials")

ok_anon = None
try:
    urllib.request.urlopen(url.split("?")[0], context=ctx)
    ok_anon = False
except urllib.error.HTTPError as e:
    ok_anon = e.code == 403
RESULTS.append((SECTION[0], "S3 same object without signature is 403", "OK" if ok_anon else "FAIL", ""))
print(f"  [{'OK' if ok_anon else 'FAIL'}] S3 same object without signature is 403")

section("Read back")
services = g(aws("ECS service state", "ecs", "describe-services", "--cluster", "app", "--services", "api", "workers", "outbox"), "services")
check("three ECS services are ACTIVE", [x["status"] for x in services or []] == ["ACTIVE"] * 3,
      [(x["serviceName"], x["status"]) for x in services or []])
scheme = g(aws("ALB", "elbv2", "describe-load-balancers", "--names", "app-alb"), "LoadBalancers", 0, "Scheme")
check("the ALB is internal, so CloudFront and its WAF are the only way in", scheme == "internal", scheme)
config = g(aws("CloudFront distribution", "cloudfront", "get-distribution", "--id", g(dist, "Id")), "Distribution", "DistributionConfig")
check("the distribution has the web ACL and the VPC origin", g(config, "WebACLId") == waf_arn and bool(waf_arn) and
      vpc_origin in [g(o, "VpcOriginConfig", "VpcOriginId") for o in g(config, "Origins", "Items") or []], config)
key_used = g(aws("Aurora encryption key", "rds", "describe-db-clusters", "--db-cluster-identifier", "app-db"), "DBClusters", 0, "KmsKeyId")
check("Aurora uses the customer managed key", key_used == data_key, key_used)
td = g(aws("api task definition", "ecs", "describe-task-definition", "--task-definition", "app-api"),
       "taskDefinition", "containerDefinitions", 0)
check("the api task has no database password", td is not None and not td.get("secrets"), td)
aws("wait for the Aurora instances", "rds", "wait", "db-instance-available", "--db-instance-identifier",
    "app-db-2" if PROD else "app-db-1")
c = aws("Aurora cluster state", "rds", "describe-db-clusters", "--db-cluster-identifier", "app-db")
if PROD:
    ok, what = g(c, "DBClusters", 0, "MultiAZ") is True, "Aurora is Multi-AZ (writer and reader in different AZs)"
else:
    sv2 = g(c, "DBClusters", 0, "ServerlessV2ScalingConfiguration") or {}
    ok, what = sv2.get("MinCapacity") == 0 and sv2.get("MaxCapacity") == 4, "Aurora Serverless v2 scales between 0 and 4 ACUs"
RESULTS.append((SECTION[0], what, "OK" if ok else "FAIL", ""))
print(f"  [{'OK' if ok else 'FAIL'}] {what}")
nat_count = len(g(aws("NAT gateways", "ec2", "describe-nat-gateways"), "NatGateways") or [])
ok = nat_count == (3 if PROD else 1)
RESULTS.append((SECTION[0], f"{nat_count} NAT gateway(s), as the profile wants", "OK" if ok else "FAIL", ""))
print(f"  [{'OK' if ok else 'FAIL'}] {nat_count} NAT gateway(s), as the profile wants")
# The connection budget: every pool at its largest must fit in what the proxy may open, also during a deployment, when
# the old and the new tasks run side by side (maximumPercent 200). max_connections for Aurora PostgreSQL is
# LEAST(DBInstanceClassMemory/9531392, 5000): about 1,800 on a db.r7g.large (16 GiB).
if PROD:
    pool_percent = g(aws("RDS Proxy pool settings", "rds", "describe-db-proxy-target-groups", "--db-proxy-name", "app-db-proxy"),
                     "TargetGroups", 0, "ConnectionPoolConfig", "MaxConnectionsPercent") or 0
    limit  = int(1800 * pool_percent / 100)
    budget = {"api": (API_MAX, 10), "workers": (WORKERS_MAX, 5), "outbox": (1, 2)}
    used   = 2 * sum(tasks * per for tasks, per in budget.values())
    check(f"connection budget: {used} during a deployment at full scale-out <= {limit} the proxy may open", used <= limit)
    for svc, (tasks, per) in budget.items(): print(f"        {svc:8} {tasks:3} tasks x {per:2} connections x 2 = {tasks * per * 2}")

fails = [r for r in RESULTS if r[2] not in ("OK", "OK (refused as expected)")]
print(f"\n{len(RESULTS)} steps, {len(fails)} not OK")
for f in fails: print("  -", f[0], "|", f[1], "|", f[3])
sys.exit(1 if fails else 0)
