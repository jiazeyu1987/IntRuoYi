@echo off
setlocal
chcp 65001 >nul

set "SCRIPT_DIR=%~dp0"
set "PS1=%SCRIPT_DIR%publish-int-ruoyi-frontend-only-to-prod.ps1"
set "SERVER_HOST=172.30.30.57"
set "REMOTE_APP_DIR=/opt/intruoyi/runtime"
set "FRONTEND_PORT=8081"
set "BACKEND_PORT=48081"

if not exist "%PS1%" (
  echo [FAIL] Missing publish script: %PS1%
  exit /b 1
)

if /i "%~1"=="cancel" goto cancel

echo.
echo ======================================================
echo IntRuoyi Frontend-Only Production Publish
echo Current local frontend -^> production server: 172.30.30.57
echo Target runtime dir: /opt/intruoyi/runtime
echo ======================================================
echo [WARN] This action rebuilds only intruoyi-frontend with the current production IMAGE_TAG.
echo [WARN] It does not update production .env, backend, MySQL, Redis, or MinIO.
set /p PROD_CONFIRM=Type FRONTEND-ONLY PROD to continue:
if /i not "%PROD_CONFIRM%"=="FRONTEND-ONLY PROD" (
  echo [INFO] Frontend-only production publish cancelled.
  exit /b 0
)

powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" -ServerHost "%SERVER_HOST%" -RemoteAppDir "%REMOTE_APP_DIR%" -FrontendPort %FRONTEND_PORT% -BackendPort %BACKEND_PORT% -ConfirmText "FRONTEND-ONLY PROD"
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:cancel
echo [INFO] Frontend-only production publish cancelled.
exit /b 0
