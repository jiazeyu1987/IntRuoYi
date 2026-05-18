@echo off
setlocal
chcp 65001 >nul

set "ROOT=%~dp0"
set "TEST_BAT=%ROOT%script\deploy\publish-int-ruoyi-to-test.bat"
set "PROD_BAT=%ROOT%script\deploy\publish-int-ruoyi-to-prod.bat"
set "TEST_RESTART_BAT=%ROOT%script\deploy\restart-int-ruoyi-to-test.bat"
set "PROD_RESTART_BAT=%ROOT%script\deploy\restart-int-ruoyi-to-prod.bat"
set "TEST_STATUS_BAT=%ROOT%script\deploy\show-int-ruoyi-test-status.bat"
set "PROD_STATUS_BAT=%ROOT%script\deploy\show-int-ruoyi-prod-status.bat"

if not exist "%TEST_BAT%" (
  echo [FAIL] Missing test publish wrapper: %TEST_BAT%
  exit /b 1
)

if not exist "%PROD_BAT%" (
  echo [FAIL] Missing production publish wrapper: %PROD_BAT%
  exit /b 1
)

if not exist "%TEST_RESTART_BAT%" (
  echo [FAIL] Missing test restart wrapper: %TEST_RESTART_BAT%
  exit /b 1
)

if not exist "%PROD_RESTART_BAT%" (
  echo [FAIL] Missing production restart wrapper: %PROD_RESTART_BAT%
  exit /b 1
)

if not exist "%TEST_STATUS_BAT%" (
  echo [FAIL] Missing test status wrapper: %TEST_STATUS_BAT%
  exit /b 1
)

if not exist "%PROD_STATUS_BAT%" (
  echo [FAIL] Missing production status wrapper: %PROD_STATUS_BAT%
  exit /b 1
)

if /i "%~1"=="test" goto route_test
if /i "%~1"=="prod" goto route_prod
if /i "%~1"=="test-restart" goto route_test_restart
if /i "%~1"=="prod-restart" goto route_prod_restart
if /i "%~1"=="test-status" goto route_test_status
if /i "%~1"=="prod-status" goto route_prod_status
if /i "%~1"=="cancel" goto cancel

echo.
echo ==============================
echo IntRuoyi Ops Tool
echo ==============================
echo [Publish]
echo 1. Test publish
echo 2. Production publish
echo.
echo [Restart]
echo 3. Test restart
echo 4. Production restart
echo.
echo [Status]
echo 5. Test status
echo 6. Production status
echo.
echo [Control]
echo 7. Cancel
echo.
set /p CHOICE=Choose option number:

if "%CHOICE%"=="1" goto route_test
if "%CHOICE%"=="2" goto route_prod
if "%CHOICE%"=="3" goto route_test_restart
if "%CHOICE%"=="4" goto route_prod_restart
if "%CHOICE%"=="5" goto route_test_status
if "%CHOICE%"=="6" goto route_prod_status
if "%CHOICE%"=="7" goto cancel

echo [FAIL] Invalid option: %CHOICE%
exit /b 1

:route_test
call "%TEST_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:route_prod
call "%PROD_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:route_test_restart
call "%TEST_RESTART_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:route_prod_restart
call "%PROD_RESTART_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:route_test_status
call "%TEST_STATUS_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:route_prod_status
call "%PROD_STATUS_BAT%" %2 %3 %4 %5 %6 %7 %8 %9
set "EXIT_CODE=%ERRORLEVEL%"
exit /b %EXIT_CODE%

:cancel
echo [INFO] Ops launcher cancelled.
exit /b 0
