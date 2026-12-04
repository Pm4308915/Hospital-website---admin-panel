@echo off
setlocal
title Shreya Hospital Web Server (Java)

echo ==================================================================
echo   Starting Shreya Hospital Redesigned Web Server (Java)
echo ==================================================================

if not exist bin\com\shreya\hospital\HospitalServer.class (
    echo Compiling Java source files...
    call build.bat
    if %errorlevel% neq 0 (
        echo [ERROR] Failed to compile. Exiting.
        pause
        exit /b %errorlevel%
    )
)

echo Starting HTTP Server on http://localhost:8080/ ...
start http://localhost:8080/
java -cp bin com.shreya.hospital.HospitalServer 8080 web

pause
