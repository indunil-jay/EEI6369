# EEI6369 Lab Assessment: step-by-step guide

Work through the parts in order. Each one ends with a **Check** and the screenshots to take for your report. Do not move on until the check passes.

Region used everywhere: **ap-southeast-2 (Sydney)**. If you pick another, change it in every command, in `AWS_REGION`, and in the two AZ names.

## What the assignment asks, and where it is done

| Requirement | Where |
|---|---|
| Task A: VPC, subnets, IGW, route tables | Part 3 (AWS Console) |
| Task B: private RDS PostgreSQL, DB-SG, TLS | Parts 4 and 5 |
| Task C: CRUD API (Student Management) | `controller/StudentController.java`, `service/StudentService.java` |
| Task C: `/actuator/health` with DB status | `src/main/resources/application.yml` |
| Task C: multi-stage Dockerfile, non-root | `Dockerfile` |
| Task C: EC2 and Docker | Parts 8 and 9 |
| Task D: GitHub Actions, SonarCloud, Trivy, ECR | `.github/workflows/devsecops.yml`, Parts 1, 2, 6, 7 |
| FinOps clean-up | `infra/teardown.sh`, Part 11 |
| Report (8 to 12 pages) | `report/REPORT_OUTLINE.md` |

Your Todo and Auth features are unchanged. Student Management was added because the brief names "Student Management or Course Enrollment".

## Part 0: Run it on your own PC first

Needs Docker Desktop running.

```powershell
docker compose --profile app up -d --build
```

```powershell
curl.exe http://localhost:8080/actuator/health
```

**Check:** `{"status":"UP","components":{"db":{"status":"UP"}}}`. Try the requests in `http/students.http` (VS Code "REST Client" extension), or use `http://localhost:8080/swagger-ui.html`.

```powershell
docker compose --profile app down
```

## Part 1: Private GitHub repository

1. On github.com: **New repository**, name `eei6369`, **Private**, with no README, licence or .gitignore.
2. In the project folder (your branch is `master`; the pipeline runs on `main`):

```powershell
git branch -M main
```

```powershell
git add -A
```

```powershell
git update-index --chmod=+x mvnw
```

```powershell
git commit -m "feat: add student management, DevSecOps pipeline and AWS deployment"
```

```powershell
git remote add origin https://github.com/<your-user>/eei6369.git
```

**Do not push yet.** The pipeline needs the settings from Parts 2 and 6.

3. Later, under **Settings > Collaborators**, add the examiner's GitHub handle.

## Part 2: SonarCloud

1. Sign in at https://sonarcloud.io with GitHub, create an organization on the **Free** plan, and import the `eei6369` repository. (The repository needs at least one commit to import. If it is refused, do Part 7's push first; the first run fails, which is expected, then re-run it.)
2. When asked for the **New Code** definition, choose **Previous version**.
3. In the project: **Administration > Analysis Method**, turn **Automatic Analysis OFF**. The CI scan fails if it stays on.
4. Click your avatar (top right) > **My account > Access tokens > Personal Tokens**. Enter a name such as `github-actions`, choose an expiry that lasts beyond your viva, and click **Generate Token**. Copy it now; it is shown only once.
5. On GitHub: **Settings > Secrets and variables > Actions**
   - **Secrets** tab: `SONAR_TOKEN` = the token
   - **Variables** tab: `SONAR_ORGANIZATION` = organization key, `SONAR_PROJECT_KEY` = project key (both on the project's Information page)

## Part 3: Network (Task A)

First protect your wallet: **Billing and Cost Management > Budgets > Create budget > Zero spend budget**, with your email. Turn on two-step verification for the login you use. With AWS's newer project-based sign-up (you sign in with Google, GitHub, Apple or Amazon), you do not need to create an IAM admin user; with the classic account, work as an IAM admin user, not root.

All of this is in the **VPC** console.

1. **Your VPCs > Create VPC > VPC only**: name `eei6369-vpc`, IPv4 CIDR `10.0.0.0/16`. Then select it, **Actions > Edit VPC settings**, enable **DNS hostnames** and **DNS resolution**.
2. **Subnets > Create subnet**, in `eei6369-vpc`:

   | Name | AZ | CIDR |
   |---|---|---|
   | `eei6369-public-a` | ap-southeast-2a | `10.0.1.0/24` |
   | `eei6369-db-a` | ap-southeast-2a | `10.0.2.0/24` |
   | `eei6369-db-b` | ap-southeast-2b | `10.0.3.0/24` |

   Select `eei6369-public-a` > **Actions > Edit subnet settings** > enable **Auto-assign public IPv4**.
3. **Internet gateways > Create**: `eei6369-igw`, then **Actions > Attach to VPC**.
4. **Route tables > Create**: `eei6369-public-rt` in the VPC.
   - **Routes > Edit**: add `0.0.0.0/0` with target Internet Gateway `eei6369-igw`
   - **Subnet associations > Edit**: tick `eei6369-public-a`
5. **Route tables > Create**: `eei6369-private-rt`. Add no routes (only `local`). Associate `eei6369-db-a` and `eei6369-db-b`.

**Check:** the VPC's **Resource map** tab shows the public subnet going to the IGW and both DB subnets going to a table with no IGW.
**Screenshots:** resource map, subnet list, both route tables with routes and associations.

## Part 4: Security groups

**VPC > Security groups > Create**, both in `eei6369-vpc`. Keep the default outbound rule.

`eei6369-app-sg` inbound:

| Type | Port | Source |
|---|---|---|
| SSH | 22 | **My IP** |
| Custom TCP | 8080 | `0.0.0.0/0` (or My IP, safer) |

`eei6369-db-sg` inbound:

| Type | Port | Source |
|---|---|---|
| PostgreSQL | 5432 | the security group `eei6369-app-sg` |

The API has no login on its CRUD endpoints, so with `0.0.0.0/0` anyone who finds the address can change records. Use My IP unless the examiner must reach it directly. If your home IP changes, update the "My IP" rules.

**Screenshot:** inbound rules of both groups.

## Part 5: Database (Task B)

In the **RDS** console:

1. **Parameter groups > Create**: name `eei6369-pg16`, family `postgres16`, type DB parameter group. Edit it and set `rds.force_ssl` = `1`.
2. **Subnet groups > Create**: `eei6369-db-subnets`, VPC `eei6369-vpc`, AZs ap-southeast-2a and 2b, subnets `10.0.2.0/24` and `10.0.3.0/24`.
3. **Databases > Create database**, full (standard) configuration:

   | Setting | Value |
   |---|---|
   | Engine | PostgreSQL, version 16.x |
   | Template | Free tier (or Dev/Test with Single-AZ) |
   | DB instance identifier | `eei6369-db` |
   | Master username | `postgres` |
   | Credentials | Self managed, a strong password with no spaces or quotes |
   | Class | `db.t4g.micro` or `db.t3.micro` |
   | Storage | gp3, 20 GiB, autoscaling off |
   | VPC / subnet group | `eei6369-vpc` / `eei6369-db-subnets` |
   | **Public access** | **No** |
   | Security group | `eei6369-db-sg` only (remove `default`) |
   | Additional: **Initial database name** | `eei6369_db` (easy to miss, the app needs it) |
   | Additional: DB parameter group | `eei6369-pg16` |
   | Additional: backup retention | 1 day |

4. Wait for **Available**, then copy the **Endpoint**.

**Screenshots:** Connectivity & security tab (Public access: No, subnets, SG), parameter group showing `rds.force_ssl=1`, subnet group with two AZs.

## Part 6: ECR and IAM

1. **ECR > Create repository**: private, name `eei6369`.
2. **IAM > Identity providers > Add provider > OpenID Connect**: URL `https://token.actions.githubusercontent.com`, audience `sts.amazonaws.com`.
3. **IAM > Roles > Create role > Custom trust policy**: paste `infra/github-oidc-trust.json`, replacing `<ACCOUNT_ID>`. For `<SUB_VALUE_PRINTED_BY_THE_PIPELINE>`, type `placeholder` for now; you fix it in Part 7. Name the role `eei6369-github-ecr`.
4. Open the role, **Add permissions > Create inline policy > JSON**: paste `infra/ecr-push-policy.json`, replacing `<REGION>` and `<ACCOUNT_ID>`. Name it `eei6369-ecr-push`.
5. **IAM > Roles > Create role > AWS service > EC2**: attach `AmazonEC2ContainerRegistryReadOnly`, name it `eei6369-ec2-role`.
6. On GitHub, add **Variables**:
   - `AWS_ROLE_ARN` = ARN of `eei6369-github-ecr`
   - `AWS_REGION` = `ap-southeast-2`
   - `ECR_REPOSITORY` = `eei6369`

This uses OIDC, so no AWS access key is ever stored in GitHub.

## Part 7: Run the pipeline (Task D)

```powershell
git push -u origin main
```

On the first run the last job **fails at "configure-aws-credentials"**. That is expected:

1. Open that run, step **Show the OIDC subject for the IAM trust policy**, and copy the text after `sub =`. It looks like `repo:you@12345/eei6369@67890:ref:refs/heads/main`.
2. **IAM > Roles > eei6369-github-ecr > Trust relationships > Edit**: replace `placeholder` with it.
3. Back on GitHub, **Re-run failed jobs**.

**Check:** both jobs are green and ECR holds an image tagged with the 40-character commit SHA.
**Screenshots:** the green run, SonarCloud **Quality Gate: Passed**, the Trivy step log (or the `trivy-report` artifact), the ECR image.

### If a gate fails

- **SonarCloud:** open the project, read the failed condition and the issue, fix it, commit, push. A common one on later commits is coverage on new code below 80%: add tests.
- **Trivy:** the table shows the library, the CVE and the **Fixed Version**. For a Java library, raise its version property in `pom.xml` (as done for `tomcat.version`). For an OS package, rebuild, since the Dockerfile runs `apk upgrade`. Only if there is no fix, add the CVE id to a `.trivyignore` file with a comment explaining why it is acceptable. Keep the before and after output: it is good viva material.

## Part 8: EC2 instance (Task C)

**EC2 > Launch instance**:

| Setting | Value |
|---|---|
| Name | `eei6369-app` |
| AMI | Amazon Linux 2023, **64-bit x86** (the image is built for x86, so not t4g) |
| Type | `t3.micro` |
| Key pair | create `eei6369-key` (RSA, .pem), keep the file outside the project |
| VPC / subnet | `eei6369-vpc` / `eei6369-public-a` |
| Auto-assign public IP | Enable |
| Security group | existing `eei6369-app-sg` |
| Advanced: IAM instance profile | `eei6369-ec2-role` |

Then, in PowerShell from the project folder (replace the key path and IP):

```powershell
icacls C:\keys\eei6369-key.pem /inheritance:r /grant:r "$($env:USERNAME):(R)"
```

```powershell
scp -i C:\keys\eei6369-key.pem deploy/setup-ec2.sh deploy/deploy.sh deploy/app.env.example ec2-user@<EC2-PUBLIC-IP>:~
```

```powershell
ssh -i C:\keys\eei6369-key.pem ec2-user@<EC2-PUBLIC-IP>
```

On the instance:

```bash
sudo bash setup-ec2.sh
exit
```

SSH in again so the Docker group applies.

## Part 9: Deploy

On the instance:

```bash
cp app.env.example app.env
nano app.env          # set the RDS endpoint and password
chmod 600 app.env
bash deploy.sh <full-commit-sha-from-ECR>
```

**Check:** the script prints `{"status":"UP","components":{"db":{"status":"UP"}}}`.

**If it is not healthy**, read `docker logs eei6369-api`:

| Message | Cause |
|---|---|
| connect timed out | DB-SG source is not App-SG, or wrong endpoint |
| database "eei6369_db" does not exist | Initial database name was left blank in Part 5 |
| password authentication failed | wrong password in `app.env` |
| certificate or hostname error | `DB_URL` must use the RDS endpoint name, not an IP |

## Part 10: Verify and collect evidence

From your PC:

```powershell
curl.exe http://<EC2-PUBLIC-IP>:8080/actuator/health
```

```powershell
Invoke-RestMethod -Method Post -Uri http://<EC2-PUBLIC-IP>:8080/api/students -ContentType 'application/json' -Body '{"registrationNumber":"S001","fullName":"Nimal Perera","email":"nimal@example.com","programme":"BSE"}'
```

```powershell
Invoke-RestMethod http://<EC2-PUBLIC-IP>:8080/api/students
```

On the EC2 instance, prove the data is in RDS and the connection is encrypted:

```bash
docker run -it --rm postgres:16-alpine psql "host=<RDS-ENDPOINT> dbname=eei6369_db user=postgres sslmode=require"
```

```sql
SELECT * FROM students;
SHOW rds.force_ssl;
SELECT ssl, version, cipher FROM pg_stat_ssl WHERE pid = pg_backend_pid();
```

Also prove the container is non-root and healthy:

```bash
docker exec eei6369-api id
docker ps
```

And prove the database is unreachable from the internet (run on your PC; it must fail):

```powershell
Test-NetConnection <RDS-ENDPOINT> -Port 5432
```

**Screenshots:** every command above with its output.

## Part 11: FinOps

Approximate on-demand list prices in ap-southeast-2, running 730 hours a month. **Confirm in the AWS Pricing Calculator** and quote its figures and date in the report.

| Item | Calculation | USD / month |
|---|---|---|
| EC2 t3.micro | 730 x 0.0132 | 9.64 |
| EBS gp3 8 GiB | 8 x 0.096 | 0.77 |
| Public IPv4 address | 730 x 0.005 | 3.65 |
| RDS db.t4g.micro, Single-AZ | 730 x 0.025 | 18.25 |
| RDS gp3 20 GiB | 20 x 0.138 | 2.76 |
| ECR storage (about 1 GB) | 1 x 0.10 | 0.10 |
| **Total** | | **about 35.17** |

Multi-AZ RDS would add about 21 USD (instance and storage are doubled). Free tier or account credits may cover much of this; check your billing page.

**Clean-up, only after your viva and all screenshots** (it destroys the database):
open **AWS CloudShell** (in ap-southeast-2), **Actions > Upload file** `infra/teardown.sh`, then:

```bash
bash teardown.sh ap-southeast-2
```

Screenshot the verification block at the end. Check **Billing** the next day. The GitHub OIDC provider is left in place (it is free, and other projects may use it).

## Part 12: Viva preparation

**Demo order (first 6 minutes):** health, then create a student, then list, then `SELECT` in psql, then the Actions history, then console (VPC resource map, route tables, both SGs).

| Question | Short answer |
|---|---|
| What makes a subnet public? | Its route table has `0.0.0.0/0` to an Internet Gateway, and the instance has a public IP. |
| Why is the database private? | No internet route, public access off, and DB-SG accepts 5432 only from App-SG. |
| Why reference a security group, not an IP? | Any instance in App-SG is allowed even if its IP changes; nothing else is. |
| Security group vs network ACL? | SG is stateful, per network interface, allow rules only. NACL is stateless, per subnet, allow and deny. |
| Why two DB subnets if Single-AZ? | A DB subnet group must span at least two AZs, so RDS can place or move an instance. |
| What does Multi-AZ give? | A synchronous standby in another AZ with automatic failover, usually one to two minutes, same endpoint. It is not for scaling reads. |
| Multi-AZ vs read replica? | Multi-AZ is availability, synchronous. A replica is read scaling, asynchronous. |
| Region vs AZ? | A region is a geographic area with several AZs; an AZ is one or more data centres with independent power and network. |
| What fails if ap-southeast-2a goes down? | Everything here: EC2 and the Single-AZ database are both in it. Fix: Multi-AZ RDS, instances in two AZs behind a load balancer with auto scaling. |
| `sslmode=require` vs `verify-full`? | `require` encrypts only. `verify-full` also checks the certificate and host name, stopping man-in-the-middle attacks. |
| Why multi-stage? | The JDK, Maven and sources stay out of the final image: smaller, fewer CVEs. |
| Why non-root? | If the app is compromised, the attacker has no root inside the container. |
| SAST vs image scanning? | SonarCloud reads your source code; Trivy checks the packages inside the built image. |
| Why OIDC instead of access keys? | Credentials are short-lived and tied to this repository and branch; nothing long-lived to leak. |
| Why tag with the commit SHA? | Every image traces to exact source, and rollback is deploying an older SHA. |
| Where are secrets? | SonarCloud token in GitHub Secrets; DB password only in `app.env` on EC2. An improvement is AWS Secrets Manager. |

**Honest limitations to mention:** single EC2 instance, plain HTTP on 8080, no API authentication, Hibernate `ddl-auto: update` instead of migrations, manual deployment. Improvements: ALB with HTTPS, Auto Scaling across AZs, Flyway, Secrets Manager.

The work is assessed as your own, so read the code and these answers until you can explain them in your own words.
