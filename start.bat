@echo off
title Khoi Chay He Thong Web Ban Ngoc Bao Cac
echo ========================================================
echo DANG KHOI CHAY HE THONG WEB BAN NGOC (JAVA 17 + REACT)
echo ========================================================

start "Backend Spring Boot 8080" cmd /k "cd /d F:\Ngic\backend && "C:\Users\admin\.jdks\corretto-17.0.18\bin\java.exe" -jar target\ngoc-store-backend-1.0.0.jar"

timeout /t 5

start "Frontend Vite 5173" cmd /k "cd /d F:\Ngic\frontend && npm run dev"

echo.
echo He thong da khoi chay:
echo - Backend: http://localhost:8080
echo - Frontend: http://localhost:5173
echo.
pause
