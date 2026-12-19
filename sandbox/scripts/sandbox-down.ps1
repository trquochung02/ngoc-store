# Stop Isolated Docker Sandbox (use -ResetData to wipe sandbox DB, uploads & certs cleanly)
param(
    [switch]$ResetData
)

Set-Location "F:\Ngic\sandbox"

if ($ResetData) {
    Write-Host "🧹 Dừng Sandbox và XÓA SẠCH dữ liệu sandbox (DB, uploads, TLS certs)..." -ForegroundColor Yellow
    docker compose -f docker-compose.sandbox.yml --env-file .env.sandbox down -v --remove-orphans
} else {
    Write-Host "🛑 Dừng Sandbox (giữ nguyên dữ liệu sandbox volumes)..." -ForegroundColor Cyan
    docker compose -f docker-compose.sandbox.yml --env-file .env.sandbox down
}
