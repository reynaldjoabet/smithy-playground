# A production architecture on AWS for a JVM app

A reference design for a production web product written in Java or Scala: a web or mobile front end, a JSON API, data that fits a relational model, a small team, and one Region to start. Every choice is the boring, managed option, so the team spends its time on the product, not on running infrastructure.

It builds on [the AWS security baseline](../aws-security/README.md) and [AWS VPC networking](../aws-networking/vpc.md), which explain the accounts, guardrails, subnets and security groups underneath it.

## The picture

```text
                                      Users: browser, mobile app
                                                  │
                                                  ▼
┌─ Edge (global) ──────────────────────────────────────────────────────────────────────────────┐
│ Route 53 (DNS)  ->  CloudFront + AWS WAF + Shield  ->  S3 bucket: the web app (private, OAC) │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                  │ /api/*
                                                  ▼
┌─ VPC: one Region, 3 Availability Zones ──────────────────────────────────────────────────────┐
│ Public subnets   ALB (HTTPS, ACM certificate)             NAT gateway per AZ                 │
│                                                                                              │
│ App subnets      ECS on Fargate, Graviton, JVM 25 (Corretto)                                 │
│                    api        (HTTP, auto scales on requests per target)                     │
│                    workers    (consume SQS, auto scale on queue depth)                       │
│                    outbox     (publishes committed events)                                   │
│                                                                                              │
│ Data subnets     Aurora PostgreSQL (Multi-AZ) via RDS Proxy    ElastiCache (Valkey)          │
│                                                                                              │
│ VPC endpoints    S3, DynamoDB, SQS, ECR, CloudWatch Logs, Secrets Manager, KMS, STS          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                        │ events                                                │ AWS APIs
                        ▼                                                       ▼
┌─ Async ────────────────────────────────────┐   ┌─ Managed data and identity ─────────────────┐
│ EventBridge bus (or SNS)                   │   │ DynamoDB: idempotency keys, high-volume     │
│   -> SQS queue + DLQ per consumer          │   │ S3: uploads, exports (KMS)                  │
│ Step Functions: long workflows             │   │ Secrets Manager, KMS                        │
│                                            │   │ Cognito: end-user sign-in                   │
└────────────────────────────────────────────┘   └─────────────────────────────────────────────┘

┌─ Cross-cutting ──────────────────────────────────────────────────────────────────────────────┐
│ Observability  OpenTelemetry Java agent -> CloudWatch (logs, metrics, Application Signals),  │
│                X-Ray traces, alarms -> SNS -> on-call                                        │
│ Delivery       GitHub Actions (OIDC) -> ECR (scan) -> ECS blue/green, rollback on alarms;    │
│                infrastructure as code (CDK or Terraform)                                     │
│ Security       separate accounts, CloudTrail, GuardDuty, Security Hub, AWS Backup            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## The layers and why

### Edge

- **CloudFront** serves the web app from a private S3 bucket. It also proxies `/api/*` to the load balancer, so there's one domain, no CORS, and TLS ends close to the user.
- **WAF** on CloudFront blocks the common attacks and rate-limits clients before traffic reaches your code.
- The ALB accepts traffic only from CloudFront's managed prefix list, so nobody can go around the WAF.

### Compute: ECS on Fargate

- **Why not EKS:** Kubernetes is worth it only with a platform team or a hard requirement. ECS does the same job here with nothing to upgrade.
- **Why not Lambda:** a JVM pays for cold starts and per-request pricing. Lambda fits glue code (S3 triggers, scheduled jobs), with SnapStart if it's Java.
- **Graviton (arm64):** about 20% cheaper for the same throughput, and the JVM runs on it without changes.
- **One image, several services:** the `api`, `workers` and `outbox` roles scale independently. Each has its own task role with only the permissions that role needs.

### Data

- **Aurora PostgreSQL** is the system of record:
  - Multi-AZ with a reader instance, created with an explicit `--availability-zone` different from the writer's. Without it, both instances can land in the same zone, and the cluster reports `MultiAZ: false`;
  - **RDS Proxy** in front, so scaling out many JVM connection pools doesn't exhaust the database's connections;
  - IAM authentication, or a Secrets Manager password that rotates.
- **DynamoDB** is for what Postgres does badly at scale: idempotency keys with a TTL, very high write rates, and simple key lookups.
- **ElastiCache (Valkey)** holds the cache, rate-limit counters and sessions. It's never the only copy of anything.
- **S3** stores files. Clients upload with pre-signed URLs, so the bytes never pass through the JVM.

### Async

- **The transactional outbox:** an API request writes its business row and an `outbox` row in **one** database transaction. A small `outbox` service then publishes those rows to EventBridge. This is the pattern that keeps the database and the events consistent. Publishing directly from the request handler loses events whenever the process crashes between the commit and the publish.
- **One SQS queue per consumer,** each with a dead-letter queue (DLQ) and an alarm on it. Consumers must be idempotent, because SQS delivers at least once.
- **Step Functions** for anything that takes minutes or spans services: retries, timeouts and compensating steps, without a home-grown state machine.
- **MSK (Kafka)** only if you need replay, ordering per key at high volume, or stream processing. SQS and EventBridge cover most products, with nothing to operate.

### Identity

- **End users:** Cognito, or your existing identity provider, issues the tokens, and the API validates the JWT.
- **Service-to-service:** IAM roles, with no shared secrets.
- **People and CI:** IAM Identity Center and GitHub OIDC, as in [the security baseline](../aws-security/README.md).

## JVM specifics that matter in production

- **Memory:** set `-XX:MaxRAMPercentage=75` and size the task's memory. The JVM respects container limits, but its default heap is only a quarter of RAM. Leave room for metaspace, threads and direct buffers.
- **Graceful shutdown:** ECS sends SIGTERM, then SIGKILL after `stopTimeout` (at most 120 s on Fargate). In that window, stop accepting work, finish requests in flight, and stop polling SQS. Also lower the ALB's deregistration delay from 300 s to about 30 s, or deploys crawl.
- **Health checks:** liveness means "the process works" and must not touch the database. Readiness means "can serve traffic". If one database outage fails every liveness check, ECS restarts every task at once.
- **Timeouts everywhere:** HTTP clients, JDBC (`socketTimeout`), SDK calls. Retry with backoff and jitter, only on operations that are idempotent, and set a client idempotency token on writes.
- **Concurrency:** virtual threads (Java 21+) with blocking JDBC, or cats-effect/ZIO with an async stack. Either one handles thousands of connections. Don't mix blocking calls into an event loop.
- **Scala stack:** http4s or Tapir on the HTTP side, Doobie or Skunk for Postgres, and AWS SDK v2 or this repo's generated clients ([A Scala client generator](../smithy/scala-client.md)). Define the API in **Smithy** and generate the server routes and the clients from it: that's the contract between teams.
- **Startup:** Fargate start-up plus JIT warm-up takes tens of seconds. Keep a minimum task count, scale out early (target about 60% CPU), and consider AppCDS for faster starts.

## Running it

- **Observability:**
  - structured JSON logs with a trace id on every line;
  - the OpenTelemetry Java agent for traces and metrics;
  - **alarms on symptoms, not causes:** error rate, p99 latency, DLQ depth, queue age;
  - a dashboard per service, and an SLO per user-facing endpoint.
- **Delivery:** every commit builds one image, scanned in ECR, then deployed to staging and production. ECS blue/green shifts traffic and rolls back automatically if alarms fire. All infrastructure is code: CDK works in Java, or use Terraform.
- **Resilience:**
  - everything Multi-AZ;
  - Aurora with point-in-time recovery;
  - AWS Backup copying to a separate backup account (so ransomware in the workload account can't delete the backups);
  - DynamoDB with PITR.
- **Disaster recovery:** start with backups you've actually restored. Add a pilot-light second Region (Aurora Global Database, ECR replication, infrastructure ready to deploy) only when the business needs a recovery time of under an hour.
- **Cost:**
  - **NAT gateways:** VPC endpoints remove most of their data-processing charges;
  - **Pricing:** Graviton and Savings Plans;
  - **Workers:** Fargate Spot for workers that can be interrupted (check that it supports the architecture you run);
  - **Alerts:** Budgets and Cost Anomaly Detection on day one.

## What to leave out at first

Leave these out until a measured need appears:
- EKS, a service mesh, or many microservices: start with one modular service, split later;
- active-active multi-Region;
- Kafka;
- a self-managed database.

Each of these adds an operational burden, and a small team pays for it before it pays back.

## Further reading

- [AWS Well-Architected Framework](https://docs.aws.amazon.com/wellarchitected/latest/framework/welcome.html)
- [Transactional outbox pattern](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/transactional-outbox.html) (AWS Prescriptive Guidance)
- In this repo: [the AWS security baseline](../aws-security/README.md), [AWS VPC networking](../aws-networking/vpc.md), [Ports and sockets](../aws-networking/ports.md), [RPC](../smithy/rpc.md).
