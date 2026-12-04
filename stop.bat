@echo off
setlocal
echo Stopping Shreya Hospital server on port 8080...
for /f "tokens=5" %%P in ('netstat -ano ^| findstr :8080 ^| findstr LISTENING') do (
    echo Terminating PID %%P...
    taskkill /PID %%P /F
)
echo Done.
