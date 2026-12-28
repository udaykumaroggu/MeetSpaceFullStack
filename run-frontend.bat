@echo off
setlocal
cd /d "%~dp0frontend"
where npm >nul 2>&1
if errorlevel 1 (
  echo Node.js and npm are required. See README.md.
  pause
  exit /b 1
)
if not exist node_modules (
  call npm install
  if errorlevel 1 exit /b 1
)
call npm run dev
