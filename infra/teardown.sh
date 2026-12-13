#!/bin/bash
# FinOps clean-up: deletes every resource created by GUIDE.md. Run in AWS CloudShell.
# Usage:  bash teardown.sh [region]
set -uo pipefail
export AWS_DEFAULT_REGION="${1:-ap-southeast-2}"
export AWS_PAGER=""

echo "This permanently deletes the eei6369 EC2, RDS (and its data), ECR, VPC and IAM resources in $AWS_DEFAULT_REGION."
read -r -p "Type 'delete' to continue: " answer
[ "$answer" = "delete" ] || { echo "Nothing was changed."; exit 0; }

step() { echo; echo "== $*"; }
lookup() { aws ec2 "$1" --filters "Name=$2,Values=$3" --query "$4" --output text 2>/dev/null; }

step "EC2 instance"
ids=$(aws ec2 describe-instances --filters Name=tag:Name,Values=eei6369-app \
  Name=instance-state-name,Values=pending,running,stopping,stopped \
  --query 'Reservations[].Instances[].InstanceId' --output text)
if [ -n "$ids" ]; then
  aws ec2 terminate-instances --instance-ids $ids >/dev/null
  aws ec2 wait instance-terminated --instance-ids $ids
fi
aws ec2 delete-key-pair --key-name eei6369-key

step "RDS instance (takes several minutes)"
if aws rds delete-db-instance --db-instance-identifier eei6369-db \
     --skip-final-snapshot --delete-automated-backups >/dev/null; then
  aws rds wait db-instance-deleted --db-instance-identifier eei6369-db
fi
aws rds delete-db-subnet-group --db-subnet-group-name eei6369-db-subnets
aws rds delete-db-parameter-group --db-parameter-group-name eei6369-pg16

step "ECR repository"
aws ecr delete-repository --repository-name eei6369 --force >/dev/null

step "VPC"
vpc=$(lookup describe-vpcs tag:Name eei6369-vpc 'Vpcs[0].VpcId')
if [ -n "$vpc" ] && [ "$vpc" != "None" ]; then
  # DB-SG references App-SG, so it has to go first
  for name in eei6369-db-sg eei6369-app-sg; do
    sg=$(lookup describe-security-groups group-name "$name" 'SecurityGroups[0].GroupId')
    [ "$sg" != "None" ] && aws ec2 delete-security-group --group-id "$sg" >/dev/null
  done
  for subnet in $(lookup describe-subnets vpc-id "$vpc" 'Subnets[].SubnetId'); do
    aws ec2 delete-subnet --subnet-id "$subnet"
  done
  for name in eei6369-public-rt eei6369-private-rt; do
    rt=$(lookup describe-route-tables tag:Name "$name" 'RouteTables[0].RouteTableId')
    [ "$rt" != "None" ] && aws ec2 delete-route-table --route-table-id "$rt"
  done
  for igw in $(lookup describe-internet-gateways attachment.vpc-id "$vpc" 'InternetGateways[].InternetGatewayId'); do
    aws ec2 detach-internet-gateway --internet-gateway-id "$igw" --vpc-id "$vpc"
    aws ec2 delete-internet-gateway --internet-gateway-id "$igw"
  done
  aws ec2 delete-vpc --vpc-id "$vpc"
fi

step "IAM roles"
aws iam remove-role-from-instance-profile --instance-profile-name eei6369-ec2-role --role-name eei6369-ec2-role
aws iam delete-instance-profile --instance-profile-name eei6369-ec2-role
aws iam detach-role-policy --role-name eei6369-ec2-role \
  --policy-arn arn:aws:iam::aws:policy/AmazonEC2ContainerRegistryReadOnly
aws iam delete-role --role-name eei6369-ec2-role
aws iam delete-role-policy --role-name eei6369-github-ecr --policy-name eei6369-ecr-push
aws iam delete-role --role-name eei6369-github-ecr

step "Verification (screenshot this for the report: every list should be empty)"
echo "EC2: $(aws ec2 describe-instances --filters Name=instance-state-name,Values=pending,running,stopping,stopped \
  --query 'Reservations[].Instances[].InstanceId' --output json)"
echo "RDS: $(aws rds describe-db-instances --query 'DBInstances[].DBInstanceIdentifier' --output json)"
echo "RDS snapshots: $(aws rds describe-db-snapshots --query 'DBSnapshots[].DBSnapshotIdentifier' --output json)"
echo "ECR: $(aws ecr describe-repositories --query 'repositories[].repositoryName' --output json)"
echo "VPC: $(aws ec2 describe-vpcs --filters Name=tag:Name,Values=eei6369-vpc --query 'Vpcs[].VpcId' --output json)"
echo "Elastic IPs: $(aws ec2 describe-addresses --query 'Addresses[].PublicIp' --output json)"
