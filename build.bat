@echo off
setlocal enableextensions
cd /d "%~dp0"

if exist build rmdir /S /Q build
mkdir build\classes build\demo-classes build\test-classes
if errorlevel 1 goto :error

echo [build] Compilando libreria (src\main\java)...
(for /R src\main\java %%f in (*.java) do @echo "%%f") > build\main-sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -d build\classes @build\main-sources.txt
if errorlevel 1 goto :error

echo [build] Compilando demo y extensiones (demo\src)...
(for /R demo\src %%f in (*.java) do @echo "%%f") > build\demo-sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -cp build\classes -d build\demo-classes @build\demo-sources.txt
if errorlevel 1 goto :error
xcopy /E /I /Y "demo\resources\*" "build\demo-classes\" >nul
if errorlevel 1 goto :error

echo [build] Compilando SelfTest (src\test\java)...
(for /R src\test\java %%f in (*.java) do @echo "%%f") > build\test-sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -cp "build\classes;build\demo-classes" -d build\test-classes @build\test-sources.txt
if errorlevel 1 goto :error

echo [build] OK
exit /b 0

:error
echo [build] ERROR: revise los mensajes anteriores.
exit /b 1
