@echo off
chcp 65001 >nul
echo Dang khoi dong lai dich vu SQL Server (SQLEXPRESS)...
net stop MSSQL$SQLEXPRESS
net start MSSQL$SQLEXPRESS
if errorlevel 1 (
    echo.
    echo LOI: Vui long click chuot phai vao restart_sql_and_run.bat -^> chon "Run as administrator".
    pause
    exit /b 1
)
echo.
echo Dang mo Phan mem Quan ly Nhan su...
call "%~dp0run_app.bat"
