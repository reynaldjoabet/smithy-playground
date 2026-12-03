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

## Production hardening

The design above runs. These eight additions make it safe to change, cheap to keep around, and proven rather than assumed. [scripts/provision-architecture.py](../../scripts/provision-architecture.py) builds and tests the parts the local AWS Emulator can run; they're marked *(provisioned)* below.

### 1. Schema changes without downtime

Database migrations are the one deploy step that can't be rolled back by switching traffic, so they get their own rules:
- **A one-off task, before the deploy** *(provisioned)*. The pipeline runs the `app-migrate` task definition (Flyway, credentials from the cluster's managed secret) with `aws ecs run-task`, waits for it to exit, and deploys only if it exited 0.
- **Straight to the cluster endpoint, not through RDS Proxy.** DDL pins a proxied session to one database connection anyway, and a migration wants a single, plain connection.
- **Expand, then contract.** During a blue/green deploy the old and the new version run at the same time against one database, so every schema change must work with both. Renaming `name` to `full_name` takes three releases:

| Release | Database change | Application |
|---|---|---|
| 1. Expand | add `full_name`, nullable; backfill it in batches | writes both columns, reads `name` |
| 2. Switch | none | writes both, reads `full_name` |
| 3. Contract | drop `name` | writes and reads `full_name` only |

- **No long locks.** Set `lock_timeout` (say `5s`) so a migration that can't get its lock fails instead of queuing every query behind it. Build indexes with `CREATE INDEX CONCURRENTLY`, which can't run in a transaction: give that script a `.sql.conf` file with `executeInTransaction=false`. Add a `NOT NULL` rule as a `CHECK (...) NOT VALID` constraint, then `VALIDATE CONSTRAINT` in a later step, which doesn't block writes.

### 2. Database failover, and IAM tokens

The application connects through RDS Proxy, and the proxy already handles a failover for it: it keeps client connections open and reconnects to the new writer, which is faster than waiting for the cluster's DNS name to move.

The [AWS Advanced JDBC Wrapper](https://github.com/aws/aws-advanced-jdbc-wrapper) still helps in two places:
- **Through the proxy, its `iam` plugin.** With IAM authentication, every new connection needs a token that is valid for 15 minutes. The plugin generates and caches tokens, so the pool never has to. A token is only checked when a connection opens; open connections outlive it.
- **On direct connections, its `failover2` and `efm2` plugins.** Migrations and anything else that skips the proxy should use the cluster endpoint with these, so a failover is detected and handled in seconds rather than after a TCP timeout. Don't enable the failover plugins behind RDS Proxy; the proxy already does that job.

```text
# through the proxy (the application)
jdbc:aws-wrapper:postgresql://app-db-proxy.proxy-xxxx.us-east-1.rds.amazonaws.com:5432/app
  ?wrapperPlugins=iam&sslmode=require

# direct to the cluster (migrations)
jdbc:aws-wrapper:postgresql://app-db.cluster-xxxx.us-east-1.rds.amazonaws.com:5432/app
  ?wrapperPlugins=failover2,efm2&sslmode=require
```

The query string belongs on the same line as the host; it's split here only to fit the page.

### 3. A connection budget

Auto scaling adds tasks, and every task opens its own pool, so the database's connection limit is reached by scaling out, at the worst moment. Write the budget down and check it whenever a maximum changes:

| Service | Tasks at most | Pool size | Connections |
|---|---|---|---|
| `api` | 30 | 10 | 300 |
| `workers` | 10 | 5 | 50 |
| `outbox` | 2 | 2 | 4 |
| **Total** | | | **354** |

The limit it must stay under: Aurora PostgreSQL's `max_connections` is `LEAST(DBInstanceClassMemory/9531392, 5000)`, about 1,800 on a `db.r7g.large`, and the proxy may use 90% of it *(provisioned: `MaxConnectionsPercent=90`)*, about 1,620. The script checks the total against that.

- **Size pools by what the database can do, not by threads.** With virtual threads, thousands of requests can wait for a connection; the pool is what limits load on the database, so keep it small.
- **Alarm on the proxy's metrics:** `DatabaseConnections` above 80% of `MaxDatabaseConnectionsAllowed`, and `DatabaseConnectionsBorrowLatency` rising, which means requests are queuing for connections.

### 4. Idempotency, fully

Refusing a retry isn't enough: the client retried because it never saw the answer, so it should get that answer. The API stores each request's outcome by its `Idempotency-Key` header *(provisioned and tested)*:

| The key is | A request with that key gets |
|---|---|
| absent | the key is claimed as `IN_PROGRESS` (conditional put), and the request runs |
| `IN_PROGRESS` | `409 Conflict` with `Retry-After`: the first attempt is still running |
| `COMPLETED` | the stored status and body of the first attempt, without running it again |
| present, but for a different body | `422`: the key was reused for another request (compare a hash of the body) |

- **A claim can be orphaned** if the task dies mid-request. Give the claim a lease (`lockedUntil`), and let a retry take over a claim whose lease has expired.
- **Keys expire** with DynamoDB TTL, after 24 hours.
- **If the request's effect is one Postgres transaction**, keeping the idempotency row in the same transaction is stronger still: the claim and the effect commit or roll back together.
- **Consumers use the same table** *(provisioned and tested)*: before handling an event, a consumer writes `consumer#<name>#<eventId>` with a condition, and drops the event if the key is already there. SQS delivers at least once, so this is what makes a redelivery harmless.

### 5. The outbox in detail

```sql
CREATE TABLE outbox (
  id           uuid        PRIMARY KEY,         -- the event id consumers deduplicate on
  aggregate_id text        NOT NULL,            -- e.g. the order id
  type         text        NOT NULL,            -- OrderPlaced
  payload      jsonb       NOT NULL,
  created_at   timestamptz NOT NULL DEFAULT now(),
  published_at timestamptz
);
CREATE INDEX outbox_unpublished ON outbox (created_at) WHERE published_at IS NULL;

-- The outbox service, in a loop:
SELECT id, aggregate_id, type, payload FROM outbox
 WHERE published_at IS NULL ORDER BY created_at LIMIT 100
   FOR UPDATE SKIP LOCKED;
-- publish each row, then, in the same transaction:
UPDATE outbox SET published_at = now() WHERE id = ANY(:published);
```

- **Every event has an id,** and it's the one consumers deduplicate on. A crash between publishing and marking a row publishes it again, which is why consumers must be idempotent.
- **Order per aggregate** needs a FIFO path: SNS FIFO to SQS FIFO queues, with the aggregate id as the message group and the event id as the deduplication id. Standard SNS, SQS and EventBridge don't keep order. With several outbox pollers, `SKIP LOCKED` can publish one aggregate's events out of order too, so run one poller, or partition the rows between pollers by aggregate.
- **Polling or change data capture.** Polling is simple and adds about a second of latency. Reading Aurora's logical replication stream (Debezium on MSK Connect) removes the polling load but adds a system to run. Start with polling.
- **Clean up:** delete published rows after a few days, or partition the table by day and drop old partitions.
- **Replaying a DLQ** *(provisioned and tested)*: fix the bug, deploy, then `aws sqs start-message-move-task --source-arn <dlq-arn>` moves the messages back to the queue they came from. `list-message-move-tasks` shows the progress.

### 6. Supply chain

- **An SBOM for every image:** CycloneDX for the JVM dependencies, and Syft for the image's operating system packages, stored with the build.
- **Sign images and verify before deploying:** AWS Signer with Notation, or Sigstore's cosign. ECS has no admission check of its own, so the pipeline verifies the signature before it registers the task definition.
- **Continuous scanning that gates deploys** *(provisioned: ECR enhanced scanning)*: Amazon Inspector rescans every image when new CVEs are published, not just on push. The pipeline refuses to deploy an image with a critical finding that has a fix.
- **Pin base images by digest,** and keep dependencies current with Scala Steward, Renovate or Dependabot.

### 7. Proving it in real AWS

The emulator checks the configuration and the API behaviour. It doesn't run containers, move traffic or fail over a database, so those need real AWS:
- **A short-lived environment per release,** built from the same infrastructure code, with smoke tests that cover what the emulator can't: health checks, graceful shutdown under load, a blue/green switch and its rollback. Delete it afterwards.
- **CloudWatch Synthetics canaries** run the key user journeys (sign in, place an order) every few minutes from outside, and alarm when one fails.
- **AWS Fault Injection Service game days:** fail over the database (`aws:rds:failover-db-cluster`), stop tasks (`aws:ecs:stop-task`), cut a subnet off (`aws:network:disrupt-connectivity`), or run the AZ power interruption scenario, and measure the result against the SLOs.

### 8. Cheaper non-production

Most of the production cost is redundancy that a test environment doesn't need. `scripts/provision-architecture.py --env nonprod` builds the same design with these differences *(provisioned and tested)*:

| | Production | Non-production |
|---|---|---|
| NAT gateways | one per AZ (3) | one, shared by all AZs |
| Aurora | writer and reader, `db.r7g.large`, in different AZs | one Serverless v2 instance, 0 to 4 ACUs, pauses when idle |
| API tasks | 3 to 30 | 1 to 3 |
| Fargate capacity | on-demand by default | Spot by default |
| Deletion protection | on | off |

Scheduled scaling to zero tasks outside working hours, and shorter log retention, cut it further. A Serverless v2 instance that has paused takes about 15 seconds to resume, which a test environment can live with.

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
