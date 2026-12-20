$ErrorActionPreference = "Stop"
Set-Location "f:\Ngic\sandbox"

if (-not (Test-Path ".env.sandbox")) {
    throw "Missing sandbox/.env.sandbox! Copy .env.sandbox.example to .env.sandbox first."
}

Write-Host "Starting Bao Cac Ngoc Quy — Full 6-Microservices Topology (Zero Monolith)..." -ForegroundColor Cyan
docker compose -f docker-compose.microservices.yml --env-file .env.sandbox up -d --build
if ($LASTEXITCODE -ne 0) { throw "Docker Compose failed!" }

Write-Host "`n=== Microservices Status ===" -ForegroundColor Green
docker ps --filter "name=ngoc-ms-" --format "table {{.Names}}`t{{.Status}}`t{{.Ports}}"

Write-Host "`nLocal API Gateway HTTP : http://localhost:8088" -ForegroundColor Yellow
Write-Host "Local API Gateway HTTPS: https://localhost:8443" -ForegroundColor Yellow