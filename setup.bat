@echo off
setlocal
echo ==================================================================
echo   Shreya Hospital - Local Environment Setup (Windows)
echo ==================================================================

if not exist .env (
    copy .env.example .env >nul
    echo [INFO] Created .env from .env.example.
    echo [ACTION REQUIRED] Please edit .env and set DB_PASSWORD and SHREYA_INIT_ADMIN_PASSWORD before starting!
) else (
    echo [INFO] .env already exists. Preserving existing configuration.
)

if not exist uploads (
    mkdir uploads
    echo [INFO] Created local uploads directory.
)

echo.
echo Next Steps:
echo 1. Ensure MySQL 8.0+ is running on localhost:3306.
echo 2. Create database and user in MySQL:
echo      CREATE DATABASE IF NOT EXISTS shreya_hospital CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
echo      CREATE USER IF NOT EXISTS 'shreya_app'@'localhost' IDENTIFIED BY 'YOUR_STRONG_PASSWORD';
echo      GRANT ALL PRIVILEGES ON shreya_hospital.* TO 'shreya_app'@'localhost';
echo      FLUSH PRIVILEGES;
echo 3. Update DB_PASSWORD and SHREYA_INIT_ADMIN_PASSWORD in .env
echo 4. Run start.bat
echo ==================================================================
pause
