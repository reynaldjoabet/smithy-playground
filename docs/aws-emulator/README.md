# AWS services, as implemented by AWS Emulator

[AWS Emulator](https://github.com/aws/aws-emulator) is a local emulator of the AWS APIs, built one Rust crate per service from the same Smithy models vendored under `aws-models`. Each page shows how the service is reached on the wire, walks through it end to end with real requests and responses captured from the emulator at `https://127.0.0.1:9297`, shows what every operation answers, and explains how a request is handled.

| Service | Protocol |
|---|---|
| [Amazon API Gateway V2 (HTTP and WebSocket APIs)](apigatewayv2.md) | `restJson1` |
| [AWS Secrets Manager](secrets-manager.md) | `awsJson1_1` |
| [Application Auto Scaling](application-auto-scaling.md) | `awsJson1_1` |
| [AWS Auto Scaling Plans](auto-scaling-plans.md) | `awsJson1_1` |
| [Auto Scaling](auto-scaling.md) | `awsQuery` |
| [Amazon DynamoDB](dynamodb.md) | `awsJson1_0` |
| [Amazon Elastic Compute Cloud](ec2.md) | `ec2Query` |
| [AWS WAFV2](wafv2.md) | `awsJson1_1` |
| [Amazon VPC Lattice](vpc-lattice.md) | `restJson1` |
| [AWS Security Token Service](sts.md) | `awsQuery` |
| [AWS SSO OIDC](sso-oidc.md) | `restJson1` |
| [AWS Single Sign-On Admin](sso-admin.md) | `awsJson1_1` |
| [AWS Single Sign-On](sso.md) | `restJson1` |
| [Amazon Simple Queue Service](sqs.md) | `awsJson1_0` |
| [Amazon Simple Notification Service](sns.md) | `awsQuery` |
| [Amazon Simple Storage Service](s3.md) | `restXml` |
| [Amazon Route 53](route-53.md) | `restXml` |
| [Amazon Route 53 Domains](route-53-domains.md) | `awsJson1_1` |
| [Amazon Relational Database Service](rds.md) | `awsQuery` |
| [AWS Network Security Manager Customer API](network-security-manager.md) | `restJson1` |
| [AWS Network Manager](network-manager.md) | `restJson1` |
| [Amazon Managed Streaming for Apache Kafka](kafka.md) | `restJson1` |
| [AWS SSO Identity Store](identitystore.md) | `awsJson1_1` |
| [AWS Identity and Access Management](iam.md) | `awsQuery` |
| [Elastic Load Balancing v2 (Application, Network and Gateway)](elastic-load-balancing-v2.md) | `awsQuery` |
| [Elastic Load Balancing (Classic)](elastic-load-balancing.md) | `awsQuery` |
| [Amazon ElastiCache](elasticache.md) | `awsQuery` |
| [Amazon EKS Auth](eks-auth.md) | `restJson1` |
| [Amazon Elastic Kubernetes Service](eks.md) | `restJson1` |
| [Amazon Elastic Container Service](ecs.md) | `awsJson1_1` |
| [Amazon Elastic Container Registry](ecr.md) | `awsJson1_1` |
| [AWS CloudHSM](cloudhsm-v2.md) | `awsJson1_1` |
| [AWS CloudHSM Classic](cloudhsm.md) | `awsJson1_1` |
| [Amazon Cognito User Pools](cognito-identity-provider.md) | `awsJson1_1` |
| [Amazon Cognito Identity Pools](cognito-identity.md) | `awsJson1_1` |
| [AWS Key Management Service](kms.md) | `awsJson1_1` |
| [Amazon CloudWatch Logs](cloudwatch-logs.md) | `awsJson1_1` |
| [AWS Lambda](lambda.md) | `restJson1` |
| [Amazon DynamoDB Streams](dynamodb-streams.md) | `awsJson1_0` |
| [Amazon CloudFront](cloudfront.md) | `restXml` |
| [AWS Certificate Manager](acm.md) | `awsJson1_1` |
| [AWS CloudFormation](cloudformation.md) | `awsQuery` |
| [Amazon Bedrock](bedrock.md) | `restJson1` |
| [Amazon Bedrock Runtime](bedrock-runtime.md) | `restJson1` |
| [AWS Network Firewall](network-firewall.md) | `awsJson1_0` |
| [Amazon API Gateway (REST APIs)](api-gateway.md) | `restJson1` |
| [Amazon API Gateway Management API (WebSocket connections)](apigatewaymanagementapi.md) | `restJson1` |
| [Amazon CloudWatch](cloudwatch.md) | `awsJson1_0` |
| [Amazon EventBridge (CloudWatch Events)](cloudwatch-events.md) | `awsJson1_1` |
| [Amazon DynamoDB Accelerator (DAX)](dax.md) | `awsJson1_1` |
| [Amazon DocumentDB with MongoDB compatibility](docdb.md) | `awsQuery` |
| [Amazon DocumentDB Elastic Clusters](docdb-elastic.md) | `restJson1` |
| [Amazon Aurora DSQL](dsql.md) | `restJson1` |
| [AWS EC2 Instance Connect](ec2-instance-connect.md) | `awsJson1_1` |
| [AWS Elastic Beanstalk](elastic-beanstalk.md) | `awsQuery` |
| [Amazon MSK Connect](kafkaconnect.md) | `restJson1` |
| [Amazon Keyspaces](keyspaces.md) | `awsJson1_0` |
| [Amazon MemoryDB](memorydb.md) | `awsJson1_1` |
| [Amazon Neptune](neptune.md) | `awsQuery` |
| [Amazon Neptune Graph](neptune-graph.md) | `restJson1` |
| [Amazon RDS Data API](rds-data.md) | `restJson1` |
| [AWS Resource Groups](resource-groups.md) | `restJson1` |
| [AWS Resource Groups Tagging API](resource-groups-tagging-api.md) | `awsJson1_1` |
| [Route 53 Application Recovery Controller (data plane)](route53-recovery-cluster.md) | `awsJson1_0` |
| [Route 53 Application Recovery Controller (control plane)](route53-recovery-control-config.md) | `restJson1` |
| [Route 53 Application Recovery Controller (readiness check)](route53-recovery-readiness.md) | `restJson1` |
| [Amazon Route 53 Global Resolver](route53globalresolver.md) | `restJson1` |
| [Route 53 Profiles](route53profiles.md) | `restJson1` |
| [Amazon Route 53 Resolver](route53resolver.md) | `awsJson1_1` |
| [Amazon S3 Control](s3-control.md) | `restXml` |
| [Amazon S3 on Outposts](s3outposts.md) | `restJson1` |
| [Amazon S3 Tables](s3tables.md) | `restJson1` |
| [Amazon S3 Vectors](s3vectors.md) | `restJson1` |
| [AWS WAF Classic](waf.md) | `awsJson1_1` |
| [AWS WAF Classic Regional](waf-regional.md) | `awsJson1_1` |


## How the emulator is built

Researchers at Anthropic demonstrated that AI agents could autonomously build a C compiler. This was a lightbulb moment: If given a well-defined spec and a reference implementation, agents can autonomously build a solution that faithfully implements the specification. AWS has both of those; the AWS API Models are our spec and the actual AWS cloud is our reference implementation.

One group of agents looks for gaps, both by comparing emulator responses against real AWS and by statically comparing the emulator’s code against the published Smithy models, and files an issue for each gap it finds. Another group picks up an issue, writes tests, implements the behavior, and reviews the change for correctness, performance, and security. When the change is ready, it is pushed to a source repository, and that push triggers an AWS CodePipeline run that runs the fidelity tests before the change is published to the public GitHub repository.

## Running the emulator in Docker

The repo's [Dockerfile](../../Dockerfile) installs the emulator's RPM on Amazon Linux 2023 and runs it as an unprivileged user on port 9297.

To run AWS Emulator in a container:

1. Create the directory that the container shares with your machine. On Linux, if you skip this step, Docker makes the directory owned by root, and your SDK can't read it.

   macOS and Linux:

   ```sh
   mkdir -p ~/.aws/emulator
   ```

2. Build the image from the repository root:

   ```sh
   docker build -t aws-emulator .
   ```

3. Start the container.

   macOS and Linux:

   ```sh
   PORT=9297
   docker run --rm --memory=2g --memory-swap=2g -p 127.0.0.1:$PORT:$PORT \
     -e HOME="$HOME" -v "$HOME/.aws/emulator:$HOME/.aws/emulator" \
     aws-emulator -p $PORT
   ```

   The `-b 0.0.0.0` option in the Dockerfile's `ENTRYPOINT` makes the emulator listen on all addresses inside the container, so Docker can forward its port; `-p 127.0.0.1:$PORT:$PORT` opens that port only to your own machine. The `-v` option lets your SDK read the credentials and certificate that the emulator creates. It also keeps the telemetry ID between runs, so each run isn't counted as a new install.

4. In the shell you'll use, set the environment variables that point the AWS CLI at the emulator, and unset any variables that could supply real AWS credentials.

   ```sh
   export AWS_ENDPOINT_URL=https://127.0.0.1:9297
   export AWS_SHARED_CREDENTIALS_FILE=~/.aws/emulator/9297/emulator_credentials
   export AWS_CONFIG_FILE=~/.aws/emulator/9297/config
   export AWS_EC2_METADATA_DISABLED=true
   export AWS_DISABLE_HOST_PREFIX_INJECTION=true
   export AWS_REGION=us-east-1
   export AWS_DEFAULT_REGION=us-east-1
   unset AWS_ACCESS_KEY_ID AWS_SECRET_ACCESS_KEY AWS_SESSION_TOKEN AWS_PROFILE
   ```

The emulator then serves HTTPS on `https://127.0.0.1:9297` with a self-signed certificate. The emulator uses a single account, `000000000000`. The Dockerfile downloads the `aarch64` package; on an x86_64 host, change `aarch64` to `x86_64` in its download URL.

## Recapturing the pages

The requests and responses on these pages come from [scripts/recapture-emulator-docs.py](../../scripts/recapture-emulator-docs.py). It sends every documented request again, in page order, and replaces each block with what went over the wire: every request header as sent and every response header as received. It needs only Python 3 and a running emulator.

Walkthrough steps reuse ids that earlier steps returned. The script learns how each id changed by comparing the page's old response with the new one, and uses the new values in later requests. So run it against the pages as they are in git, on an emulator that has just started:

```sh
docker restart <container>                                # start from an empty emulator
scripts/recapture-emulator-docs.py                        # report what differs, without writing
scripts/recapture-emulator-docs.py --write --emulator-version 1.0.1528
```

The ids of the default VPC and its subnets change between emulator versions. The script looks them up at the start and replaces the ones it knows from earlier versions; when it prints `new default network`, add that line to `DEFAULT_NETWORKS`.

The report lists every exchange whose status or error code differs from the page:

- **A walkthrough difference** usually means a step needs attention. A newer emulator may refuse a value the walkthrough used (add an entry to `OVERRIDES` in the script), or a step may need a particular redacted value (`STEP_SECRETS`).
- **A reference difference** is the emulator's behaviour changing. With `--write`, the script updates that operation's explanation line, the page's counts and the *Implemented as of* markers.

Prose around a walkthrough step that changed has to be updated by hand.

## Adding a page

[scripts/capture-emulator-pages.py](../../scripts/capture-emulator-pages.py) writes a new page from a service's vendored model: the wire protocol facts, a curl example, the walkthrough, and every operation called with placeholders. It serializes requests from the model itself (`awsJson1_0`, `awsJson1_1`, `restJson1`, `restXml` and `awsQuery`) and signs, redacts and explains them with the recapture script's code, so the recapture script can refresh the page later like any other.

A page's walkthrough is a list of steps in the script's `PAGES`. Each step names the model and operation, a sentence for the page, and the input, built from the responses of earlier steps. A step may call another service, such as IAM's `CreateRole` before Lambda's `CreateFunction`. A step that answers with an error is tried again for up to 30 seconds, for resources that are still being created. A step can also wait for a condition, such as a stream that has a shard.

```sh
docker restart <container>
scripts/capture-emulator-pages.py --walkthrough-only lambda               # try the steps, write nothing
scripts/capture-emulator-pages.py --emulator-version 1.0.1031 lambda kms  # write the pages
```
