$ErrorActionPreference = "Stop"
Set-Location "F:\Ngic\sandbox"

Write-Host "Checking Docker Engine..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Docker Desktop is not running. Please start Docker Desktop and retry." -ForegroundColor Yellow
    exit 1
}

if (-not (Test-Path ".env.sandbox")) {
    throw "Missing sandbox/.env.sandbox! Copy .env.sandbox.example to .env.sandbox first."
}

Write-Host "Building & starting 6 Microservices + MySQL + Redis + Kafka + Nginx API Gateway + Tunnel..." -ForegroundColor Green
docker compose -f docker-compose.microservices.yml --env-file .env.sandbox up -d --build

Write-Host "`nRunning Containers:" -ForegroundColor Green
docker compose -f docker-compose.microservices.yml --env-file .env.sandbox ps

Write-Host "`nLocal URLs:" -ForegroundColor Cyan
Write-Host "  - Local HTTP : http://localhost:8088" -ForegroundColor White
Write-Host "  - Local HTTPS: https://localhost:8443" -ForegroundColor White

Write-Host "`nChecking Public HTTPS Tunnel URL..." -ForegroundColor Cyan
& "F:\Ngic\sandbox\scripts\get-public-url.ps1"