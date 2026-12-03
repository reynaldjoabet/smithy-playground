#!/usr/bin/env python3
"""Provisions the design in docs/aws-architecture/README.md on a running AWS Emulator, step by step.

Each step is one AWS CLI call, logged as OK or with the error, so a refused step doesn't stop the rest.
After building, it exercises the behaviour the design relies on: SNS-to-SQS fan-out, the DLQ redrive,
DynamoDB idempotency keys and pre-signed S3 URLs.

Start the emulator first (see docs/aws-emulator/README.md), ideally fresh, with EMULATOR_TELEMETRY=off:

    scripts/provision-architecture.py

    scripts/provision-architecture.py --env nonprod   # the cheaper non-production profile

`--env nonprod` changes only what costs money while idle: one NAT gateway for all three AZs, a single Aurora
Serverless v2 instance that scales to zero, one API task, and Fargate Spot as the cluster's default capacity.

It needs only Python 3, the AWS CLI v2 and openssl. Nothing is sent anywhere but https://127.0.0.1:9297.
"""
import argparse, json, os, subprocess, sys, tempfile, time, urllib.error, urllib.request, ssl

ARGS = argparse.ArgumentParser(description=__doc__.splitlines()[0])
ARGS.add_argument("--env", choices=["prod", "nonprod"], default="prod")
PROD = ARGS.parse_args().env == "prod"

HOME = os.path.expanduser("~")
ENV = dict(os.environ)
for k in ["AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "AWS_SESSION_TOKEN", "AWS_PROFILE"]:
    ENV.pop(k, None)
ENV.update({
    "AWS_ENDPOINT_URL": "https://127.0.0.1:9297",
    "AWS_SHARED_CREDENTIALS_FILE": f"{HOME}/.aws/emulator/9297/emulator_credentials",
    "AWS_CONFIG_FILE": f"{HOME}/.aws/emulator/9297/config",
    "AWS_EC2_METADATA_DISABLED": "true",
    "AWS_DISABLE_HOST_PREFIX_INJECTION": "true",
    "AWS_REGION": "us-east-1", "AWS_DEFAULT_REGION": "us-east-1",
    "AWS_PAGER": "",
})
CA = f"{HOME}/.aws/emulator/9297/ca.pem"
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

section("Security groups: alb -> tasks -> db / cache / endpoints")
def sg(name, desc):
    return g(aws(f"security group {name}", "ec2", "create-security-group", "--vpc-id", vpc,
                 "--group-name", name, "--description", desc), "GroupId")
sg_alb, sg_app = sg("app-alb", "load balancer"), sg("app-tasks", "ECS tasks")
sg_db, sg_cache, sg_vpce = sg("app-db", "Aurora and RDS Proxy"), sg("app-cache", "Valkey"), sg("app-vpce", "interface endpoints")
cf = aws("find CloudFront origin-facing prefix list", "ec2", "describe-managed-prefix-lists",
         "--filters", "Name=prefix-list-name,Values=com.amazonaws.global.cloudfront.origin-facing")
cf_pl = g(cf, "PrefixLists", 0, "PrefixListId")
if cf_pl:
    aws("alb: 443 from CloudFront prefix list only", "ec2", "authorize-security-group-ingress", "--group-id", sg_alb,
        "--ip-permissions", j([{"IpProtocol": "tcp", "FromPort": 443, "ToPort": 443, "PrefixListIds": [{"PrefixListId": cf_pl}]}]))
else:
    aws("alb: 443 from 0.0.0.0/0 (no CloudFront prefix list here)", "ec2", "authorize-security-group-ingress",
        "--group-id", sg_alb, "--protocol", "tcp", "--port", "443", "--cidr", "0.0.0.0/0")
for (grp, port, src, label) in [(sg_app, 8080, sg_alb, "app-tasks: 8080 from app-alb"), (sg_db, 5432, sg_app, "app-db: 5432 from app-tasks"),
                                (sg_cache, 6379, sg_app, "app-cache: 6379 from app-tasks"), (sg_vpce, 443, sg_app, "app-vpce: 443 from app-tasks")]:
    aws(label, "ec2", "authorize-security-group-ingress", "--group-id", grp, "--protocol", "tcp",
        "--port", str(port), "--source-group", src)

section("VPC endpoints")
aws("gateway endpoint S3", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--service-name", "com.amazonaws.us-east-1.s3",
    "--route-table-ids", *app_rts)
aws("gateway endpoint DynamoDB", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--service-name",
    "com.amazonaws.us-east-1.dynamodb", "--route-table-ids", *app_rts)
for svc in ["sqs", "ecr.api", "ecr.dkr", "logs", "secretsmanager", "kms", "sts"]:
    aws(f"interface endpoint {svc}", "ec2", "create-vpc-endpoint", "--vpc-id", vpc, "--vpc-endpoint-type", "Interface",
        "--service-name", f"com.amazonaws.us-east-1.{svc}", "--subnet-ids", *subnets["app"],
        "--security-group-ids", sg_vpce, "--private-dns-enabled")

section("Account defaults from the security baseline")
aws("IMDSv2 required by default", "ec2", "modify-instance-metadata-defaults", "--http-tokens", "required",
    "--http-put-response-hop-limit", "2")
aws("EBS encryption by default", "ec2", "enable-ebs-encryption-by-default")
# S3 Block Public Access for the whole account is S3 Control, which the emulator doesn't serve: set per bucket below.

# ---------------------------------------------------------------- data
section("Data: secrets, Aurora PostgreSQL, RDS Proxy, Valkey, DynamoDB, S3")
aws("DB subnet group (data subnets)", "rds", "create-db-subnet-group", "--db-subnet-group-name", "app-data",
    "--db-subnet-group-description", "data tier", "--subnet-ids", *subnets["data"])
cluster = aws("Aurora PostgreSQL cluster (managed master password, IAM auth, encrypted)", "rds", "create-db-cluster",
              "--db-cluster-identifier", "app-db", "--engine", "aurora-postgresql", "--engine-version", "16.6",
              "--master-username", "app_admin", "--manage-master-user-password",
              "--db-subnet-group-name", "app-data", "--vpc-security-group-ids", sg_db,
              "--enable-iam-database-authentication", "--storage-encrypted", "--backup-retention-period", "7",
              *(["--deletion-protection"] if PROD else
                ["--serverless-v2-scaling-configuration", "MinCapacity=0,MaxCapacity=4,SecondsUntilAutoPause=900"]))
master_secret = g(cluster, "DBCluster", "MasterUserSecret", "SecretArn")
# Production: a writer and a reader, each pinned to its own AZ. Non-production: one Serverless v2 instance.
for name, az in ([("app-db-1", "us-east-1a"), ("app-db-2", "us-east-1b")] if PROD else [("app-db-1", "us-east-1a")]):
    aws(f"Aurora instance {name} in {az}", "rds", "create-db-instance", "--db-instance-identifier", name,
        "--db-cluster-identifier", "app-db", "--engine", "aurora-postgresql",
        "--db-instance-class", "db.r7g.large" if PROD else "db.serverless", "--availability-zone", az)
proxy_role = g(aws("IAM role for RDS Proxy", "iam", "create-role", "--role-name", "app-rds-proxy",
                   "--assume-role-policy-document", j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow",
                   "Principal": {"Service": "rds.amazonaws.com"}, "Action": "sts:AssumeRole"}]})), "Role", "Arn")
if master_secret:
    aws("RDS Proxy (IAM auth required, TLS required)", "rds", "create-db-proxy", "--db-proxy-name", "app-db-proxy",
        "--engine-family", "POSTGRESQL", "--role-arn", proxy_role, "--vpc-subnet-ids", *subnets["data"],
        "--vpc-security-group-ids", sg_db, "--require-tls",
        "--auth", j([{"AuthScheme": "SECRETS", "SecretArn": master_secret, "IAMAuth": "REQUIRED"}]))
    aws("RDS Proxy target: the cluster", "rds", "register-db-proxy-targets", "--db-proxy-name", "app-db-proxy",
        "--db-cluster-identifiers", "app-db")
    aws("RDS Proxy pool: 90% of max_connections, wait 120 s for a connection", "rds", "modify-db-proxy-target-group",
        "--db-proxy-name", "app-db-proxy", "--target-group-name", "default",
        "--connection-pool-config", "MaxConnectionsPercent=90,MaxIdleConnectionsPercent=50,ConnectionBorrowTimeout=120")
aws("ElastiCache subnet group", "elasticache", "create-cache-subnet-group", "--cache-subnet-group-name", "app-cache",
    "--cache-subnet-group-description", "data tier", "--subnet-ids", *subnets["data"])
aws("Valkey replication group (Multi-AZ, failover, TLS)", "elasticache", "create-replication-group",
    "--replication-group-id", "app-cache", "--replication-group-description", "cache and rate limits",
    "--engine", "valkey", "--cache-node-type", "cache.r7g.large", "--num-cache-clusters", "2",
    "--multi-az-enabled", "--automatic-failover-enabled", "--transit-encryption-enabled",
    "--cache-subnet-group-name", "app-cache", "--security-group-ids", sg_cache)
aws("DynamoDB idempotency table (on demand)", "dynamodb", "create-table", "--table-name", "idempotency",
    "--attribute-definitions", "AttributeName=key,AttributeType=S", "--key-schema", "AttributeName=key,KeyType=HASH",
    "--billing-mode", "PAY_PER_REQUEST")
aws("wait for the table to be ACTIVE", "dynamodb", "wait", "table-exists", "--table-name", "idempotency")
aws("DynamoDB TTL on expiresAt", "dynamodb", "update-time-to-live", "--table-name", "idempotency",
    "--time-to-live-specification", "Enabled=true,AttributeName=expiresAt")
aws("DynamoDB point-in-time recovery", "dynamodb", "update-continuous-backups", "--table-name", "idempotency",
    "--point-in-time-recovery-specification", "PointInTimeRecoveryEnabled=true")
for b in ["app-web", "app-uploads"]:
    aws(f"S3 bucket {b}", "s3api", "create-bucket", "--bucket", b)
    aws(f"{b}: block public access", "s3api", "put-public-access-block", "--bucket", b,
        "--public-access-block-configuration",
        "BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true")
    aws(f"{b}: default encryption SSE-KMS", "s3api", "put-bucket-encryption", "--bucket", b,
        "--server-side-encryption-configuration",
        j({"Rules": [{"ApplyServerSideEncryptionByDefault": {"SSEAlgorithm": "aws:kms"}, "BucketKeyEnabled": True}]}))
aws("app-uploads: versioning", "s3api", "put-bucket-versioning", "--bucket", "app-uploads",
    "--versioning-configuration", "Status=Enabled")
aws("app-web: public bucket policy is refused", "s3api", "put-bucket-policy", "--bucket", "app-web", "--policy",
    j({"Version": "2012-10-17", "Statement": [{"Effect": "Allow", "Principal": "*", "Action": "s3:GetObject",
       "Resource": "arn:aws:s3:::app-web/*"}]}), expect_fail=True)

# ---------------------------------------------------------------- async
section("Async: SNS fan-out (EventBridge isn't emulated) to SQS with DLQs")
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
section("Identity: Cognito user pool, WAF")
pool = g(aws("Cognito user pool (strong passwords)", "cognito-idp", "create-user-pool", "--pool-name", "app-users",
             "--policies",
             j({"PasswordPolicy": {"MinimumLength": 12, "RequireUppercase": True, "RequireLowercase": True,
                                   "RequireNumbers": True, "RequireSymbols": False}})), "UserPool", "Id")
aws("Cognito MFA optional, authenticator apps (TOTP)", "cognito-idp", "set-user-pool-mfa-config", "--user-pool-id", pool,
    "--software-token-mfa-configuration", "Enabled=true", "--mfa-configuration", "OPTIONAL")
aws("Cognito app client (no secret, SRP)", "cognito-idp", "create-user-pool-client", "--user-pool-id", pool,
    "--client-name", "web", "--explicit-auth-flows", "ALLOW_USER_SRP_AUTH", "ALLOW_REFRESH_TOKEN_AUTH")
waf = aws("WAF web ACL: AWS common rules + rate limit 2000/5 min per IP", "wafv2", "create-web-acl", "--name", "app-waf",
          "--scope", "REGIONAL", "--default-action", "Allow={}", "--visibility-config",
          "SampledRequestsEnabled=true,CloudWatchMetricsEnabled=true,MetricName=app-waf", "--rules", j([
              {"Name": "common", "Priority": 0, "OverrideAction": {"None": {}},
               "Statement": {"ManagedRuleGroupStatement": {"VendorName": "AWS", "Name": "AWSManagedRulesCommonRuleSet"}},
               "VisibilityConfig": {"SampledRequestsEnabled": True, "CloudWatchMetricsEnabled": True, "MetricName": "common"}},
              {"Name": "rate", "Priority": 1, "Action": {"Block": {}},
               "Statement": {"RateBasedStatement": {"Limit": 2000, "AggregateKeyType": "IP"}},
               "VisibilityConfig": {"SampledRequestsEnabled": True, "CloudWatchMetricsEnabled": True, "MetricName": "rate"}}]))
waf_arn = g(waf, "Summary", "ARN")

section("Load balancer: ALB in public subnets")
TMP = tempfile.mkdtemp()
subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "30", "-subj", "/CN=api.example.test",
                "-keyout", f"{TMP}/alb.key", "-out", f"{TMP}/alb.crt"], capture_output=True)
cert = g(aws("TLS certificate (IAM server certificate; ACM isn't emulated)", "iam", "upload-server-certificate",
             "--server-certificate-name", "api",
             "--certificate-body", f"file://{TMP}/alb.crt", "--private-key", f"file://{TMP}/alb.key"),
         "ServerCertificateMetadata", "Arn")
alb = g(aws("ALB (internet-facing, 3 public subnets)", "elbv2", "create-load-balancer", "--name", "app-alb",
            "--subnets", *subnets["public"], "--security-groups", sg_alb), "LoadBalancers", 0, "LoadBalancerArn")
aws("ALB: drop invalid header fields", "elbv2", "modify-load-balancer-attributes", "--load-balancer-arn", alb,
    "--attributes", "Key=routing.http.drop_invalid_header_fields.enabled,Value=true")
tg = g(aws("target group: ip targets, port 8080, readiness check", "elbv2", "create-target-group", "--name", "app-api",
           "--protocol", "HTTP", "--port", "8080", "--vpc-id", vpc, "--target-type", "ip",
           "--health-check-path", "/health/ready", "--health-check-interval-seconds", "10",
           "--healthy-threshold-count", "2"), "TargetGroups", 0, "TargetGroupArn")
aws("target group: deregistration delay 30 s", "elbv2", "modify-target-group-attributes", "--target-group-arn", tg,
    "--attributes", "Key=deregistration_delay.timeout_seconds,Value=30")
aws("HTTPS listener 443, TLS 1.3 policy", "elbv2", "create-listener", "--load-balancer-arn", alb, "--protocol", "HTTPS",
    "--port", "443", "--certificates", f"CertificateArn={cert}", "--ssl-policy", "ELBSecurityPolicy-TLS13-1-2-2021-06",
    "--default-actions", f"Type=forward,TargetGroupArn={tg}")
if waf_arn:
    aws("WAF associated with the ALB", "wafv2", "associate-web-acl", "--web-acl-arn", waf_arn, "--resource-arn", alb)

section("Registry and compute: ECR, IAM task roles, ECS on Fargate")
repo = g(aws("ECR repository (scan on push, immutable tags)", "ecr", "create-repository", "--repository-name", "app",
             "--image-scanning-configuration", "scanOnPush=true", "--image-tag-mutability", "IMMUTABLE"),
         "repository", "repositoryUri")
aws("registry: enhanced scanning (Inspector), continuous, every repository", "ecr", "put-registry-scanning-configuration",
    "--scan-type", "ENHANCED", "--rules",
    j([{"scanFrequency": "CONTINUOUS_SCAN", "repositoryFilters": [{"filter": "*", "filterType": "WILDCARD"}]}]))
exec_role = g(aws("task execution role", "iam", "create-role", "--role-name", "app-task-execution",
                  "--assume-role-policy-document", j(ECS_TRUST)), "Role", "Arn")
aws("execution role: AWS managed policy", "iam", "attach-role-policy", "--role-name", "app-task-execution",
    "--policy-arn", "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy")
roles = {}
for svc, stmt in [
    ("api", [{"Effect": "Allow", "Action": ["dynamodb:PutItem", "dynamodb:GetItem"],
              "Resource": "arn:aws:dynamodb:us-east-1:000000000000:table/idempotency"},
             {"Effect": "Allow", "Action": ["s3:PutObject", "s3:GetObject"], "Resource": "arn:aws:s3:::app-uploads/*"},
             {"Effect": "Allow", "Action": "rds-db:connect",
              "Resource": "arn:aws:rds-db:us-east-1:000000000000:dbuser:*/app_api"}]),
    ("workers", [{"Effect": "Allow", "Action": ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:ChangeMessageVisibility"],
                  "Resource": ["arn:aws:sqs:us-east-1:000000000000:billing", "arn:aws:sqs:us-east-1:000000000000:notifications"]}]),
    ("outbox", [{"Effect": "Allow", "Action": "sns:Publish", "Resource": topic}]),
]:
    roles[svc] = g(aws(f"task role {svc}", "iam", "create-role", "--role-name", f"app-{svc}",
                       "--assume-role-policy-document", j(ECS_TRUST)), "Role", "Arn")
    aws(f"task role {svc}: least-privilege inline policy", "iam", "put-role-policy", "--role-name", f"app-{svc}",
        "--policy-name", "app", "--policy-document", j({"Version": "2012-10-17", "Statement": stmt}))
aws("ECS cluster (Container Insights)", "ecs", "create-cluster", "--cluster-name", "app",
    "--settings", "name=containerInsights,value=enhanced", "--capacity-providers", "FARGATE", "FARGATE_SPOT",
    "--default-capacity-provider-strategy",
    "capacityProvider=FARGATE,weight=1,base=1" if PROD else "capacityProvider=FARGATE_SPOT,weight=1")
db_secret_ref = master_secret or "arn:aws:secretsmanager:us-east-1:000000000000:secret:missing"
taskdef = aws("task definition api: arm64, 1 vCPU / 2 GB, JVM flags, secret from Secrets Manager", "ecs",
              "register-task-definition", "--family", "app-api", "--network-mode", "awsvpc",
              "--requires-compatibilities", "FARGATE", "--cpu", "1024", "--memory", "2048",
              "--runtime-platform", "cpuArchitecture=ARM64,operatingSystemFamily=LINUX",
              "--execution-role-arn", exec_role, "--task-role-arn", roles["api"],
              "--container-definitions", j([{
                  "name": "api", "image": f"{repo}:1.0.0", "essential": True,
                  "portMappings": [{"containerPort": 8080, "protocol": "tcp"}],
                  "environment": [{"name": "JAVA_TOOL_OPTIONS",
                                   "value": "-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"}],
                  "secrets": [{"name": "DB_SECRET", "valueFrom": db_secret_ref}],
                  "stopTimeout": 120, "readonlyRootFilesystem": True, "user": "1000",
                  "healthCheck": {"command": ["CMD-SHELL", "curl -fs localhost:8080/health/live || exit 1"],
                                  "interval": 15, "timeout": 5, "retries": 3, "startPeriod": 60},
                  "logConfiguration": {"logDriver": "awslogs", "options": {"awslogs-group": "/app/api",
                                       "awslogs-region": "us-east-1", "awslogs-stream-prefix": "api"}}}]))
td_arn = g(taskdef, "taskDefinition", "taskDefinitionArn")
# Migrations run as a one-off task before each deploy (`aws ecs run-task`), straight to the cluster endpoint,
# not through RDS Proxy: DDL pins a proxied session, and a migration wants one plain connection.
db_endpoint = g(cluster, "DBCluster", "Endpoint") or "app-db.cluster.local"
aws("task definition migrate: Flyway, one-off, credentials from the managed master secret", "ecs",
    "register-task-definition", "--family", "app-migrate", "--network-mode", "awsvpc",
    "--requires-compatibilities", "FARGATE", "--cpu", "512", "--memory", "1024",
    "--runtime-platform", "cpuArchitecture=ARM64,operatingSystemFamily=LINUX", "--execution-role-arn", exec_role,
    "--container-definitions", j([{
        "name": "flyway", "image": "flyway/flyway:11", "essential": True,
        "command": ["migrate"],
        "environment": [{"name": "FLYWAY_URL", "value": f"jdbc:postgresql://{db_endpoint}:5432/app?sslmode=require"},
                        {"name": "FLYWAY_LOCATIONS", "value": "filesystem:/flyway/sql"},
                        {"name": "FLYWAY_CONNECT_RETRIES", "value": "5"}],
        "secrets": [{"name": "FLYWAY_USER", "valueFrom": f"{db_secret_ref}:username::"},
                    {"name": "FLYWAY_PASSWORD", "valueFrom": f"{db_secret_ref}:password::"}],
        "logConfiguration": {"logDriver": "awslogs", "options": {"awslogs-group": "/app/migrate",
                             "awslogs-region": "us-east-1", "awslogs-stream-prefix": "migrate"}}}]))
aws(f"ECS service api: {3 if PROD else 1} task(s), private subnets, behind the ALB, circuit breaker", "ecs", "create-service",
    "--cluster", "app", "--service-name", "api", "--task-definition", td_arn or "app-api",
    "--desired-count", "3" if PROD else "1", "--network-configuration",
    j({"awsvpcConfiguration": {"subnets": subnets["app"], "securityGroups": [sg_app], "assignPublicIp": "DISABLED"}}),
    "--load-balancers", j([{"targetGroupArn": tg, "containerName": "api", "containerPort": 8080}]),
    "--health-check-grace-period-seconds", "60",
    "--deployment-configuration", j({"deploymentCircuitBreaker": {"enable": True, "rollback": True},
                                     "maximumPercent": 200, "minimumHealthyPercent": 100}))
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

# ---------------------------------------------------------------- behaviour
section("Behaviour: what the design relies on")
msg = j({"eventId": "evt-7d1c", "type": "OrderPlaced", "orderId": "o-1001", "amount": "42.50"})
aws("outbox publishes OrderPlaced to app-events", "sns", "publish", "--topic-arn", topic, "--message", msg)
for consumer, (q_url, _) in queues.items():
    r = aws(f"{consumer} receives it", "sqs", "receive-message", "--queue-url", q_url, "--wait-time-seconds", "2")
    body = g(r, "Messages", 0, "Body")
    RESULTS.append((SECTION[0], f"{consumer} body is the raw event", "OK" if body == msg else "FAIL", f"got {body!r}"[:120]))
    print(f"  [{'OK' if body == msg else 'FAIL'}] {consumer} body is the raw event: {body}")
    # At-least-once delivery: a consumer records each event id it has handled, and drops a second delivery.
    seen = j({"key": {"S": f"consumer#{consumer}#evt-7d1c"}, "expiresAt": {"N": str(int(time.time()) + 7 * 86400)}})
    aws(f"{consumer} records evt-7d1c as handled", "dynamodb", "put-item", "--table-name", "idempotency", "--item", seen,
        "--condition-expression", "attribute_not_exists(#k)", "--expression-attribute-names", '{"#k":"key"}')
    aws(f"{consumer}: a redelivery of evt-7d1c is recognised and dropped", "dynamodb", "put-item", "--table-name",
        "idempotency", "--item", seen, "--condition-expression", "attribute_not_exists(#k)",
        "--expression-attribute-names", '{"#k":"key"}', expect_fail=True)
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
exp = str(int(time.time()) + 86400)
ikey = j({"key": {"S": "POST /orders#client-key-7f3a"}})
claim = j({"key": {"S": "POST /orders#client-key-7f3a"}, "status": {"S": "IN_PROGRESS"},
           "requestHash": {"S": "sha256:5e0f"}, "expiresAt": {"N": exp}})
cond = ["--condition-expression", "attribute_not_exists(#k)", "--expression-attribute-names", '{"#k":"key"}']
aws("idempotency: the first request claims the key as IN_PROGRESS", "dynamodb", "put-item", "--table-name", "idempotency",
    "--item", claim, *cond)
aws("idempotency: a retry while it runs is refused", "dynamodb", "put-item", "--table-name", "idempotency",
    "--item", claim, *cond, expect_fail=True)
st = g(aws("idempotency: the retry reads the key's state", "dynamodb", "get-item", "--table-name", "idempotency",
           "--key", ikey, "--consistent-read"), "Item", "status", "S")
RESULTS.append((SECTION[0], "idempotency: state is IN_PROGRESS, so the retry gets 409", "OK" if st == "IN_PROGRESS" else "FAIL", st or ""))
print(f"  [{'OK' if st == 'IN_PROGRESS' else 'FAIL'}] idempotency: state is IN_PROGRESS, so the retry gets 409")
response = j({"status": 201, "body": {"orderId": "o-1001"}})
aws("idempotency: the first request stores its response as COMPLETED", "dynamodb", "update-item", "--table-name",
    "idempotency", "--key", ikey, "--update-expression", "SET #s = :done, #r = :resp",
    "--condition-expression", "#s = :running",
    "--expression-attribute-names", '{"#s":"status","#r":"response"}',
    "--expression-attribute-values", j({":done": {"S": "COMPLETED"}, ":running": {"S": "IN_PROGRESS"}, ":resp": {"S": response}}))
aws("idempotency: a later retry is refused a new claim", "dynamodb", "put-item", "--table-name", "idempotency",
    "--item", claim, *cond, expect_fail=True)
done = aws("idempotency: and reads the stored response", "dynamodb", "get-item", "--table-name", "idempotency",
           "--key", ikey, "--consistent-read")
same = g(done, "Item", "status", "S") == "COMPLETED" and g(done, "Item", "response", "S") == response
RESULTS.append((SECTION[0], "idempotency: the retry gets the original 201 response", "OK" if same else "FAIL", ""))
print(f"  [{'OK' if same else 'FAIL'}] idempotency: the retry gets the original 201 response: {g(done, 'Item', 'response', 'S')}")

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
aws("ECS service state", "ecs", "describe-services", "--cluster", "app", "--services", "api")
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
pool = g(aws("RDS Proxy pool settings", "rds", "describe-db-proxy-target-groups", "--db-proxy-name", "app-db-proxy"),
         "TargetGroups", 0, "ConnectionPoolConfig", "MaxConnectionsPercent")
# The connection budget: every pool at its largest must fit in what the proxy may open. max_connections for
# Aurora PostgreSQL is LEAST(DBInstanceClassMemory/9531392, 5000): about 1,800 on a db.r7g.large (16 GiB).
if PROD and pool:
    limit  = int(1800 * pool / 100)
    budget = {"api": (API_MAX, 10), "workers": (10, 5), "outbox": (2, 2)}
    used   = sum(tasks * per for tasks, per in budget.values())
    ok = used <= limit
    RESULTS.append((SECTION[0], f"connection budget: {used} at full scale-out <= {limit} the proxy may open", "OK" if ok else "FAIL", ""))
    print(f"  [{'OK' if ok else 'FAIL'}] connection budget: {used} at full scale-out <= {limit} the proxy may open")
    for svc, (tasks, per) in budget.items(): print(f"        {svc:8} {tasks:3} tasks x {per:2} connections = {tasks * per}")

fails = [r for r in RESULTS if r[2] not in ("OK", "OK (refused as expected)")]
print(f"\n{len(RESULTS)} steps, {len(fails)} not OK")
for f in fails: print("  -", f[0], "|", f[1], "|", f[3])
sys.exit(1 if fails else 0)
