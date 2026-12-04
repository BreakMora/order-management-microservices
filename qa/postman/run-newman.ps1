# Uso: $env:ADMIN_USERNAME='...'; $env:ADMIN_PASSWORD='...'; .\run-newman.ps1 [-BaseUrl http://localhost:8080]
param([string]$BaseUrl = $(if ($env:BASE_URL) { $env:BASE_URL } else { 'http://localhost:8080' }))
if (-not $env:ADMIN_USERNAME -or -not $env:ADMIN_PASSWORD) { throw 'Defina ADMIN_USERNAME y ADMIN_PASSWORD' }
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force reports | Out-Null
npx --yes newman@6 run pedidos.postman_collection.json -e local.postman_environment.json `
  --env-var "baseUrl=$BaseUrl" --env-var "adminUsername=$env:ADMIN_USERNAME" --env-var "adminPassword=$env:ADMIN_PASSWORD" `
  -r cli,junit --reporter-junit-export reports/newman-junit.xml
exit $LASTEXITCODE
