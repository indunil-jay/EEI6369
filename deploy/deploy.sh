#!/bin/bash
# Pull an image from ECR and (re)start the API.
# Usage:  bash deploy.sh <image-tag = git commit SHA> [region]
set -euo pipefail
cd "$(dirname "$0")"

TAG="${1:?Usage: bash deploy.sh <git-commit-sha> [region]}"
REGION="${2:-ap-southeast-2}"
[ -f app.env ] || { echo "app.env is missing (copy app.env.example)"; exit 1; }

ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
REGISTRY="$ACCOUNT.dkr.ecr.$REGION.amazonaws.com"
IMAGE="$REGISTRY/eei6369:$TAG"

aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "$REGISTRY"
docker pull "$IMAGE"
docker rm -f eei6369-api 2>/dev/null || true
docker run -d --name eei6369-api \
  --env-file app.env \
  -p 8080:8080 \
  --restart unless-stopped \
  --read-only --tmpfs /tmp \
  --cap-drop ALL \
  --security-opt no-new-privileges \
  "$IMAGE"

echo "Waiting for the health probe..."
for _ in $(seq 1 30); do
  if curl -fs http://localhost:8080/actuator/health; then echo; exit 0; fi
  sleep 3
done
echo "Not healthy. Recent logs:"
docker logs --tail 50 eei6369-api
exit 1
