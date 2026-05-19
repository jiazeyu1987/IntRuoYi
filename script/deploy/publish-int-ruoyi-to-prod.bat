@echo off
setlocal
chcp 65001 >nul

set "SCRIPT_DIR=%~dp0"
set "PS1=%SCRIPT_DIR%promote-int-ruoyi-test-to-prod.ps1"

if not exist "%PS1%" (
  echo [FAIL] Missing promotion script: %PS1%
  exit /b 1
)

if /i "%~1"=="cancel" goto cancel
if /i "%~1"=="--yes" goto run
if /i "%~1"=="default" goto confirm
if not "%~1"=="" goto invalid

echo.
echo ======================================================
echo IntRuoyi Production Promotion
echo Source test server: 172.30.30.58
echo Target production server: 172.30.30.57
echo ======================================================
echo 1. Promote current test release to production
echo 2. Cancel
echo.
set /p CHOICE=Choose option number:

if "%CHOICE%"=="1" goto confirm
if "%CHOICE%"=="2" goto cancel
goto invalid

:confirm
if /i "%~2"=="--yes" goto run
echo.
echo [WARN] You are about to promote the current tested release from 172.30.30.58 to 172.30.30.57
set /p PROD_CONFIRM=Type PROD to continue:
if /i not "%PROD_CONFIRM%"=="PROD" (
  echo [INFO] Promotion cancelled.
  exit /b 0
)

:run
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%"
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:invalid
echo [FAIL] Invalid option: %~1 %CHOICE%
exit /b 1

:cancel
echo [INFO] Promotion cancelled.
exit /b 0
