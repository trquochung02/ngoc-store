# Quick local launcher for Bảo Các Ngọc Quý (Java 17 + Vite)
# Make sure MySQL80 service is running first (Run as Admin: net start MySQL80)

$mysql = Get-Service MySQL80 -ErrorAction SilentlyContinue
if ($mysql -and $mysql.Status -ne 'Running') {
    Write-Host "⚠️  MySQL80 đang dừng! Hãy mở PowerShell (Run as Administrator) và chạy: net start MySQL80" -ForegroundColor Yellow
    exit 1
}

Write-Host "🚀 Khởi động Backend (Java 17, port 8080)..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location 'F:\Ngic\backend'; & 'C:\Users\admin\.jdks\corretto-17.0.18\bin\java.exe' -jar 'F:\Ngic\backend\target\ngoc-store-backend-1.0.0.jar'"

Write-Host "🚀 Khởi động Frontend (Vite, port 5173)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location 'F:\Ngic\frontend'; npm run dev"

Write-Host "✅ Hoàn tất! Mở trình duyệt tại: http://localhost:5173" -ForegroundColor Green
