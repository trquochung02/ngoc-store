param(
    [string]$ApiOrigin = "",
    [string]$BasePath = "/ngoc-store/",
    [string]$RepoUrl = "https://github.com/trquochung02/ngoc-store.git"
)

$ErrorActionPreference = "Stop"

if (-not $ApiOrigin) {
    $logs = docker logs ngoc-sandbox-tunnel 2>&1 | Out-String
    $matches = [regex]::Matches($logs, 'https://[a-z0-9-]+\.trycloudflare\.com')
    if ($matches.Count -gt 0) {
        $ApiOrigin = $matches[$matches.Count - 1].Value
        Write-Host "Auto-detected live Sandbox Backend URL: $ApiOrigin" -ForegroundColor Green
    } else {
        throw "Could not auto-detect Cloudflare Tunnel URL. Pass -ApiOrigin 'https://your-backend-url'."
    }
}

Write-Host "Building Frontend for GitHub Pages ($BasePath -> $ApiOrigin)..." -ForegroundColor Cyan
Set-Location "f:\Ngic\frontend"
$env:VITE_BASE_PATH = $BasePath
$env:VITE_API_ORIGIN = $ApiOrigin
npm run build
if ($LASTEXITCODE -ne 0) { throw "Vite build failed!" }

Copy-Item "dist\index.html" "dist\404.html" -Force
New-Item -ItemType File -Path "dist\.nojekyll" -Force | Out-Null

$tmpDir = Join-Path $env:TEMP "ngoc-gh-pages-deploy"
if (Test-Path $tmpDir) { Remove-Item $tmpDir -Recurse -Force }
Copy-Item "f:\Ngic\frontend\dist" $tmpDir -Recurse

Set-Location $tmpDir
git init -b gh-pages | Out-Null
git add -A
git commit -m "Deploy Frontend to GitHub Pages (API: $ApiOrigin)" | Out-Null
git remote add origin $RepoUrl
git push -f origin gh-pages

Set-Location "f:\Ngic"
Remove-Item $tmpDir -Recurse -Force
Write-Host "`nDone! GitHub Pages will update in ~25 seconds at:" -ForegroundColor Green
Write-Host "https://trquochung02.github.io$BasePath" -ForegroundColor Yellow