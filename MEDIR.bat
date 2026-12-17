@echo off
cd /d "%~dp0"
java -Xmx256m -cp EcoDisco.jar Medir && java -cp EcoDisco.jar Graficos
if errorlevel 1 (echo Error. Verifique Java 17 o superior. & pause & exit /b 1)
pause
