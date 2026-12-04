@echo off
setlocal enabledelayedexpansion
title Shreya Hospital Web Platform (Spring Boot)

if not defined JAVA_HOME (
    if exist "C:\Program Files\Java\jdk-24" set "JAVA_HOME=C:\Program Files\Java\jdk-24"
)

if exist .env (
    for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
        set "line=%%A"
        if not "!line:~0,1!"=="#" if not "%%A"=="" (
            set "%%A=%%B"
        )
    )
)

echo ==================================================================
echo   Starting Shreya Hospital Web Platform (Spring Boot + MySQL)
echo ==================================================================
echo   Public Website:  http://localhost:8080/
echo   Admin Portal:    http://localhost:8080/admin/login.html
echo ==================================================================

call .\mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Dnet.bytebuddy.experimental=true"
pause
