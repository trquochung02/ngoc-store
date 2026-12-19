# Start Isolated Docker + Nginx Sandbox + Free Public HTTPS Cloudflare Tunnel
$ErrorActionPreference = "Stop"
Set-Location "F:\Ngic\sandbox"

Write-Host "Checking Docker Engine..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Docker Desktop is not running. Please start Docker Desktop and retry." -ForegroundColor Yellow
    exit 1
}

Write-Host "Building & starting Docker Sandbox (MySQL + Backend + Frontend + Nginx TLS + Cloudflare Tunnel)..." -ForegroundColor Green
docker compose -f docker-compose.sandbox.yml --env-file .env.sandbox up -d --build

Write-Host "`nSandbox Containers:" -ForegroundColor Green
docker compose -f docker-compose.sandbox.yml --env-file .env.sandbox ps

Write-Host "`nLocal & LAN URLs:" -ForegroundColor Cyan
Write-Host "  - Local HTTP : http://localhost:8088" -ForegroundColor White
Write-Host "  - Local HTTPS: https://localhost:8443" -ForegroundColor White
$lanIp = (Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' -and $_.InterfaceAlias -notlike '*vEthernet*' -and $_.InterfaceAlias -notlike '*WSL*' } | Select-Object -First 1).IPAddress
if ($lanIp) {
    Write-Host "  - LAN HTTP   : http://${lanIp}:8088  (requires Windows Firewall allow on port 8088)" -ForegroundColor White
}

Write-Host "`nChecking Public HTTPS Tunnel URL..." -ForegroundColor Cyan
& "F:\Ngic\sandbox\scripts\get-public-url.ps1"
