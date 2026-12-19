# Build & Start full stack (MySQL 8.0 + Spring Boot Java 17 + React/Nginx) in Docker
Set-Location "F:\Ngic"

Write-Host "🔍 Kiểm tra Docker Engine..." -ForegroundColor Cyan
docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "⚠️  Docker Desktop chưa chạy! Hãy mở ứng dụng Docker Desktop, chờ báo 'Engine running' rồi chạy lại script này." -ForegroundColor Yellow
    exit 1
}

Write-Host "🐳 Đang build và khởi chạy toàn bộ stack Docker..." -ForegroundColor Green
docker compose up -d --build
if ($LASTEXITCODE -ne 0) {
    Write-Host "❌ Khởi chạy thất bại. Kiểm tra lỗi phía trên." -ForegroundColor Red
    exit 1
}

Write-Host "`n✅ Trạng thái container:" -ForegroundColor Green
docker compose ps
Write-Host "`n🌐 Truy cập website: http://localhost" -ForegroundColor Cyan
Write-Host "⚙️  Backend API trực tiếp: http://localhost:8081/api/products" -ForegroundColor Gray
Write-Host "🗄️  MySQL Docker port: localhost:3307 (DB: ngoc_store)" -ForegroundColor Gray
