param([switch]$ResetData)
Set-Location "F:\Ngic\sandbox"
if ($ResetData) {
    Write-Host "Stopping Microservices stack and WIPING all volumes..." -ForegroundColor Yellow
    docker compose -f docker-compose.microservices.yml --env-file .env.sandbox down -v --remove-orphans
} else {
    Write-Host "Stopping Microservices stack (preserving volumes)..." -ForegroundColor Cyan
    docker compose -f docker-compose.microservices.yml --env-file .env.sandbox down
}