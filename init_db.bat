@echo off
chcp 65001 >nul
set "JAVA_EXE=C:\Users\chuco\.gemini\antigravity\scratch\.tools\jdk-17.0.21.1+2\bin\java.exe"
cd /d "%~dp0"
echo Dang khoi tao CSDL HRManagement tren SQL Server...
"%JAVA_EXE%" -cp "lib\*" scripts\InitDatabase.java sql\database.sql
if errorlevel 1 (
    echo.
    echo Khoi tao that bai! Hay kiem tra dich vu SQL Server dang chay va port 1433 da mo.
    pause
    exit /b 1
)
echo.
pause
