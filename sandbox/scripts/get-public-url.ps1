$logs = docker logs ngoc-ms-tunnel 2>&1
$match = ($logs | Select-String -Pattern "https://[a-z0-9-]+\.trycloudflare\.com" -AllMatches).Matches | Select-Object -Last 1
if ($match) {
    $url = $match.Value
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "PUBLIC HTTPS GATEWAY URL:" -ForegroundColor Cyan
    Write-Host "  $url" -ForegroundColor Yellow
    Write-Host "Webhook URL: $url/api/payment/webhook" -ForegroundColor White
    Write-Host "==========================================================" -ForegroundColor Green
} else {
    Write-Host "No trycloudflare.com URL found yet in ngoc-ms-tunnel logs." -ForegroundColor Yellow
}