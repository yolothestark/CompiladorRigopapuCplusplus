@echo off
chcp 65001 > nul
title Compilador Unificado C++ - Equipo RigoPapu (Traductores de Lenguajes)
cd /d "%~dp0"
if exist "AnalizadorLexicoCPP.exe" (
    ".\AnalizadorLexicoCPP.exe"
) else (
    echo Compilando el proyecto...
    g++ -std=c++17 -g AnalizadorLexico.cpp AnalizadorSintactico.cpp OptimizadorCodigo.cpp GeneradorCodigoMaquina.cpp AnalizadorLexicoCPP.cpp -o AnalizadorLexicoCPP.exe
    ".\AnalizadorLexicoCPP.exe"
)
pause
