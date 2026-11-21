@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

call build.bat
if errorlevel 1 exit /b 1

java -cp "build\classes;build\demo-classes;build\test-classes" SelfTest
