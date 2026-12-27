# Hosting on AWS

Nothing here has been provisioned. Prices are on-demand, for us-east-1, with 730 hours a month, before tax and free tier.

## Recommendation

**One small EC2 instance with RDS for PostgreSQL, about $33 a month, without Kafka.** The app is two small Java services
with little traffic. EKS and MSK would cost several times more and add work without solving a problem this app has.

| Item | Monthly |
|---|---|
| EC2 `t4g.small` (2 vCPU, 2 GB, ARM), $0.0168/hour | $12.26 |
| EBS disk, 20 GB gp3 * | $1.60 |
| Public IPv4 address, $0.005/hour | $3.65 |
| RDS PostgreSQL `db.t4g.micro`, Single-AZ, $0.016/hour | $11.68 |
| RDS storage, 20 GB gp3 at $0.115/GB | $2.30 |
| S3, CloudFront and data transfer at low traffic * | about $1 |
| **Total** | **about $33** |

A single instance and a Single-AZ database mean downtime if either fails. Running PostgreSQL on the EC2 instance instead
of RDS saves about $14, but backups and upgrades become your job.

## EC2 or EKS

| | EC2 | EKS |
|---|---|---|
| Setup | `deploy/compose.yaml`, almost as it is | Kubernetes manifests, ingress controller, node groups |
| Base cost | $17.51 (instance, disk, IP) | $73.00 for the control plane, plus nodes and usually a load balancer |
| Example total, compute only | $17.51 | about $140: control plane, two `t4g.medium` ($49.06), load balancer ($16.43 plus usage) |
| Good when | One small app | Many services or teams, automatic scaling |

EKS is worth it here only for learning Kubernetes. If so, delete the cluster when you are not using it.

## The other services

- **RDS:** the app needs only a PostgreSQL connection. Run `deploy/postgres/init.sql` once and set `DB_HOST_PORT`. Allow
  connections only from the EC2 security group.
- **S3 and CloudFront:** upload the React build to a private bucket and let CloudFront serve it. Send `/api/*` to the EC2
  instance from the *same* CloudFront distribution, with caching off and cookies and headers forwarded. The sign-in
  cookie needs the site and API on one domain. CloudFront must return `index.html` for page addresses such as `/list`,
  using a CloudFront Function on the default behavior. A custom error page would also replace the API's own 403 and 404 answers.
- **MSK (Kafka):** two `kafka.t3.small` brokers cost $66.58 plus storage. MSK Serverless starts at $547.50. That is a lot
  for an activity log, so set `ACTIVITY_ENABLED=false`, or run the single Kafka container on a `t4g.medium` ($24.53).
- **Lambda:** a poor fit for the two services. They are long-running, start in several seconds and hold database
  connections. It would fit small separate jobs, such as deleting old activity on a schedule. If events were wanted on
  AWS without Kafka, SQS with a Lambda consumer would cost almost nothing at this size, but it means rewriting that part.

## Sources

Read on 2026-12-27 from AWS's public price lists (EC2, RDS, MSK, EKS, load balancer, IPv4).
Items marked * are estimates that were not looked up. Check the [AWS Pricing Calculator](https://calculator.aws) before you commit.
