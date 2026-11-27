@echo off
chcp 65001 >nul
title RigoPapu Studio IDE - Compilador C++
echo =====================================================================
echo   INICIANDO RIGOPAPU STUDIO IDE (COMPILADOR C++)
echo   Equipo: Anguiano Garcia, Figueroa Robles, Molina Alvarado, Torres Martinez
echo =====================================================================
cd /d "%~dp0"
if not exist "%TEMP%\rigopapu_ide_bin" mkdir "%TEMP%\rigopapu_ide_bin"
javac -encoding UTF-8 -d "%TEMP%\rigopapu_ide_bin" RigoPapuStudioIDE.java
if %errorlevel% neq 0 (
    echo [ERROR] No se pudo compilar la interfaz grafica.
    pause
    exit /b %errorlevel%
)
start "" javaw "-Dfile.encoding=UTF-8" -cp "%TEMP%\rigopapu_ide_bin" RigoPapuStudioIDE
