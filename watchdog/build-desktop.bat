@echo off
setlocal
cd /d "%~dp0"

where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
  call mvn package
) else if exist mvnw.cmd (
  call mvnw.cmd package
) else (
  echo Maven was not found. Install Maven or use Maven Wrapper.
  pause
  exit /b 1
)
if errorlevel 1 (
  echo.
  echo Build failed.
  pause
  exit /b 1
)

set "APP_DIR=%~dp0target\EnterpriseWatchdog"
if not exist "%APP_DIR%" mkdir "%APP_DIR%"
if not exist "%APP_DIR%\data" mkdir "%APP_DIR%\data"

copy /Y "%~dp0target\enterprise-watchdog.jar" "%APP_DIR%\enterprise-watchdog.jar" >nul
copy /Y "%~dp0install-desktop-shortcut.ps1" "%APP_DIR%\install-desktop-shortcut.ps1" >nul

(
  echo @echo off
  echo cd /d "%%~dp0"
  echo if exist "%%JAVA_HOME%%\bin\java.exe" ^(
  echo   "%%JAVA_HOME%%\bin\java.exe" -jar "enterprise-watchdog.jar"
  echo ^) else ^(
  echo   java -jar "enterprise-watchdog.jar"
  echo ^)
  echo if errorlevel 1 ^(
  echo   echo.
  echo   echo Enterprise Watchdog could not start. Check Java 21 and the jar file.
  echo   pause
  echo ^)
) > "%APP_DIR%\Enterprise Watchdog.cmd"

echo.
echo Desktop application folder created:
echo %APP_DIR%
echo.
echo To create a desktop shortcut, run:
echo powershell -ExecutionPolicy Bypass -File "%APP_DIR%\install-desktop-shortcut.ps1"
echo.
pause
