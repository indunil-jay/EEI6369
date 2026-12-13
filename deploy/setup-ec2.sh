#!/bin/bash
# Run once on a new Amazon Linux 2023 instance:  sudo bash setup-ec2.sh
set -euo pipefail
dnf install -y docker
systemctl enable --now docker
usermod -aG docker ec2-user
echo "Docker installed. Log out and back in so the group change applies."
