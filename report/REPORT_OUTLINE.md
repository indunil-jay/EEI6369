# Technical Implementation Report: outline (target 8 to 12 pages, PDF)

Write it in Word or Google Docs in your own words, and export to PDF. Page counts are a guide.

| # | Section | Pages | Contents |
|---|---|---|---|
| 1 | Cover and contents | 1 | Module, your name and student ID, repository URL |
| 2 | Introduction | 0.5 | The problem and your three-tier solution |
| 3 | Architecture | 1.5 | `architecture.svg` (open in a browser, screenshot at high zoom), then the tables below |
| 4 | Network implementation | 1.5 | VPC, subnets, IGW, route tables, security groups, with screenshots (guide Parts 3 and 4) |
| 5 | Database tier | 1 | Subnet group, public access No, `rds.force_ssl`, `verify-full`, Multi-AZ discussion |
| 6 | Application and container | 1.5 | Endpoints, Actuator config, Dockerfile stages, non-root proof |
| 7 | DevSecOps pipeline | 2 | Stages, green run, SonarCloud Quality Gate, Trivy output, ECR image, how you handled CVEs |
| 8 | Verification | 1 | Health output, create and read a record, psql query, TLS proof, port 5432 unreachable from internet |
| 9 | FinOps and teardown | 0.5 | Cost table (guide Part 11), zero-spend budget, teardown verification output |
| 10 | Limitations and conclusion | 0.5 | What you would change for real production |

## Configuration tables to include

**Subnets**

| Name | CIDR | AZ | Route table |
|---|---|---|---|
| eei6369-public-a | 10.0.1.0/24 | ap-southeast-2a | public: local, 0.0.0.0/0 to IGW |
| eei6369-db-a | 10.0.2.0/24 | ap-southeast-2a | private: local only |
| eei6369-db-b | 10.0.3.0/24 | ap-southeast-2b | private: local only |

**Security groups**

| Group | Inbound | Source |
|---|---|---|
| eei6369-app-sg | 22 | your IP /32 |
| eei6369-app-sg | 8080 | 0.0.0.0/0 or your IP (state which you used) |
| eei6369-db-sg | 5432 | eei6369-app-sg |

## Submission zip: `[Student_ID]_AWS_Lab_Assessment.zip`

- The report PDF
- Repository link (examiner added as collaborator)
- `Dockerfile`, `pom.xml`, `src/main/resources/application.yml`, `.github/workflows/devsecops.yml`

Never include `app.env`, `.pem` files or passwords in the zip or in screenshots.

The teardown screenshot can only exist after the viva. If the report is due first, say that teardown is scheduled, and include the script.
