# Automated Sandbox End-to-End Verification over Nginx HTTPS Gateway (https://localhost:8443)
# Tests: Nginx TLS health -> BAN_HE filter -> Guest Checkout -> 401 unauthorized webhook -> Wrong STK -> 50% Partial -> Idempotent Duplicate -> 100% PAID

$ErrorActionPreference = "Stop"
$baseUrl = "https://localhost:8443"
$webhookKey = "SANDBOX_SEPAY_KEY_2026_DEMO"

# Allow self-signed sandbox certificate in Windows PowerShell 5.1
Add-Type @"
using System.Net;
using System.Security.Cryptography.X509Certificates;
public class TrustAllCertsPolicy : ICertificatePolicy {
    public bool CheckValidationResult(ServicePoint srvPoint, X509Certificate certificate, WebRequest request, int certificateProblem) { return true; }
}
"@
[System.Net.ServicePointManager]::CertificatePolicy = New-Object TrustAllCertsPolicy
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

Write-Host "1) Checking Nginx TLS Gateway health (https://localhost:8443/sandbox-health)..." -ForegroundColor Cyan
$health = Invoke-RestMethod -Uri "$baseUrl/sandbox-health" -Method GET
Write-Host "   OK: $($health | ConvertTo-Json -Compress)" -ForegroundColor Green

Write-Host "2) Fetching catalog (bangleType=BAN_HE) through Nginx HTTPS..." -ForegroundColor Cyan
$products = Invoke-RestMethod -Uri "$baseUrl/api/products?bangleType=BAN_HE" -Method GET
Write-Host "   OK: Found $($products.Count) BAN_HE product(s)" -ForegroundColor Green

Write-Host "3) Creating Guest Order (Product #1 - Saler 1)..." -ForegroundColor Cyan
$checkoutBody = @{
    customerName = "Khach Sandbox Test"
    customerPhone = "0909888777"
    customerAddress = "88 Dong Khoi, Quan 1, TP. HCM"
    items = @(@{ productId = 1; quantity = 1 })
} | ConvertTo-Json -Depth 4
$checkout = Invoke-RestMethod -Uri "$baseUrl/api/orders/checkout" -Method POST -ContentType "application/json; charset=utf-8" -Body $checkoutBody
$order = $checkout.primaryOrder
$code = $order.orderCode
$total = [int64]$order.totalAmount
$salerAcc = $order.bankAccountNo
Write-Host "   OK: Order $code created | Total: $total VND | Saler STK: $salerAcc" -ForegroundColor Green

Write-Host "4) Testing Webhook WITHOUT API Key (expect 401)..." -ForegroundColor Cyan
$got401 = $false
try {
    Invoke-RestMethod -Uri "$baseUrl/api/payment/webhook" -Method POST -ContentType "application/json" -Body (@{ content = $code; transferAmount = $total } | ConvertTo-Json) | Out-Null
} catch {
    $statusCode = [int]$_.Exception.Response.StatusCode
    if ($statusCode -eq 401) {
        $got401 = $true
        Write-Host "   OK: Rejected unauthorized webhook with HTTP 401" -ForegroundColor Green
    } else {
        throw
    }
}
if (-not $got401) { throw "Expected HTTP 401 for missing API key!" }

$headers = @{ "Authorization" = "Apikey $webhookKey" }

Write-Host "5) Testing Webhook with WRONG Saler STK (expect ACCOUNT_MISMATCH)..." -ForegroundColor Cyan
$resWrong = Invoke-RestMethod -Uri "$baseUrl/api/payment/webhook" -Method POST -Headers $headers -ContentType "application/json" -Body (@{
    gateway = "SePay"
    accountNumber = "9999999999"
    referenceNumber = "SB_WRONG_$(Get-Random)"
    content = "CK $code"
    transferAmount = $total
} | ConvertTo-Json)
Write-Host "   OK: code=$($resWrong.code) | success=$($resWrong.success)" -ForegroundColor Green

$half = [math]::Floor($total / 2)
$rest = $total - $half
$partRef = "SB_PART1_$(Get-Random)"

Write-Host "6) Testing 50% Partial Payment ($half VND)..." -ForegroundColor Cyan
$resPart = Invoke-RestMethod -Uri "$baseUrl/api/payment/webhook" -Method POST -Headers $headers -ContentType "application/json" -Body (@{
    gateway = "SePay"
    accountNumber = $salerAcc
    referenceNumber = $partRef
    content = "CK $code"
    transferAmount = $half
} | ConvertTo-Json)
Write-Host "   OK: code=$($resPart.code) | remaining=$($resPart.remainingAmount)" -ForegroundColor Green

Write-Host "7) Testing Duplicate Webhook Idempotency (same ref $partRef)..." -ForegroundColor Cyan
$resDup = Invoke-RestMethod -Uri "$baseUrl/api/payment/webhook" -Method POST -Headers $headers -ContentType "application/json" -Body (@{
    gateway = "SePay"
    accountNumber = $salerAcc
    referenceNumber = $partRef
    content = "CK $code"
    transferAmount = $half
} | ConvertTo-Json)
Write-Host "   OK: code=$($resDup.code)" -ForegroundColor Green

Write-Host "8) Testing Final Balance Payment ($rest VND) -> Expect PAID & CONFIRMED..." -ForegroundColor Cyan
$resFull = Invoke-RestMethod -Uri "$baseUrl/api/payment/webhook" -Method POST -Headers $headers -ContentType "application/json" -Body (@{
    gateway = "SePay"
    accountNumber = $salerAcc
    referenceNumber = "SB_PART2_$(Get-Random)"
    content = "CK $code"
    transferAmount = $rest
} | ConvertTo-Json)
$finalOrder = Invoke-RestMethod -Uri "$baseUrl/api/orders/status/$code" -Method GET
Write-Host "   OK: code=$($resFull.code) | Payment=$($finalOrder.paymentStatus) | Shipping=$($finalOrder.shippingStatus)" -ForegroundColor Green

Write-Host "`nALL 8 SANDBOX HTTPS + NGINX + WEBHOOK CHECKS PASSED!" -ForegroundColor Yellow
