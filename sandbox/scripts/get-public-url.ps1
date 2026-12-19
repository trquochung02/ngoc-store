# Print the live free public HTTPS domain assigned by Cloudflare Tunnel to the Sandbox Nginx Gateway
$logs = docker logs ngoc-sandbox-tunnel 2>&1
$match = ($logs | Select-String -Pattern "https://[a-z0-9-]+\.trycloudflare\.com" -AllMatches).Matches | Select-Object -Last 1
if ($match) {
    $url = $match.Value
    Write-Host "==========================================================" -ForegroundColor Green
    Write-Host "PUBLIC HTTPS SANDBOX URL (truy cap tu bat ky may / 4G nao):" -ForegroundColor Cyan
    Write-Host "  $url" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Webhook URL cho SePay / Casso:" -ForegroundColor Cyan
    Write-Host "  $url/api/payment/webhook" -ForegroundColor White
    Write-Host "  Header: Authorization: Apikey SANDBOX_SEPAY_KEY_2026_DEMO" -ForegroundColor Gray
    Write-Host "==========================================================" -ForegroundColor Green
} else {
    Write-Host "Chua thay URL trycloudflare.com trong log ngoc-sandbox-tunnel. Kiem tra: docker logs ngoc-sandbox-tunnel" -ForegroundColor Yellow
}
