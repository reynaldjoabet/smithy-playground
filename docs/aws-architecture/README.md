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
│ Public subnets   NAT gateway per AZ, nothing else                                            │
│                                                                                              │
│ App subnets      ALB (internal, HTTPS), reached only through a CloudFront VPC origin         │
│                  ECS on Fargate, Graviton, JVM 25 (Corretto)                                 │
│                    api        (HTTP, auto scales on requests per target)                     │
│                    workers    (consume SQS, auto scale on queue depth per task)              │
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
│ Delivery       GitHub Actions (OIDC) -> ECR (scan) -> ECS deployment, rollback on alarms;    │
│                infrastructure as code (CDK or Terraform)                                     │
│ Security       separate accounts, CloudTrail, GuardDuty, Security Hub, AWS Backup            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## The layers and why

### Edge

- **CloudFront** serves the web app from a private S3 bucket. It also proxies `/api/*` to the load balancer, so there's one domain, no CORS, and TLS ends close to the user.
- **WAF** on CloudFront blocks the common attacks and rate-limits clients before traffic reaches your code. It belongs there and not on the ALB: behind CloudFront, the ALB sees CloudFront's addresses, so a limit per IP address would count many clients as one.
- **The ALB is internal,** and CloudFront reaches it through a [VPC origin](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-vpc-origins.html), so nobody can go around the WAF. A public ALB that accepts only CloudFront's managed prefix list isn't enough: that list covers every CloudFront customer, so anyone could point a distribution of their own at it.
- **The web app's bucket uses SSE-S3.** CloudFront can read objects encrypted with KMS only if the key's policy allows it, and the policy of the AWS managed key can't be changed.

### Compute: ECS on Fargate

- **Why not EKS:** Kubernetes is worth it only with a platform team or a hard requirement. ECS does the same job here with nothing to upgrade.
- **Why not Lambda:** a JVM pays for cold starts and per-request pricing. Lambda fits glue code (S3 triggers, scheduled jobs), with SnapStart if it's Java.
- **Graviton (arm64):** about 20% cheaper for the same throughput, and the JVM runs on it without changes.
- **One image, several services:** the `api`, `workers` and `outbox` roles scale independently. Each has its own task role with only the permissions that role needs, and its own database user.
- **The master password reaches one task only:** the migration. It has an execution role of its own that may read the secret; the services sign in with IAM and hold no password.
- **A read-only root file system,** with a volume for `/tmp`, where JVM libraries unpack native code. Declare it in the image (`VOLUME /tmp`, owned by the task's user), or it belongs to root.

### Data

- **Aurora PostgreSQL** is the system of record:
  - Multi-AZ with a reader instance, created with an explicit `--availability-zone` different from the writer's. Without it, both instances can land in the same zone, and the cluster reports `MultiAZ: false`;
  - **RDS Proxy** in front, so scaling out many JVM connection pools doesn't exhaust the database's connections;
  - **IAM authentication end to end:** tasks sign in to the proxy, and the proxy to the cluster, with IAM. The proxy's role needs `rds-db:connect` for each database user, and the first migration creates those users (`GRANT rds_iam TO app_api`);
  - **its own security group for the proxy:** tasks may reach the proxy, and the proxy the cluster. With one shared group and no rule for the proxy, it can't connect to the database behind it;
  - **a customer managed KMS key,** chosen on day one. A cluster under the AWS managed key can't be [copied to a backup account](https://docs.aws.amazon.com/aws-backup/latest/devguide/create-cross-account-backup.html), and a cluster's key can't be changed later.
- **DynamoDB** is for what Postgres does badly at scale: idempotency keys with a TTL, very high write rates, and simple key lookups.
- **ElastiCache (Valkey)** holds the cache, rate-limit counters and sessions. It's never the only copy of anything.
- **S3** stores files. Clients upload with pre-signed URLs, so the bytes never pass through the JVM. Versioning needs a lifecycle rule next to it, or every old version is kept, and paid for, forever.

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
- **Health checks:** liveness means "the process works" and must not touch the database. Readiness means "this task is warmed up and not shutting down", and must not touch the database either: ECS also replaces tasks that fail the load balancer's health check. If a database outage fails either check, ECS restarts every task at once. Report the outage with a metric and an alarm instead.
- **Timeouts everywhere:** HTTP clients, JDBC (`socketTimeout`), SDK calls. Retry with backoff and jitter, only on operations that are idempotent, and set a client idempotency token on writes.
- **Concurrency:** virtual threads (Java 21+) with blocking JDBC, or cats-effect/ZIO with an async stack. Either one handles thousands of connections. Don't mix blocking calls into an event loop.
- **Scala stack:** http4s or Tapir on the HTTP side, Doobie or Skunk for Postgres, and AWS SDK v2 or this repo's generated clients ([A Scala client generator](../smithy/scala-client.md)). Define the API in **Smithy** and generate the server routes and the clients from it: that's the contract between teams.
- **Startup:** Fargate start-up plus JIT warm-up takes tens of seconds. Keep a minimum task count, scale out early (the script starts at 1,000 requests per task and minute; replace it with what a load test shows), and consider AppCDS for faster starts.

## Running it

- **Observability:**
  - structured JSON logs with a trace id on every line;
  - the OpenTelemetry Java agent for traces and metrics;
  - **alarms on symptoms, not causes** *(provisioned)*: error rate, p99 latency, DLQ depth, queue age, and waiting for a database connection;
  - **log groups made in advance,** with a retention time *(provisioned)*. By default the `awslogs` driver doesn't create them, and a task whose group is missing doesn't start;
  - a dashboard per service, and an SLO per user-facing endpoint.
- **Delivery:** every commit builds one image, scanned in ECR, then deployed to staging and production. ECS replaces the tasks and rolls back by itself if they don't start or an alarm fires *(provisioned: a rolling deployment with the circuit breaker and two alarms)*. ECS blue/green, which shifts the traffic at once and keeps the old tasks for a while, is the next step when a rollback has to take seconds. All infrastructure is code: CDK works in Java, or use Terraform.
- **Resilience:**
  - everything Multi-AZ;
  - Aurora with point-in-time recovery;
  - AWS Backup copying to a separate backup account (so ransomware in the workload account can't delete the backups);
  - DynamoDB with PITR.
- **Disaster recovery:** start with backups you've actually restored. Add a pilot-light second Region (Aurora Global Database, ECR replication, infrastructure ready to deploy) only when the business needs a recovery time of under an hour.
- **Cost:**
  - **NAT gateways:** VPC endpoints remove most of their data-processing charges;
  - **Pricing:** Graviton and Savings Plans;
  - **Workers:** Fargate Spot for workers that can be interrupted ([Graviton is supported](https://aws.amazon.com/about-aws/whats-new/2024/09/amazon-ecs-graviton-based-spot-compute-fargate/));
  - **Alerts:** Budgets and Cost Anomaly Detection on day one.

## Production hardening

The design above runs. These eight additions make it safe to change, cheap to keep around, and proven rather than assumed. [scripts/provision-architecture.py](../../scripts/provision-architecture.py) builds and tests the parts the local AWS Emulator can run; they're marked *(provisioned)* below.

### 1. Schema changes without downtime

Database migrations are the one deploy step that can't be rolled back by switching traffic, so they get their own rules:
- **A one-off task, before the deploy** *(provisioned)*. The pipeline runs the `app-migrate` task definition (Flyway in an image of our own that holds the release's SQL files, credentials from the cluster's managed secret) with `aws ecs run-task`, waits for it to exit, and deploys only if it exited 0.
- **Straight to the cluster endpoint, not through RDS Proxy.** DDL pins a proxied session to one database connection anyway, and a migration wants a single, plain connection.
- **Expand, then contract.** During a deploy the old and the new version run at the same time against one database, so every schema change must work with both. Renaming `name` to `full_name` takes three releases:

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
| `outbox` | 1 | 2 | 2 |
| **Total** | | | **352** |
| **During a deployment** | twice as many | | **704** |

The last line counts, because ECS starts the new tasks before it stops the old ones (`maximumPercent=200`).

The limit it must stay under: Aurora PostgreSQL's `max_connections` is `LEAST(DBInstanceClassMemory/9531392, 5000)`, about 1,800 on a `db.r7g.large`, and the proxy may use 90% of it *(provisioned: `MaxConnectionsPercent=90`)*, about 1,620. The script checks the deployment's total against that.

- **Size pools by what the database can do, not by threads.** With virtual threads, thousands of requests can wait for a connection; the pool is what limits load on the database, so keep it small.
- **Give up early:** a request waits at most 5 seconds for a connection *(provisioned: `ConnectionBorrowTimeout=5`)*. With the default of 120 seconds, requests pile up long after their clients have gone.
- **Alarm on the proxy's metrics:** `DatabaseConnections` above 80% of `MaxDatabaseConnectionsAllowed`, and `DatabaseConnectionsBorrowLatency` rising, which means requests are queuing for connections.

### 4. Idempotency, fully

Refusing a retry isn't enough: the client retried because it never saw the answer, so it should get that answer. The API stores each request's outcome by its `Idempotency-Key` header *(provisioned and tested)*:

| The key is | A request with that key gets |
|---|---|
| absent | the key is claimed as `IN_PROGRESS` (conditional put), and the request runs |
| `IN_PROGRESS` | `409 Conflict` with `Retry-After`: the first attempt is still running |
| `COMPLETED` | the stored status and body of the first attempt, without running it again |
| present, but for a different body | `422`: the key was reused for another request (compare a hash of the body) |

- **A claim can be orphaned** if the task dies mid-request. So a claim has an owner and a lease (`lockedUntil`), a retry takes over a claim whose lease has expired, and only the present owner can store the answer *(provisioned and tested)*. Make the lease longer than the request's timeout. The first attempt may have done part of the work before it died, so its steps must be safe to repeat.
- **Keys expire** with DynamoDB TTL, after 24 hours.
- **If the request's effect is one Postgres transaction**, keeping the idempotency row in the same transaction is stronger still: the claim and the effect commit or roll back together.
- **Consumers use the same table** *(provisioned and tested)*: a consumer claims `consumer#<name>#<eventId>`, handles the event, then marks the key `COMPLETED`, and drops an event whose key is already completed. Recording the event as handled *before* the work would lose it when the task dies in between: the redelivery would be dropped. If the effect is one Postgres transaction, insert the event id in that transaction instead.
- **Consumer keys live 15 days,** one more than the DLQ keeps a message, so a late redrive is still recognised.

### 5. The outbox in detail

```sql
CREATE TABLE outbox (
  id              uuid        PRIMARY KEY,         -- the event id consumers deduplicate on
  aggregate_id    text        NOT NULL,            -- e.g. the order id
  type            text        NOT NULL,            -- OrderPlaced
  payload         jsonb       NOT NULL,
  created_at      timestamptz NOT NULL DEFAULT now(),
  attempts        int         NOT NULL DEFAULT 0,
  next_attempt_at timestamptz NOT NULL DEFAULT now(),
  published_at    timestamptz
);
CREATE INDEX outbox_due ON outbox (next_attempt_at) WHERE published_at IS NULL;

-- The outbox service, in a loop. 1. Reserve a batch for two minutes, and commit:
WITH due AS (
  SELECT id FROM outbox
   WHERE published_at IS NULL AND next_attempt_at <= now()
   ORDER BY next_attempt_at, created_at LIMIT 100
     FOR UPDATE SKIP LOCKED
)
UPDATE outbox SET attempts = attempts + 1, next_attempt_at = now() + interval '2 minutes'
  FROM due WHERE outbox.id = due.id
RETURNING outbox.id, outbox.attempts, outbox.aggregate_id, outbox.type, outbox.payload, outbox.created_at;

-- 2. Publish the rows in the order of created_at, with a timeout well below the two minutes.
-- 3. Mark each one, if the reservation is still ours (:attempts is the number from step 1):
UPDATE outbox SET published_at = now() WHERE id = :id AND attempts = :attempts AND published_at IS NULL;
```

- **No transaction is open while publishing.** Holding one, with its row locks, would keep a database connection busy for as long as the event bus is slow. The reservation does the same job: if the service dies, the rows are due again after two minutes.
- **Every event has an id,** and it's the one consumers deduplicate on. A crash between publishing and marking a row publishes it again, which is why consumers must be idempotent.
- **Order per aggregate** needs a FIFO path: SNS FIFO to SQS FIFO queues, with the aggregate id as the message group and the event id as the deduplication id. Standard SNS, SQS and EventBridge don't keep order. A failed event is also published again after later ones. With several outbox pollers, `SKIP LOCKED` can publish one aggregate's events out of order too, so run one poller, or partition the rows between pollers by aggregate.
- **Polling or change data capture.** Polling is simple and adds about a second of latency. Reading Aurora's logical replication stream (Debezium on MSK Connect) removes the polling load but adds a system to run. Start with polling.
- **Clean up:** delete published rows after a few days, or partition the table by day and drop old partitions.
- **Replaying a DLQ** *(provisioned and tested)*: fix the bug, deploy, then `aws sqs start-message-move-task --source-arn <dlq-arn>` moves the messages back to the queue they came from. `list-message-move-tasks` shows the progress.

### 6. Supply chain

- **An SBOM for every image:** CycloneDX for the JVM dependencies, and Syft for the image's operating system packages, stored with the build.
- **Sign images and verify before deploying:** AWS Signer with Notation, or Sigstore's cosign. ECS has no admission check of its own, so the pipeline verifies the signature before it registers the task definition.
- **Continuous scanning that gates deploys** *(provisioned: ECR enhanced scanning)*: Amazon Inspector rescans every image when new CVEs are published, not just on push. The pipeline refuses to deploy an image with a critical finding that has a fix.
- **Pin base images by digest,** and keep dependencies current with Scala Steward, Renovate or Dependabot.

### 7. Proving it in real AWS

The emulator checks the configuration and the API behaviour. The script gives it no application image, so the ECS services are created but their tasks don't start, and nothing moves real traffic or fails over a database. Those need real AWS:
- **A short-lived environment per release,** built from the same infrastructure code, with smoke tests that cover what the emulator can't: health checks, graceful shutdown under load, a deployment and its rollback. Delete it afterwards.
- **CloudWatch Synthetics canaries** run the key user journeys (sign in, place an order) every few minutes from outside, and alarm when one fails.
- **AWS Fault Injection Service game days:** fail over the database (`aws:rds:failover-db-cluster`), stop tasks (`aws:ecs:stop-task`), cut a subnet off (`aws:network:disrupt-connectivity`), or run the AZ power interruption scenario, and measure the result against the SLOs.

### 8. Cheaper non-production

Most of the production cost is redundancy that a test environment doesn't need. `scripts/provision-architecture.py --env nonprod` builds the same design with these differences *(provisioned and tested)*:

| | Production | Non-production |
|---|---|---|
| NAT gateways | one per AZ (3) | one, shared by all AZs |
| Interface endpoints | seven, in every AZ | none, the traffic uses the NAT gateway |
| Aurora | writer and reader, `db.r7g.large`, in different AZs | one Serverless v2 instance, 0 to 4 ACUs, pauses when idle |
| RDS Proxy | yes | no, services connect to the cluster |
| Valkey | two `cache.r7g.large` nodes, Multi-AZ | one `cache.t4g.micro` |
| API tasks | 3 to 30 | 1 to 3 |
| Worker tasks | 2 to 10 | 1 to 2 |
| Fargate capacity | on-demand by default | Spot by default |
| Log retention | 30 days | 7 days |
| Deletion protection | on | off |

Two of these are easy to get wrong:
- **RDS Proxy keeps the database awake.** It holds a connection to every instance, so a Serverless v2 cluster behind it [never pauses](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/aurora-serverless-v2-auto-pause.html), and the proxy itself is billed for at least 8 ACUs.
- **Interface endpoints are billed by the hour,** $0.01 for each one in each AZ in `us-east-1`. Seven in three AZs are about $153 a month, more than the NAT gateway they would relieve in a quiet environment.

Scheduled scaling to zero tasks outside working hours cuts it further. It is also what lets Aurora pause: an open connection from a task keeps the database awake. A Serverless v2 instance that has paused takes about 15 seconds to resume, which a test environment can live with.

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
