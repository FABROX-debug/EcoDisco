@echo off
cd /d "%~dp0"
javac --release 17 -encoding UTF-8 -d clases src\*.java && jar --create --file EcoDisco.jar --main-class EcoDisco -C clases .
if errorlevel 1 (echo Error. Verifique Java 17 o superior. & pause & exit /b 1)
pause
