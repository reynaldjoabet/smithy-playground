# AWS security: a baseline for every account

Most AWS breaches don't need a clever exploit. Someone finds a leaked access key, a public bucket, an open port, or a role that trusts too much, and uses it. This page is the baseline that closes those doors. It covers three things:
- **The short list:** rules worth following everywhere, with the reason for each.
- **Going further:** the guardrails that keep those rules true as accounts and people multiply.
- **Checking it:** CLI commands that show whether an account actually follows the list.

The APIs involved (IAM, STS, IAM Identity Center, Secrets Manager, EC2, S3) are walked through on the wire in [AWS services, as implemented by AWS Emulator](../aws-emulator/README.md). Security groups and private subnets are explained in [AWS VPC networking](../aws-networking/vpc.md).

## The short list

| Rule | Why |
|---|---|
| **No IAM users. Use SSO and roles only.** | An IAM user has a password and access keys that live until someone deletes them. People sign in through IAM Identity Center and get short-lived role credentials; workloads use roles. |
| **Root: MFA on, access keys deleted, never used.** | Root can do anything, including close the account, and no policy can limit it. Keep it for the few tasks that need it. |
| **No long-lived access keys anywhere. OIDC for CI/CD.** | A key in a CI secret, a laptop or a repo is a breach waiting to be found. With OIDC, the pipeline swaps a signed token for credentials that last an hour. |
| **Least privilege.** | A stolen credential can only do what its policy allows. `"Action": "*"` turns any small leak into a full compromise. |
| **S3 Block Public Access on at the account level.** | One setting overrides every bucket policy and ACL that would make data public, including the ones written by mistake. |
| **CloudTrail in every Region, logs in a separate account.** | Without it you can't tell what happened. In a separate account, an attacker who owns a workload account can't delete the evidence. |
| **GuardDuty on, and someone reads the findings.** | It flags credential misuse, crypto mining and calls from known-bad addresses. A finding nobody reads protects nothing. |
| **Secrets in Secrets Manager, rotated.** | Not in code, environment files or AMIs. Rotation limits how long a leaked secret is useful. |
| **IMDSv2 enforced on every EC2 instance.** | IMDSv1 answers a plain `GET`, so a server-side request forgery (SSRF) bug can read the instance role's credentials. IMDSv2 needs a session token from a `PUT` first, which SSRF usually can't send. |
| **Security groups: `0.0.0.0/0` only on 80 and 443.** | Everything else (SSH, databases, admin ports) is scanned within minutes of being exposed. |
| **Billing alerts.** | A cost spike is often the first sign of a breach: stolen keys are mostly used to mine cryptocurrency. |

### What each rule looks like in practice

**No IAM users.**
- Turn on IAM Identity Center in the organization's management account and connect your identity provider (Okta, Entra ID, Google Workspace) or use its built-in directory.
- Give people **permission sets**, which become roles in each account, and sign in with `aws sso login`. The CLI and SDKs refresh the credentials themselves.
- Workloads use roles too: an instance profile on EC2, a task role on ECS, IRSA or Pod Identity on EKS, the execution role on Lambda.
- For servers outside AWS, use IAM Roles Anywhere, which exchanges an X.509 certificate for role credentials.
- If a third-party tool really needs an access key, give it its own IAM user with one narrow policy, and put it on a rotation schedule.

**Root.**
- AWS now requires MFA on root. Use a hardware key or a passkey, and keep it where more than one person can reach it.
- Delete root access keys. `aws iam get-account-summary` shows `AccountAccessKeysPresent: 0` when there are none.
- In an organization, turn on **centralized root access management**. It removes the root credentials of member accounts entirely, and the few tasks that need root (such as unlocking a bucket policy that denies everyone) are done from the management account with `sts:AssumeRoot`.
- Set the account's security contact (`aws account put-alternate-contact --alternate-contact-type SECURITY ...`) so AWS's abuse warnings reach someone who acts on them.

**OIDC for CI/CD.** GitHub Actions, GitLab and most CI systems can sign a token that AWS trusts. The trust policy is where it goes wrong: it must name the repository and the branch or environment, not just the provider.

```json
{
  "Effect": "Allow",
  "Principal": {
    "Federated": "arn:aws:iam::123456789012:oidc-provider/token.actions.githubusercontent.com"
  },
  "Action": "sts:AssumeRoleWithWebIdentity",
  "Condition": {
    "StringEquals": {
      "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
      "token.actions.githubusercontent.com:sub": "repo:my-org/my-repo:environment:production"
    }
  }
}
```

Without the `sub` condition, or with `repo:*`, any GitHub repository in the world can assume the role. Tie deploy roles to a protected environment, so a pull request from a fork can't use them.

**Least privilege.**
- Start from what the workload actually calls. IAM Access Analyzer can generate a policy from the CloudTrail history of a role.
- Use resource ARNs and conditions, not `*`. Two actions deserve extra care: `iam:PassRole` (it lets the holder hand a stronger role to a service) and `sts:AssumeRole` on `*`.
- Remove what's unused. Access Analyzer's unused-access findings list roles, keys and permissions nobody has used for a chosen number of days.
- For cross-account and service roles, guard against the confused deputy: require `sts:ExternalId` for third parties, and `aws:SourceArn` or `aws:SourceAccount` when a service assumes the role on your behalf.

**S3 Block Public Access.**
- Turn on all four settings for the account: `aws s3control put-public-access-block --account-id ... --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true`.
- New buckets already have Block Public Access on and ACLs disabled (Object Ownership "bucket owner enforced") since April 2023, but the account setting also covers old buckets and anyone who turns a bucket's own setting off.
- If you need to serve files publicly, put CloudFront in front of a private bucket with origin access control. The bucket stays private.

**CloudTrail.**
- Create one **organization trail** from the management account. It covers every account and every Region, including the ones nobody uses, which is where attackers like to start instances.
- Deliver the logs to an S3 bucket in a dedicated **log archive account**, with S3 Object Lock and log file validation on, so the logs can be proven untouched.
- Management events are logged by default. Data events (S3 object reads, Lambda invocations) cost extra; turn them on for the buckets that hold sensitive data.

**GuardDuty.**
- Make a security tooling account the delegated administrator, and auto-enable GuardDuty for every account and every Region.
- Send findings somewhere a person looks: EventBridge to a chat channel, a ticket queue or a pager, sorted by severity.
- Turn on the protection plans that match what you run: S3, EKS, Runtime Monitoring, Malware Protection, RDS.

**Secrets.**
- The best secret is none: use roles between AWS services, and IAM database authentication for RDS and Aurora where it fits.
- Reference secrets instead of copying them. ECS task definitions take a `secrets` entry with a Secrets Manager ARN, and the value never appears in the task definition. Lambda environment variables are readable by anyone with `lambda:GetFunctionConfiguration`, so fetch the secret at runtime instead.
- Turn on rotation. RDS-managed master passwords rotate without a Lambda of your own.
- Scan repositories for keys (GitHub secret scanning, gitleaks) and turn on push protection. When AWS finds one of your keys in public, it attaches an `AWSCompromisedKeyQuarantine` policy to the user and opens a support case. Treat that as an incident, not a nuisance.

**IMDSv2.**
- Set the account default for new instances in each Region: `aws ec2 modify-instance-metadata-defaults --http-tokens required --http-put-response-hop-limit 2`.
- Set the hop limit to 1 when containers on the instance shouldn't reach the instance role, which is what you want on EKS nodes whose pods use IRSA or Pod Identity. Use 2 when a container must reach the metadata service.
- Enforce it with an SCP that denies `ec2:RunInstances` unless `ec2:MetadataHttpTokens` is `required`.

**Security groups.**
- Only the load balancer's security group allows `0.0.0.0/0` (and `::/0` for IPv6) on 80 and 443. Port 80 is there only to redirect to 443.
- Everything behind it allows traffic from the load balancer's **security group**, not from an address range.
- No SSH or RDP from the internet. Use Systems Manager Session Manager: no open port, no key pairs, and every session is logged.
- Databases sit in private subnets with no route to an internet gateway.

**Billing alerts.**
- Create an AWS Budgets alert on monthly cost, and turn on Cost Anomaly Detection, which compares spend with each service's usual pattern.
- Watch for spend in Regions you don't use and for GPU instance types you never launch. Both are typical of stolen credentials.

## Going further

The short list protects one account. The items below keep it true across many accounts and many people, and catch what slips through.

### Separate accounts, organized

An AWS account is the strongest isolation boundary AWS has: a credential in one account can't touch another unless a role allows it. Split workloads into accounts with AWS Organizations (or Control Tower, which sets it up for you):

```text
Organization
├── Management account      billing, Organizations, IAM Identity Center; no workloads
├── Security OU
│   ├── Log archive         CloudTrail and Config logs, Object Lock; almost nobody signs in
│   └── Security tooling    GuardDuty, Security Hub and Access Analyzer administrator
├── Workloads OU
│   ├── Production
│   └── Staging
└── Sandbox OU              experiments, with a budget and auto-cleanup
```

- A compromised staging account can't read production data.
- The management account has no workloads, because SCPs don't apply to it.
- Each account has its own bill, so a cost spike points straight at the account it came from.

### Guardrails that nobody can switch off

**Service control policies (SCPs)** set the most any principal in an account can do, including the account's own administrators. They don't grant anything; they cap it. A baseline SCP for every member account:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "ProtectSecurityServices",
      "Effect": "Deny",
      "Action": [
        "cloudtrail:StopLogging",
        "cloudtrail:DeleteTrail",
        "cloudtrail:UpdateTrail",
        "guardduty:DeleteDetector",
        "guardduty:DisassociateFromAdministratorAccount",
        "config:StopConfigurationRecorder",
        "config:DeleteConfigurationRecorder",
        "organizations:LeaveOrganization"
      ],
      "Resource": "*"
    }
  ]
}
```

Other common SCPs:
- **Deny unused Regions** with `aws:RequestedRegion`. Exempt the global services (IAM, Organizations, CloudFront, Route 53, Support) with `NotAction`, or the console breaks.
- **Deny creating IAM users and access keys** (`iam:CreateUser`, `iam:CreateAccessKey`), which turns "no IAM users" from a rule into a fact.
- **Require IMDSv2** and **deny unencrypted volumes** at launch.

**Resource control policies (RCPs)** do the same for resources: they cap who can reach your S3 buckets, KMS keys, secrets and queues. The usual one is a **data perimeter**: deny access unless the caller belongs to your organization (`aws:PrincipalOrgID`) or is an AWS service acting for you. With it, a bucket policy written by mistake can't open data to an outside account.

### Watch the configuration, not just the activity

- **AWS Config** records every change to every resource, so you can answer "who opened port 22, and when".
- **Security Hub** (its CSPM checks) runs the AWS Foundational Security Best Practices standard, or the CIS benchmark, against every account. Most of the short list above is a control there, so it reports drift for you.
- **IAM Access Analyzer** reports resources shared outside your organization: buckets, roles, KMS keys, snapshots.
- **Amazon Inspector** scans EC2 instances, ECR images and Lambda functions for known vulnerabilities, continuously.

### Encrypt by default, and block public sharing beyond S3

- **EBS encryption by default**, per Region: `aws ec2 enable-ebs-encryption-by-default`.
- **Block public sharing of EBS snapshots and AMIs**: `aws ec2 enable-snapshot-block-public-access --state block-all-sharing` and `aws ec2 enable-image-block-public-access --image-block-public-access-state block-new-sharing`. A public snapshot is a copy of a disk, with every file and key on it.
- Use KMS customer managed keys where you need to control who can decrypt, separately from who can read the resource.

### Keep traffic off the internet

- Put workloads in private subnets. Use **VPC endpoints** for S3, DynamoDB, Secrets Manager and the rest, so calls to AWS don't leave the VPC.
- Endpoint policies and the `aws:SourceVpce` condition can then require that a bucket is only reachable from inside the VPC ([VPC endpoints](../aws-networking/vpc.md#vpc-endpoints)).
- Turn on **VPC Flow Logs**: they're what GuardDuty and an investigation both need.
- Put **AWS WAF** in front of public load balancers and CloudFront, with the AWS managed rule groups as a start. Shield Standard is on for everyone already.

### Plan for the day it goes wrong

- **Break-glass access:** one role or account that works when IAM Identity Center or your identity provider is down, with credentials kept offline and an alarm on every use.
- **Alarms on the events that should never happen:** a root sign-in, a console sign-in without MFA, a change to an SCP, CloudTrail stopping. EventBridge rules on CloudTrail events can page someone within a minute.
- **A runbook for a leaked key:** deactivate it, look in CloudTrail for everything it did, check every Region for new instances, users and roles, then rotate everything it could reach.
- **Practise:** a runbook nobody has tried fails at the first step.

## Checking an account

Read-only commands that show whether an account follows the short list. The EC2 and GuardDuty ones are per Region, so run them in each Region you use.

| Check | Command | Good answer |
|---|---|---|
| IAM users and their keys | `aws iam generate-credential-report`, then `aws iam get-credential-report --query Content --output text \| base64 -d` | no users, or only documented exceptions with recent key rotation |
| Root keys and MFA | `aws iam get-account-summary` | `AccountAccessKeysPresent: 0`, `AccountMFAEnabled: 1` |
| S3 Block Public Access | `aws s3control get-public-access-block --account-id <id>` | all four settings `true` |
| CloudTrail | `aws cloudtrail describe-trails`, then `aws cloudtrail get-trail-status --name <trail>` | a multi-Region organization trail, `IsLogging: true` |
| GuardDuty | `aws guardduty list-detectors` | one detector in every Region |
| IMDSv2 default | `aws ec2 get-instance-metadata-defaults` | `HttpTokens: required` |
| IMDSv1 still allowed | `aws ec2 describe-instances --filters Name=metadata-options.http-tokens,Values=optional` | no instances |
| Open security groups | `aws ec2 describe-security-groups --filters Name=ip-permission.cidr,Values=0.0.0.0/0` | only load balancer groups, only 80 and 443 |
| EBS encryption | `aws ec2 get-ebs-encryption-by-default` | `true` |
| Snapshot sharing | `aws ec2 get-snapshot-block-public-access-state` | `block-all-sharing` |
| Budgets | `aws budgets describe-budgets --account-id <id>` | at least one cost budget with a notification |

Security Hub runs nearly all of these as controls across every account and Region, so once it's on, use the table to understand a failing control rather than to check by hand.

## Further reading

- [Security best practices in IAM](https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html)
- [AWS Security Reference Architecture](https://docs.aws.amazon.com/prescriptive-guidance/latest/security-reference-architecture/welcome.html): the multi-account layout above, in detail.
- [Configuring OpenID Connect in Amazon Web Services](https://docs.github.com/en/actions/security-for-github-actions/security-hardening-your-deployments/configuring-openid-connect-in-amazon-web-services) (GitHub)
- [Service control policies](https://docs.aws.amazon.com/organizations/latest/userguide/orgs_manage_policies_scps.html) and [resource control policies](https://docs.aws.amazon.com/organizations/latest/userguide/orgs_manage_policies_rcps.html)
- [AWS Foundational Security Best Practices standard](https://docs.aws.amazon.com/securityhub/latest/userguide/fsbp-standard.html)
- In this repo: [IAM](../aws-emulator/iam.md), [STS](../aws-emulator/sts.md), [IAM Identity Center (SSO)](../aws-emulator/sso.md), [Secrets Manager](../aws-emulator/secrets-manager.md), [EC2](../aws-emulator/ec2.md), [S3](../aws-emulator/s3.md).
