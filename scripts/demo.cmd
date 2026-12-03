@echo off
chcp 65001 >nul
cd /d "%~dp0.."
call mvn -q package
if errorlevel 1 (
  echo Failed to build. Check Java and Maven installation.
  pause
  exit /b 1
)
java -jar target\variant25-dating-1.0.0.jar data\sample-network.json --demo
pause
