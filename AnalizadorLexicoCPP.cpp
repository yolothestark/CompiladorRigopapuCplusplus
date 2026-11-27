// Nombres de integrantes:
// 1. Anguiano Garcia Angel Yahir Guadalupe
// 2. Figueroa Robles Axel Israel
// 3. Molina Alvarado Alvaro Moises
// 4. Torres Martinez Miguel Angel

#include <iostream>
#include <fstream>
#include <sstream>
#include <string>
#include <vector>
#include <iomanip>
#include <unordered_map>
#include <cstdlib>
#include "AnalizadorLexico.h"
#include "AnalizadorSintactico.h"
#include "GeneradorCodigoIntermedio.hpp"
#include "OptimizadorCodigo.hpp"
#include "GeneradorCodigoMaquina.hpp"
#define WIN32_LEAN_AND_MEAN
#include <windows.h>

using namespace std;

// ============================================================================
// Funciones Auxiliares de Impresión para el Compilador Unificado
// ============================================================================

// Tee buffer para capturar en archivo exactamente lo que sale en la terminal
// y poder abrirlo en otra ventana/pestaña cuando el usuario lo pida.
class DualStreamBuffer : public streambuf {
private:
    streambuf* consolaBuf;
    streambuf* archivoBuf;
public:
    DualStreamBuffer(streambuf* c, streambuf* a) : consolaBuf(c), archivoBuf(a) {}
protected:
    int overflow(int c) override {
        if (c == EOF) return !EOF;
        int r1 = consolaBuf ? consolaBuf->sputc(static_cast<char>(c)) : c;
        int r2 = archivoBuf ? archivoBuf->sputc(static_cast<char>(c)) : c;
        return (r1 == EOF || r2 == EOF) ? EOF : c;
    }
    int sync() override {
        int r1 = consolaBuf ? consolaBuf->pubsync() : 0;
        int r2 = archivoBuf ? archivoBuf->pubsync() : 0;
        return (r1 == 0 && r2 == 0) ? 0 : -1;
    }
};

void pausarYOfrecerOtraVentana(const string& archivoReporte, const string& archivoEjecutable = "") {
    cout << "\n+------------------------------------------------------------------------------+\n";
    cout << "| [ACCIONES DE VISUALIZACION]                                                  |\n";
    cout << "|  * Presione [ENTER] para regresar al Menu Principal.                         |\n";
    cout << "|  * Escriba  [V] + ENTER para abrir esta salida de terminal en otra pestaña.  |\n";
    if (!archivoEjecutable.empty()) {
        cout << "|  * Escriba  [E] + ENTER para abrir el ejecutable (" << left << setw(23) << archivoEjecutable << ")   |\n";
    }
    cout << "+------------------------------------------------------------------------------+\n";
    cout << "  Accion [Enter / V" << (archivoEjecutable.empty() ? "" : " / E") << "]: ";

    string resp;
    if (!getline(cin, resp)) return;
    if (!resp.empty() && resp.back() == '\r') resp.pop_back();

    if (resp == "v" || resp == "V") {
        string cmd = "start notepad.exe \"" + archivoReporte + "\"";
        system(cmd.c_str());
    } else if ((resp == "e" || resp == "E") && !archivoEjecutable.empty()) {
        string cmd = "start notepad.exe \"" + archivoEjecutable + "\"";
        system(cmd.c_str());
    }
}

void imprimirCodigoFuenteNumerado(const string& codigoFuente) {
    cout << "+------+------------------------------------------------------------------------+\n";
    cout << "| Lin. | Codigo Fuente C++                                                      |\n";
    cout << "+------+------------------------------------------------------------------------+\n";
    stringstream ss(codigoFuente);
    string linea;
    int numLinea = 1;
    while (getline(ss, linea)) {
        if (!linea.empty() && linea.back() == '\r') {
            linea.pop_back();
        }
        // Reemplazar tabuladores por espacios para alineación limpia
        string lineaLimpia;
        for (char c : linea) {
            if (c == '\t') lineaLimpia += "    ";
            else lineaLimpia += c;
        }
        if (lineaLimpia.size() > 70) {
            lineaLimpia = lineaLimpia.substr(0, 67) + "...";
        }
        cout << "| " << right << setw(4) << numLinea++ << " | "
             << left << setw(70) << lineaLimpia << " |\n";
    }
    cout << "+------+------------------------------------------------------------------------+\n";
}

void imprimirTablaTokensLexicos(const vector<Token>& tokens) {
    cout << "\n+------------------------------------------------------------------------------+\n";
    cout << "| TABLA DE TOKENS GENERADOS POR EL ANALIZADOR LEXICO                           |\n";
    cout << "+------+--------+---------+--------------------------+-------------------------+\n";
    cout << "| No.  | Linea  | Columna | Tipo de Token            | Lexema / Valor          |\n";
    cout << "+------+--------+---------+--------------------------+-------------------------+\n";

    if (tokens.empty()) {
        cout << "|  --  |   --   |   --    | (Sin tokens)             | --                      |\n";
    } else {
        int idx = 1;
        for (const auto& tok : tokens) {
            string val = tok.valor;
            if (val.size() > 23) {
                val = val.substr(0, 20) + "...";
            }
            cout << "| " << right << setw(3) << idx++ << "  | "
                 << right << setw(6) << tok.linea << " | "
                 << right << setw(7) << tok.columna << " | "
                 << left << setw(24) << tok.tipo << " | "
                 << left << setw(23) << val << " |\n";
        }
    }
    cout << "+------+--------+---------+--------------------------+-------------------------+\n";
    cout << "  [+] Total de tokens reconocidos: " << tokens.size() << "\n";
}

void imprimirTablaErroresLexicos(const vector<ErrorLexico>& errores) {
    cout << "\n+------------------------------------------------------------------------------------------+\n";
    cout << "| [!] TABLA DE ERRORES LEXICOS DETECTADOS                                                  |\n";
    cout << "+------+-------+---------+--------------------+--------------------------------------------+\n";
    cout << "| No.  | Linea | Columna | Lexema Invalido    | Diagnostico Lexico                         |\n";
    cout << "+------+-------+---------+--------------------+--------------------------------------------+\n";
    int idx = 1;
    for (const auto& err : errores) {
        string val = err.valor;
        for (char& c : val) {
            if (c == '\n' || c == '\r') c = ' ';
        }
        if (val.size() > 18) val = val.substr(0, 15) + "...";
        string msg = err.mensaje;
        if (msg.size() > 42) msg = msg.substr(0, 39) + "...";

        cout << "| " << right << setw(3) << idx++ << "  | "
             << right << setw(5) << err.linea << " | "
             << right << setw(7) << err.columna << " | "
             << left << setw(18) << val << " | "
             << left << setw(42) << msg << " |\n";
    }
    cout << "+------+-------+---------+--------------------+--------------------------------------------+\n";
}

void imprimirTablaErroresSintacticosSemanticos(const vector<ErrorSintactico>& errores) {
    cout << "\n+------------------------------------------------------------------------------------------+\n";
    cout << "| [!] TABLA DE ERRORES SINTACTICOS Y SEMANTICOS DETECTADOS                                 |\n";
    cout << "+------+--------------+-------+---------+--------------------------------------------------+\n";
    cout << "| No.  | Categoria    | Linea | Columna | Diagnostico                                      |\n";
    cout << "+------+--------------+-------+---------+--------------------------------------------------+\n";
    int idx = 1;
    for (const auto& err : errores) {
        string msg = err.mensaje;
        if (msg.size() > 48) msg = msg.substr(0, 45) + "...";
        cout << "| " << right << setw(3) << idx++ << "  | "
             << left << setw(12) << err.tipo << " | "
             << right << setw(5) << err.linea << " | "
             << right << setw(7) << err.columna << " | "
             << left << setw(48) << msg << " |\n";
    }
    cout << "+------+--------------+-------+---------+--------------------------------------------------+\n";
    for (const auto& err : errores) {
        cout << "  [!] [" << err.tipo << "] Linea " << err.linea
             << ", Columna " << err.columna << ": " << err.mensaje << "\n";
    }
}

// ============================================================================
// PIPELINE UNIFICADO DEL COMPILADOR C++ (TODAS LAS FASES EN UNO SOLO)
// Fase 1: Código Fuente
// Fase 2: Análisis Léxico (Tabla de Tokens + Errores Léxicos)
// Fase 3: Análisis Sintáctico y Semántico (Tabla de Símbolos + Errores)
// Fase 4: Generación de Código Intermedio (TAC - 3 Direcciones)
// Fase 5: Optimización de Código Intermedio (4 Reglas + Bitácora)
// Fase 6: Generación de Código Máquina, Optimización ISA, Direcciones, .rpe y CPU
// ============================================================================
void ejecutarCompiladorUnificado(const string& titulo,
                                 const string& codigoFuente,
                                 const string& archivoEjecutable,
                                 bool mostrarTablaTokensCompleta = true) {
    cout << "\n================================================================================" << endl;
    cout << "  " << titulo << endl;
    cout << "================================================================================" << endl;

    // ------------------------------------------------------------------------
    // FASE 1: CÓDIGO FUENTE DE ENTRADA
    // ------------------------------------------------------------------------
    cout << "\n[FASE 1] CODIGO FUENTE DE ENTRADA:" << endl;
    imprimirCodigoFuenteNumerado(codigoFuente);

    // ------------------------------------------------------------------------
    // FASE 2: ANÁLISIS LÉXICO
    // ------------------------------------------------------------------------
    cout << "\n[FASE 2] ANALISIS LEXICO ( ESCANER DE TOKENS ):" << endl;
    AnalizadorLexico lexico;
    vector<Token> tokens = lexico.analizar(codigoFuente);

    if (mostrarTablaTokensCompleta) {
        imprimirTablaTokensLexicos(tokens);
    }

    if (lexico.tieneErrores()) {
        imprimirTablaErroresLexicos(lexico.obtenerErrores());
        cout << "  [X] Compilacion detenida en Fase 2 por errores lexicos ("
             << lexico.obtenerErrores().size() << " error(es))." << endl;
        return;
    }
    cout << "  [+] Fase Lexica exitosa: 0 errores lexicos (" << tokens.size() << " tokens validos)." << endl;

    // ------------------------------------------------------------------------
    // FASE 3: ANÁLISIS SINTÁCTICO Y SEMÁNTICO + TABLA DE SÍMBOLOS
    // ------------------------------------------------------------------------
    cout << "\n[FASE 3] ANALISIS SINTACTICO, SEMANTICO Y TABLA DE SIMBOLOS:" << endl;
    AnalizadorSintactico sintactico;
    sintactico.analizar(tokens);

    sintactico.obtenerTablaSimbolos().imprimirTablaSimbolos();

    if (sintactico.tieneErrores()) {
        imprimirTablaErroresSintacticosSemanticos(sintactico.obtenerErrores());
        cout << "  [X] Compilacion detenida en Fase 3 por errores sintacticos/semanticos ("
             << sintactico.obtenerErrores().size() << " error(es))." << endl;
        return;
    }
    cout << "  [+] Fase Sintactica y Semantica exitosa: 0 errores detectados." << endl;

    // ------------------------------------------------------------------------
    // FASE 4 Y 5: GENERACIÓN Y OPTIMIZACIÓN DE CÓDIGO INTERMEDIO (TAC)
    // ------------------------------------------------------------------------
    cout << "\n[FASE 4 Y 5] GENERACION Y OPTIMIZACION DE CODIGO INTERMEDIO (3 DIRECCIONES - TAC):" << endl;
    const vector<InstruccionTAC>& tacOriginal = sintactico.obtenerGenerador().obtenerInstrucciones();
    OptimizadorCodigo optimizadorTAC;
    vector<InstruccionTAC> tacOptimizado = optimizadorTAC.optimizar(tacOriginal);
    optimizadorTAC.imprimirComparativa();

    // ------------------------------------------------------------------------
    // FASE 6: GENERACIÓN DE CÓDIGO MÁQUINA, DIRECCIONAMIENTO Y EJECUCIÓN
    // ------------------------------------------------------------------------
    cout << "\n[FASE 6] GENERACION DE CODIGO MAQUINA, DIRECCIONAMIENTO Y EJECUCION EN CPU:" << endl;
    GeneradorCodigoMaquina generadorMaquina;
    if (!generadorMaquina.generarDesdeTAC(tacOptimizado, false)) {
        generadorMaquina.imprimirErrores();
        return;
    }

    generadorMaquina.imprimirMapeoInstrucciones();
    generadorMaquina.imprimirOptimizacionInstrucciones();
    generadorMaquina.imprimirAsignacionDireccionesYTablaSimbolos();
    generadorMaquina.configurarEntornoYGenerarEjecutable(archivoEjecutable);
    generadorMaquina.imprimirPreparacionYEjecucion(archivoEjecutable);

    // ------------------------------------------------------------------------
    // RESUMEN EJECUTIVO FINAL DE TODAS LAS ETAPAS DEL COMPILADOR
    // ------------------------------------------------------------------------
    int tuplasOrig = 0;
    for (const auto& t : tacOriginal) if (!t.esComentarioSeccion) tuplasOrig++;
    int tuplasOpt = 0;
    for (const auto& t : tacOptimizado) if (!t.esComentarioSeccion) tuplasOpt++;

    cout << "\n+--------------------------------------------------------------------------------------+\n";
    cout << "| RESUMEN INTEGRAL DE COMPILACION (TODAS LAS FASES COMPLETADAS)                        |\n";
    cout << "+------------------------------------+-------------------------------------------------+\n";
    cout << "| Fase del Compilador                | Estado y Resultado                              |\n";
    cout << "+------------------------------------+-------------------------------------------------+\n";
    cout << "| 1. Analisis Lexico                 | [OK] " << left << setw(42) << (to_string(tokens.size()) + " tokens reconocidos (0 errores)") << " |\n";
    cout << "| 2. Analisis Sintactico y Semantico | [OK] " << left << setw(42) << (to_string(sintactico.obtenerTablaSimbolos().obtenerHistorialSimbolos().size()) + " simbolo(s) validados en Tabla") << " |\n";
    cout << "| 3. Codigo Intermedio (TAC)         | [OK] " << left << setw(42) << (to_string(tuplasOrig) + " tuplas de 3 direcciones generadas") << " |\n";
    cout << "| 4. Optimizacion de Codigo (TAC)    | [OK] " << left << setw(42) << (to_string(tuplasOrig) + " -> " + to_string(tuplasOpt) + " tuplas (" + to_string(optimizadorTAC.obtenerBitacora().size()) + " optimizaciones)") << " |\n";
    cout << "| 5. Codigo Maquina y Direcciones    | [OK] " << left << setw(42) << (to_string(generadorMaquina.obtenerCodigoOptimizado().size()) + " instrucciones RISC direccionadas") << " |\n";
    cout << "| 6. Archivo Ejecutable y CPU        | [OK] " << left << setw(42) << ("Generado y ejecutado: " + archivoEjecutable) << " |\n";
    cout << "+------------------------------------+-------------------------------------------------+\n";
}

// ============================================================================
// Función original de Actividad 13 conservada intacta para compatibilidad
// ============================================================================
void probarFlujoCompletoGeneracionCodigo(const string& titulo,
                                         const string& codigoFuente,
                                         const string& archivoEjecutable) {
    ejecutarCompiladorUnificado(titulo, codigoFuente, archivoEjecutable, false);
}

// ============================================================================
// Pruebas originales de la Actividad 12 y Actividad 13 (Revisadas por Profesor)
// ============================================================================
void ejecutarPruebasActividadesAnteriores() {
    cout << "\n================================================================================" << endl;
    cout << "  HISTORIAL DE PRACTICAS REVISADAS (ACTIVIDADES 12 Y 13)" << endl;
    cout << "================================================================================" << endl;

    // ------------------------------------------------------------------------
    // Pruebas individuales de Actividad 12 (4 Reglas de Optimización TAC)
    // ------------------------------------------------------------------------
    cout << "\n>>> [ACTIVIDAD 12] PRUEBA DE LAS 4 REGLAS DE OPTIMIZACION DE CODIGO INTERMEDIO:" << endl;
    vector<InstruccionTAC> tuplasAct12 = {
        {"t1 = a + b", "Suma inicial de a + b", false},
        {"t2 = a + b", "Calculo repetido de a + b (Regla 3)", false},
        {"basura = 999", "Variable nunca utilizada (Regla 2)", false},
        {"temp = t1", "Asignacion temporal intermedia (Regla 4)", false},
        {"temp = t2", "Sobrescritura de temp sin lectura previa (Regla 4)", false},
        {"goto L_SALIDA", "Salto incondicional hacia L_SALIDA (Regla 1)", false},
        {"codigoMuerto = 123", "Instruccion inalcanzable tras goto (Regla 1)", false},
        {"L_SALIDA:", "Etiqueta destino del salto", false},
        {"result = temp", "Copia final a result (Regla 4)", false}
    };
    OptimizadorCodigo optAct12;
    optAct12.optimizar(tuplasAct12);
    optAct12.imprimirComparativa();

    // ------------------------------------------------------------------------
    // Pruebas de Actividad 13 (Generación de Código Máquina y Ejecución)
    // ------------------------------------------------------------------------
    cout << "\n================================================================================" << endl;
    cout << "  ACTIVIDAD 13.- GENERACION DE CODIGO (CODIGO MAQUINA Y EJECUCION) - C++" << endl;
    cout << "================================================================================" << endl;

    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 1 (VALIDA): 1.1. MAPEO DE INSTRUCCIONES (TAC A CODIGO MAQUINA)" << endl;
    cout << "================================================================================" << endl;
    vector<InstruccionTAC> casoMapeo = {
        {"t1 = a + b", "Suma a y b en el temporal t1", false},
        {"t2 = t1 * c", "Multiplica t1 por c en el temporal t2", false},
        {"result = t2", "Asigna el resultado final a result", false}
    };
    GeneradorCodigoMaquina genMapeo;
    genMapeo.generarDesdeTAC(casoMapeo, false, {{"a", 4}, {"b", 6}, {"c", 5}});
    genMapeo.imprimirMapeoInstrucciones();

    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 2 (VALIDA): 1.2. OPTIMIZACION DE INSTRUCCIONES DE MAQUINA" << endl;
    cout << "================================================================================" << endl;
    vector<InstruccionTAC> casoOptMaquina = {
        {"t1 = a + b", "Suma inicial de a y b en t1", false},
        {"t2 = t1 + c", "Suma encadenada de t1 y c en t2", false},
        {"result = t2", "Almacena t2 en result", false}
    };
    GeneradorCodigoMaquina genOptMaquina;
    genOptMaquina.generarDesdeTAC(casoOptMaquina, true, {{"a", 10}, {"b", 20}, {"c", 30}});
    genOptMaquina.imprimirOptimizacionInstrucciones();

    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 3 (VALIDA): 2. ASIGNACION DE DIRECCIONES DE MEMORIA Y TABLA DE SIMBOLOS" << endl;
    cout << "================================================================================" << endl;
    vector<InstruccionTAC> casoDirecciones = {
        {"L1: t1 = a + b", "Etiqueta L1: suma a + b en t1", false},
        {"L2: t2 = t1 * c", "Etiqueta L2: multiplica t1 * c en t2", false},
        {"result = t2", "Guarda el resultado final en result", false}
    };
    GeneradorCodigoMaquina genDirecciones;
    genDirecciones.generarDesdeTAC(casoDirecciones, false, {{"a", 10}, {"b", 20}, {"c", 3}});
    genDirecciones.imprimirAsignacionDireccionesYTablaSimbolos();

    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 4 (VALIDA): 3. PREPARACION PARA LA EJECUCION Y SIMULACION DE CPU" << endl;
    cout << "================================================================================" << endl;
    genDirecciones.configurarEntornoYGenerarEjecutable("programa_ejecutable_p4.rpe", {{"a", 10}, {"b", 20}, {"c", 3}});
    genDirecciones.imprimirPreparacionYEjecucion("programa_ejecutable_p4.rpe");

    string codigoFuenteIntegral = R"(
        int a = 12;
        int b = 8;
        int c = 4;

        // Variable sin uso (sera limpiada en fase de optimizacion TAC)
        int basura = 777;

        // Expresion aritmetica combinada
        int suma = a + b;
        int producto = suma * c;

        // Salto con codigo muerto intermedio
        goto L_CALCULO_FINAL;
        a = 999;
        L_CALCULO_FINAL:

        int result = producto - 10;
    )";
    probarFlujoCompletoGeneracionCodigo(
        "PRUEBA 5 (VALIDA): PIPELINE COMPLETO DEL COMPILADOR (FUENTE C++ A EJECUTABLE)",
        codigoFuenteIntegral,
        "ejecutable_integral_p5.rpe"
    );

    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 6A (INVALIDA): ERRORES DE TRADUCCION ISA Y DIRECCIONAMIENTO DE MEMORIA" << endl;
    cout << "================================================================================" << endl;
    vector<InstruccionTAC> casoInvalidoMaquina = {
        {"t1 = a @ b", "Error: Operador '@' no existe en el conjunto de instrucciones de la ALU", false},
        {"t2 = t1 / 0", "Error: Division por cero al mapear instruccion DIV R1, 0", false},
        {"goto L_NO_DECLARADA", "Error: Salto JMP hacia una etiqueta sin direccion en 0x1000+", false},
        {"123invalido = t2", "Error: Simbolo de destino invalido para la Tabla de Simbolos (0x2000+)", false}
    };
    GeneradorCodigoMaquina genInvalido;
    if (!genInvalido.generarDesdeTAC(casoInvalidoMaquina)) {
        genInvalido.imprimirErrores();
    }

    string codigoFuenteInvalido = R"(
        int a = 10;
        int b = "texto_incompatible";
        int c = a / 0;
        result = noDeclarada + 5;
    )";
    probarFlujoCompletoGeneracionCodigo(
        "PRUEBA 6B (INVALIDA): CODIGO FUENTE CON ERRORES QUE IMPIDEN GENERAR EJECUTABLE",
        codigoFuenteInvalido,
        "ejecutable_invalido.rpe"
    );
}

// ============================================================================
// Caso Maestro Integral del Compilador (Muestra todas las fases y tablas)
// ============================================================================
void ejecutarDemostracionMaestroIntegral() {
    string codigoMaestro = R"(// Programa Maestro Integral - Compilador C++ RigoPapu
int precioBase = 25;
int cantidad = 4;
int descuento = 15;

// 1. Variable no utilizada (sera eliminada por Regla 2 de Optimizacion TAC)
int variableSinUso = 404;

// 2. Expresiones aritmeticas y calculo repetido (Regla 3 de Optimizacion TAC)
int subtotal = precioBase * cantidad;
int subtotalRepetido = precioBase * cantidad;

// 3. Asignacion sobrescrita sin lectura previa (Regla 4 de Optimizacion TAC)
int bono = 100;
bono = 30;

int acumulado = subtotal + bono;

// 4. Salto con codigo muerto intermedio (Regla 1 de Optimizacion TAC)
goto L_APLICAR_DESCUENTO;
acumulado = 9999;
L_APLICAR_DESCUENTO:

// 5. Estructura condicional if-else evaluada en tiempo de ejecucion
int result = 0;
if (acumulado > 100) {
    result = acumulado - descuento;
} else {
    result = acumulado;
})";

    ejecutarCompiladorUnificado(
        "DEMOSTRACION INTEGRAL DEL COMPILADOR C++ (TODAS LAS FASES EN UNO SOLO)",
        codigoMaestro,
        "ejecutable_maestro_integral.rpe",
        true
    );
}

// ============================================================================
// Galería de Casos de Prueba por Estructura y Validación de Errores
// ============================================================================
void ejecutarCasoGaleria(int opcionCaso) {
    if (opcionCaso == 1) {
        string codigoIfElse = R"(// Caso 1: Estructura Condicional if-else y Operadores Relacionales
int temperatura = 35;
int umbral = 25;
int result = 0;

if (temperatura >= umbral) {
    result = temperatura * 2;
} else {
    result = temperatura + 10;
})";
        ejecutarCompiladorUnificado(
            "CASO 1: ESTRUCTURA CONDICIONAL IF - ELSE (FLUJO COMPLETO)",
            codigoIfElse,
            "ejecutable_if_else.rpe",
            true
        );
    } else if (opcionCaso == 2) {
        string codigoWhile = R"(// Caso 2: Ciclo While con Acumulador Aritmetico
int contador = 1;
int limite = 4;
int result = 0;

while (contador <= limite) {
    result = result + 10;
    contador = contador + 1;
})";
        ejecutarCompiladorUnificado(
            "CASO 2: ESTRUCTURA CICLICA WHILE EN PROCESADOR (FLUJO COMPLETO)",
            codigoWhile,
            "ejecutable_while.rpe",
            true
        );
    } else if (opcionCaso == 3) {
        string codigoSwitch = R"(// Caso 3: Estructura Switch-Case-Default con Break
int opcion = 2;
int base = 50;
int result = 0;

switch (opcion) {
    case 1:
        result = base + 10;
        break;
    case 2:
        result = base * 3;
        break;
    default:
        result = base;
        break;
})";
        ejecutarCompiladorUnificado(
            "CASO 3: ESTRUCTURA SWITCH - CASE - DEFAULT (FLUJO COMPLETO)",
            codigoSwitch,
            "ejecutable_switch.rpe",
            true
        );
    } else if (opcionCaso == 4) {
        string codigoPOO = R"(// Caso 4: Clases, Metodos, Instanciacion con 'new' y Llamadas
class Calculadora {
    int obtenerBono() {
        int bono = 45;
        return bono;
    }
}

Calculadora calc = new Calculadora();
int valorInicial = 55;
int bonoObtenido = calc.obtenerBono();
int result = valorInicial + bonoObtenido;)";
        ejecutarCompiladorUnificado(
            "CASO 4: CLASES, METODOS Y OBJETOS EN C++ (FLUJO COMPLETO)",
            codigoPOO,
            "ejecutable_poo.rpe",
            true
        );
    } else if (opcionCaso == 5) {
        string codigoErrLexico = R"(// Caso 5: Deteccion de Errores Lexicos
int 123variableMalFormada = 10;
float piInvalido = 3.14.159;
int costo$ = 50 @ 2;
string textoSinCerrar = "Cadena abierta sin comillas;)";
        ejecutarCompiladorUnificado(
            "CASO 5 (PRUEBA INVALIDA): DETECCION DE ERRORES LEXICOS",
            codigoErrLexico,
            "ejecutable_err_lexico.rpe",
            true
        );
    } else if (opcionCaso == 6) {
        string codigoErrSemantico = R"(// Caso 6: Deteccion de Errores Sintacticos y Semanticos
int a = 20;
int a = 40;
int textoEnEntero = "incompatible";
int divCero = a / 0;
if (a) {
    result = variableFantasma + 1;
}
break;
return 10;)";
        ejecutarCompiladorUnificado(
            "CASO 6 (PRUEBA INVALIDA): DETECCION DE ERRORES SINTACTICOS Y SEMANTICOS",
            codigoErrSemantico,
            "ejecutable_err_semantico.rpe",
            true
        );
    }
}

void menuGaleriaCasos() {
    while (true) {
        cout << "\n+------------------------------------------------------------------------------+\n";
        cout << "| GALERIA DE CASOS DE PRUEBA DEL COMPILADOR (FLUJO COMPLETO FASES 1 A 6)       |\n";
        cout << "+------------------------------------------------------------------------------+\n";
        cout << "|  [1] Estructura Condicional (if - else) y comparaciones                      |\n";
        cout << "|  [2] Estructura Ciclica (while) con simulacion de iteraciones en CPU         |\n";
        cout << "|  [3] Estructura Switch - Case - Default con saltos condicionales             |\n";
        cout << "|  [4] Programacion Orientada a Objetos (class, new, llamada a metodo)         |\n";
        cout << "|  [5] Prueba de Errores Lexicos (identificador, decimal, simbolo, cadena)     |\n";
        cout << "|  [6] Prueba de Errores Sintacticos y Semanticos (tipos, alcance, div/0)      |\n";
        cout << "|  [7] Ejecutar TODOS los casos de la galeria en secuencia                     |\n";
        cout << "|  [0] Volver al menu principal                                                |\n";
        cout << "+------------------------------------------------------------------------------+\n";
        cout << "  Seleccione un caso [0-7]: ";

        string entrada;
        if (!getline(cin, entrada)) break;
        if (entrada.empty()) continue;

        int op = -1;
        try { op = stoi(entrada); } catch (...) { op = -1; }

        if (op == 0) break;
        if (op >= 1 && op <= 6) {
            ejecutarCasoGaleria(op);
        } else if (op == 7) {
            for (int c = 1; c <= 6; ++c) {
                ejecutarCasoGaleria(c);
            }
        } else {
            cout << "  [!] Opcion no valida. Intente de nuevo.\n";
        }
    }
}

// ============================================================================
// Entrada de Código Fuente Manual o desde Archivo Externo
// ============================================================================
void compilarDesdeConsolaInteractiva() {
    cout << "\n+------------------------------------------------------------------------------+\n";
    cout << "| INGRESO DE CODIGO FUENTE C++ EN CONSOLA                                      |\n";
    cout << "+------------------------------------------------------------------------------+\n";
    cout << "| Escriba o pegue su codigo C++ linea por linea.                               |\n";
    cout << "| Para terminar y compilar, escriba la palabra FIN en una linea nueva.         |\n";
    cout << "| (Si presiona Enter seguido de FIN sin escribir nada, se usara un ejemplo)    |\n";
    cout << "+------------------------------------------------------------------------------+\n";

    string codigoAcumulado;
    string linea;
    int numLinea = 1;
    while (true) {
        cout << "  " << right << setw(2) << numLinea << " > ";
        if (!getline(cin, linea)) break;
        if (!linea.empty() && linea.back() == '\r') linea.pop_back();
        if (linea == "FIN" || linea == "fin") break;
        codigoAcumulado += linea + "\n";
        numLinea++;
    }

    if (codigoAcumulado.find_first_not_of(" \t\r\n") == string::npos) {
        cout << "  [i] Entrada vacia: cargando fragmento C++ de demostracion rapida...\n";
        codigoAcumulado = R"(int x = 14;
int y = 6;
int suma = x + y;
int result = suma * 3;)";
    }

    ejecutarCompiladorUnificado(
        "COMPILACION DE CODIGO FUENTE INGRESADO DESDE CONSOLA",
        codigoAcumulado,
        "ejecutable_consola.rpe",
        true
    );
}

void compilarDesdeArchivoExterno(const string& rutaPorDefecto = "programa_prueba.txt") {
    cout << "\n+------------------------------------------------------------------------------+\n";
    cout << "| COMPILAR CODIGO FUENTE DESDE ARCHIVO EXTERNO (.cpp / .txt)                   |\n";
    cout << "+------------------------------------------------------------------------------+\n";
    cout << "  Ingrese la ruta del archivo (Enter para usar '" << rutaPorDefecto << "'): ";

    string ruta;
    if (!getline(cin, ruta)) return;
    if (!ruta.empty() && ruta.back() == '\r') ruta.pop_back();
    if (ruta.empty()) {
        ruta = rutaPorDefecto;
    }

    ifstream archivo(ruta);
    if (!archivo.is_open()) {
        cout << "  [X] No se pudo abrir el archivo '" << ruta << "'. Verifique que exista.\n";
        return;
    }

    stringstream buffer;
    buffer << archivo.rdbuf();
    archivo.close();

    ejecutarCompiladorUnificado(
        "COMPILACION DESDE ARCHIVO EXTERNO: " + ruta,
        buffer.str(),
        "ejecutable_archivo.rpe",
        true
    );
}

// ============================================================================
// Función Principal (Menú Visual Limpio: Mostrar Terminal, Limpiar Terminal, Errores)
// ============================================================================
void activarColoresConsola() {
    HANDLE hOut = GetStdHandle(STD_OUTPUT_HANDLE);
    if (hOut != INVALID_HANDLE_VALUE) {
        DWORD dwMode = 0;
        if (GetConsoleMode(hOut, &dwMode)) {
            dwMode |= ENABLE_VIRTUAL_TERMINAL_PROCESSING;
            SetConsoleMode(hOut, dwMode);
        }
    }
}

void imprimirEncabezadoBonito() {
    cout << "\033[1;36m";
    cout << "\n  ╔══════════════════════════════════════════════════════════════════════════════╗\n";
    cout << "  ║            COMPILADOR UNIFICADO C++ — TRADUCTORES DE LENGUAJES               ║\n";
    cout << "  ║                              EQUIPO RIGOPAPU                                 ║\n";
    cout << "  ╠══════════════════════════════════════════════════════════════════════════════╣\n";
    cout << "  ║  \033[0;37mIntegrantes:\033[1;36m                                                                ║\n";
    cout << "  ║   \033[1;32m•\033[0;37m Anguiano Garcia Angel Yahir Guadalupe                                    \033[1;36m║\n";
    cout << "  ║   \033[1;32m•\033[0;37m Figueroa Robles Axel Israel                                              \033[1;36m║\n";
    cout << "  ║   \033[1;32m•\033[0;37m Molina Alvarado Alvaro Moises                                            \033[1;36m║\n";
    cout << "  ║   \033[1;32m•\033[0;37m Torres Martinez Miguel Angel                                             \033[1;36m║\n";
    cout << "  ╚══════════════════════════════════════════════════════════════════════════════╝\033[0m\n";
}

void ejecutarSeccionErrores() {
    cout << "\033[1;31m";
    cout << "\n================================================================================" << endl;
    cout << "  MODULO DE DETECCION Y REPORTE DE ERRORES DEL COMPILADOR C++" << endl;
    cout << "================================================================================\033[0m" << endl;

    // 1. Errores Léxicos
    ejecutarCasoGaleria(5);

    // 2. Errores Sintácticos y Semánticos
    ejecutarCasoGaleria(6);

    // 3. Errores de Código Máquina y Direccionamiento (Prueba 6A y 6B de Actividad 13)
    cout << "\n================================================================================" << endl;
    cout << "  PRUEBA 6A (INVALIDA): ERRORES DE TRADUCCION ISA Y DIRECCIONAMIENTO DE MEMORIA" << endl;
    cout << "================================================================================" << endl;
    vector<InstruccionTAC> casoInvalidoMaquina = {
        {"t1 = a @ b", "Error: Operador '@' no existe en el conjunto de instrucciones de la ALU", false},
        {"t2 = t1 / 0", "Error: Division por cero al mapear instruccion DIV R1, 0", false},
        {"goto L_NO_DECLARADA", "Error: Salto JMP hacia una etiqueta sin direccion en 0x1000+", false},
        {"123invalido = t2", "Error: Simbolo de destino invalido para la Tabla de Simbolos (0x2000+)", false}
    };
    GeneradorCodigoMaquina genInvalido;
    if (!genInvalido.generarDesdeTAC(casoInvalidoMaquina)) {
        genInvalido.imprimirErrores();
    }

    string codigoFuenteInvalido = R"(
        int a = 10;
        int b = "texto_incompatible";
        int c = a / 0;
        result = noDeclarada + 5;
    )";
    probarFlujoCompletoGeneracionCodigo(
        "PRUEBA 6B (INVALIDA): CODIGO FUENTE CON ERRORES QUE IMPIDEN GENERAR EJECUTABLE",
        codigoFuenteInvalido,
        "ejecutable_invalido.rpe"
    );
}

void ejecutarMostrarTerminalCompleta() {
    // 1. Flujo integral completo con todas las fases y tablas (Léxico -> Sintáctico -> Semántico -> TAC -> Optimizador -> Máquina -> CPU)
    ejecutarDemostracionMaestroIntegral();

    // 2. Pruebas válidas de las Actividades 12 y 13 revisadas por el profesor
    cout << "\n================================================================================" << endl;
    cout << "  PRUEBAS DE FASES DE OPTIMIZACION Y GENERACION DE CODIGO MAQUINA (ACT. 12 Y 13)" << endl;
    cout << "================================================================================" << endl;

    vector<InstruccionTAC> casoMapeo = {
        {"t1 = a + b", "Suma a y b en el temporal t1", false},
        {"t2 = t1 * c", "Multiplica t1 por c en el temporal t2", false},
        {"result = t2", "Asigna el resultado final a result", false}
    };
    GeneradorCodigoMaquina genMapeo;
    genMapeo.generarDesdeTAC(casoMapeo, false, {{"a", 4}, {"b", 6}, {"c", 5}});
    genMapeo.imprimirMapeoInstrucciones();

    vector<InstruccionTAC> casoOptMaquina = {
        {"t1 = a + b", "Suma inicial de a y b en t1", false},
        {"t2 = t1 + c", "Suma encadenada de t1 y c en t2", false},
        {"result = t2", "Almacena t2 en result", false}
    };
    GeneradorCodigoMaquina genOptMaquina;
    genOptMaquina.generarDesdeTAC(casoOptMaquina, true, {{"a", 10}, {"b", 20}, {"c", 30}});
    genOptMaquina.imprimirOptimizacionInstrucciones();

    vector<InstruccionTAC> casoDirecciones = {
        {"L1: t1 = a + b", "Etiqueta L1: suma a + b en t1", false},
        {"L2: t2 = t1 * c", "Etiqueta L2: multiplica t1 * c en t2", false},
        {"result = t2", "Guarda el resultado final en result", false}
    };
    GeneradorCodigoMaquina genDirecciones;
    genDirecciones.generarDesdeTAC(casoDirecciones, false, {{"a", 10}, {"b", 20}, {"c", 3}});
    genDirecciones.imprimirAsignacionDireccionesYTablaSimbolos();
    genDirecciones.configurarEntornoYGenerarEjecutable("programa_ejecutable_p4.rpe", {{"a", 10}, {"b", 20}, {"c", 3}});
    genDirecciones.imprimirPreparacionYEjecucion("programa_ejecutable_p4.rpe");

    string codigoFuenteIntegral = R"(
        int a = 12;
        int b = 8;
        int c = 4;

        // Variable sin uso (sera limpiada en fase de optimizacion TAC)
        int basura = 777;

        // Expresion aritmetica combinada
        int suma = a + b;
        int producto = suma * c;

        // Salto con codigo muerto intermedio
        goto L_CALCULO_FINAL;
        a = 999;
        L_CALCULO_FINAL:

        int result = producto - 10;
    )";
    probarFlujoCompletoGeneracionCodigo(
        "PRUEBA 5 (VALIDA): PIPELINE COMPLETO DEL COMPILADOR (FUENTE C++ A EJECUTABLE)",
        codigoFuenteIntegral,
        "ejecutable_integral_p5.rpe"
    );
}

int main(int argc, char* argv[]) {
    SetConsoleOutputCP(CP_UTF8);
    SetConsoleCP(CP_UTF8);
    activarColoresConsola();
    SetConsoleTitleA("Compilador Unificado C++ - Equipo RigoPapu");

    // Soporte de ejecución directa por argumentos CLI
    if (argc > 1) {
        string arg = argv[1];
        if (arg == "--demo" || arg == "--terminal") {
            imprimirEncabezadoBonito();
            ejecutarMostrarTerminalCompleta();
            return 0;
        } else if (arg == "--errores") {
            imprimirEncabezadoBonito();
            ejecutarSeccionErrores();
            return 0;
        } else if (arg == "--todo") {
            imprimirEncabezadoBonito();
            ejecutarMostrarTerminalCompleta();
            ejecutarSeccionErrores();
            return 0;
        }
    }

    imprimirEncabezadoBonito();

    while (true) {
        cout << "\n  \033[1;36m╔══════════════════════════════════════════════════════════════════════════════╗\033[0m\n";
        cout << "  \033[1;36m║\033[1;37m                         PANEL DE CONTROL DE TERMINAL                         \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m╠══════════════════════════════════════════════════════════════════════════════╣\033[0m\n";
        cout << "  \033[1;36m║\033[0m                                                                              \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m    \033[1;32m[ 1 ]  ▶  MOSTRAR TERMINAL\033[0;37m   (Ejecutar compilador completo y tablas)      \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m                                                                              \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m    \033[1;33m[ 2 ]  ✦  LIMPIAR TERMINAL\033[0;37m   (Limpiar pantalla de la consola)             \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m                                                                              \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m    \033[1;31m[ 3 ]  ⚠  ERRORES\033[0;37m            (Mostrar deteccion de errores por fase)      \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m║\033[0m                                                                              \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m╠══════════════════════════════════════════════════════════════════════════════╣\033[0m\n";
        cout << "  \033[1;36m║\033[0m    \033[0;90m[ 0 ]  ✕  Salir\033[0m                                                           \033[1;36m║\033[0m\n";
        cout << "  \033[1;36m╚══════════════════════════════════════════════════════════════════════════════╝\033[0m\n";
        cout << "\n  \033[1;36m❯\033[0m Seleccione una opcion \033[1;37m[1 - 3 / 0]\033[0m: ";

        string entrada;
        if (!getline(cin, entrada)) {
            break;
        }
        if (entrada.empty()) continue;

        int opcion = -1;
        try {
            opcion = stoi(entrada);
        } catch (...) {
            opcion = -1;
        }

        if (opcion == 0) {
            cout << "\n  \033[1;32m[✓] Saliendo del Compilador C++. ¡Exito en su presentacion!\033[0m\n";
            break;
        } else if (opcion == 1) {
            cout << "\033[1;32m";
            ejecutarMostrarTerminalCompleta();
            cout << "\033[0m";
        } else if (opcion == 2) {
            system("cls");
            imprimirEncabezadoBonito();
            cout << "\n  \033[1;33m[✦] Terminal limpiada correctamente.\033[0m\n";
        } else if (opcion == 3) {
            ejecutarSeccionErrores();
        } else {
            cout << "\n  \033[1;31m[!] Opcion no valida. Elija 1 (Mostrar Terminal), 2 (Limpiar Terminal), 3 (Errores) o 0 (Salir).\033[0m\n";
        }
    }

    cout << "\nAnguiano Garcia Angel Yahir Guadalupe, Figueroa Robles Axel Israel, Molina Alvarado Alvaro Moises, Torres Martinez Miguel Angel" << endl;
    return 0;
}
