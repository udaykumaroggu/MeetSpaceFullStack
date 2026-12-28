@echo off
setlocal
cd /d "%~dp0backend"
where mvn >nul 2>&1
if not errorlevel 1 (
  call mvn spring-boot:run
  exit /b
)
if exist "%USERPROFILE%\maven\apache-maven-3.9.9\bin\mvn.cmd" (
  call "%USERPROFILE%\maven\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
  exit /b
)
echo Maven was not found. See README.md.
pause
