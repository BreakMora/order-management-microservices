#!/usr/bin/env sh
# Uso: ADMIN_USERNAME=... ADMIN_PASSWORD=... ./run-newman.sh [BASE_URL]
set -eu
cd "$(dirname "$0")"
: "${ADMIN_USERNAME:?Defina ADMIN_USERNAME}"
: "${ADMIN_PASSWORD:?Defina ADMIN_PASSWORD}"
mkdir -p reports
exec npx --yes newman@6 run pedidos.postman_collection.json \
  -e local.postman_environment.json \
  --env-var "baseUrl=${1:-${BASE_URL:-http://localhost:8080}}" \
  --env-var "adminUsername=$ADMIN_USERNAME" \
  --env-var "adminPassword=$ADMIN_PASSWORD" \
  -r cli,junit --reporter-junit-export reports/newman-junit.xml
