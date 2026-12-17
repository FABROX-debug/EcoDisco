@echo off
cd /d "%~dp0"
java -Xmx256m -jar EcoDisco.jar
if errorlevel 1 (echo Error. Verifique Java 17 o superior. & pause & exit /b 1)

