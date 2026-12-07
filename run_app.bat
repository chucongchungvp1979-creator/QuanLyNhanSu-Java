@echo off
chcp 65001 >nul
set "JAVA_EXE=C:\Users\chuco\.gemini\antigravity\scratch\.tools\jdk-17.0.21.1+2\bin\javaw.exe"
cd /d "%~dp0"
if exist "target\hr-management-1.0.0-all.jar" (
    start "" "%JAVA_EXE%" -jar "target\hr-management-1.0.0-all.jar"
) else (
    start "" "%JAVA_EXE%" -cp "target\classes;lib\*" com.hrmgmt.Main
)
