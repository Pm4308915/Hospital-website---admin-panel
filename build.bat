@echo off
echo ==================================================================
echo   Building Shreya Hospital Web Application (Java)...
echo ==================================================================

if not exist bin mkdir bin

javac -encoding UTF-8 -d bin src/com/shreya/hospital/util/*.java src/com/shreya/hospital/model/*.java src/com/shreya/hospital/handler/*.java src/com/shreya/hospital/*.java

if %errorlevel% neq 0 (
    echo [ERROR] Compilation failed. Please check Java installation.
    pause
    exit /b %errorlevel%
)

echo [SUCCESS] Compilation completed successfully!
