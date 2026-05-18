@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "PS1=%SCRIPT_DIR%publish-int-ruoyi-to-test.ps1"

if not exist "%PS1%" (
  echo [FAIL] Missing publish script: %PS1%
  exit /b 1
)

if /i "%~1"=="default" goto run_default
if /i "%~1"=="skip-db" goto run_skip_db
if /i "%~1"=="skip-minio" goto run_skip_minio
if /i "%~1"=="skip-data" goto run_skip_data
if not "%~1"=="" goto run_passthrough

echo.
echo ==============================
echo IntRuoyi Test Publish
echo ==============================
echo 1. Default publish
echo 2. Skip database sync
echo 3. Skip MinIO sync
echo 4. Skip database and MinIO
echo 5. Cancel
echo.
set /p CHOICE=Choose option number:

if "%CHOICE%"=="1" goto run_default
if "%CHOICE%"=="2" goto run_skip_db
if "%CHOICE%"=="3" goto run_skip_minio
if "%CHOICE%"=="4" goto run_skip_data
if "%CHOICE%"=="5" goto cancel

echo [FAIL] Invalid option: %CHOICE%
exit /b 1

:run_default
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%"
goto end

:run_skip_db
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" -SkipDatabaseSync
goto end

:run_skip_minio
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" -SkipMinioSync
goto end

:run_skip_data
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" -SkipDatabaseSync -SkipMinioSync
goto end

:run_passthrough
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" %*
goto end

:cancel
echo [INFO] Publish cancelled.
set "EXIT_CODE=0"
goto done

:end
set "EXIT_CODE=%ERRORLEVEL%"

:done
exit /b %EXIT_CODE%
