@echo off
cd /d "%~dp0"

where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
  mvn compile exec:java
  exit /b %ERRORLEVEL%
)

if exist mvnw.cmd (
  call mvnw.cmd compile exec:java
  exit /b %ERRORLEVEL%
)

echo Maven was not found. Trying to run already compiled classes...
java -cp target\classes com.enterprise.App
