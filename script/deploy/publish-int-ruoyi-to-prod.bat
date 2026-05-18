@echo off
setlocal
chcp 65001 >nul

set "SCRIPT_DIR=%~dp0"
set "PS1=%SCRIPT_DIR%publish-int-ruoyi-to-test.ps1"
set "SERVER_HOST=172.30.30.57"
set "REMOTE_APP_DIR=/opt/intruoyi/runtime"
set "FRONTEND_PORT=8081"
set "BACKEND_PORT=48081"

if not exist "%PS1%" (
  echo [FAIL] Missing publish script: %PS1%
  exit /b 1
)

if /i "%~1"=="cancel" goto cancel

set "PS_ARGS=-ServerHost ""%SERVER_HOST%"" -RemoteAppDir ""%REMOTE_APP_DIR%"" -FrontendPort %FRONTEND_PORT% -BackendPort %BACKEND_PORT%"

if /i "%~1"=="default" goto select_default
if /i "%~1"=="skip-db" goto select_skip_db
if /i "%~1"=="skip-minio" goto select_skip_minio
if /i "%~1"=="skip-data" goto select_skip_data
if not "%~1"=="" goto invalid

echo.
echo =========================================
echo IntRuoyi Production Publish
echo Target server: %SERVER_HOST%
echo =========================================
echo 1. Default publish
echo 2. Skip database sync
echo 3. Skip MinIO sync
echo 4. Skip database and MinIO
echo 5. Cancel
echo.
set /p CHOICE=Choose option number:

if "%CHOICE%"=="1" goto select_default
if "%CHOICE%"=="2" goto select_skip_db
if "%CHOICE%"=="3" goto select_skip_minio
if "%CHOICE%"=="4" goto select_skip_data
if "%CHOICE%"=="5" goto cancel
goto invalid

:select_default
goto confirm

:select_skip_db
set "PS_ARGS=%PS_ARGS% -SkipDatabaseSync"
goto confirm

:select_skip_minio
set "PS_ARGS=%PS_ARGS% -SkipMinioSync"
goto confirm

:select_skip_data
set "PS_ARGS=%PS_ARGS% -SkipDatabaseSync -SkipMinioSync"
goto confirm

:confirm
if /i "%~2"=="--yes" goto run
echo.
echo [WARN] You are about to publish to the production server: %SERVER_HOST%
set /p PROD_CONFIRM=Type PROD to continue:
if /i not "%PROD_CONFIRM%"=="PROD" (
  echo [INFO] Publish cancelled.
  exit /b 0
)

:run
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" %PS_ARGS%
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:invalid
echo [FAIL] Invalid option: %~1 %CHOICE%
exit /b 1

:cancel
echo [INFO] Publish cancelled.
exit /b 0
