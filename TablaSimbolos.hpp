// Nombres de integrantes:
// 1. Anguiano Garcia Angel Yahir Guadalupe
// 2. Figueroa Robles Axel Israel
// 3. Molina Alvarado Alvaro Moises
// 4. Torres Martinez Miguel Angel
//Prueba Sincronizacion

#ifndef TABLASIMBOLOS_HPP
#define TABLASIMBOLOS_HPP

#include <iostream>
#include <iomanip>
#include <string>
#include <unordered_map>
#include <unordered_set>
#include <vector>
#include <functional>

enum class TipoDato { INT, FLOAT, CHAR, BOOLEAN, STRING, VOID, OBJETO, DESCONOCIDO };

inline std::string tipoDatoToString(TipoDato tipo) {
    switch (tipo) {
        case TipoDato::INT: return "int";
        case TipoDato::FLOAT: return "float";
        case TipoDato::CHAR: return "char";
        case TipoDato::BOOLEAN: return "boolean";
        case TipoDato::STRING: return "string";
        case TipoDato::VOID: return "void";
        case TipoDato::OBJETO: return "objeto";
        default: return "desconocido";
    }
}

// Nombres de integrantes:
// 1. Anguiano Garcia Angel Yahir Guadalupe
// 2. Figueroa Robles Axel Israel
// 3. Molina Alvarado Alvaro Moises
// 4. Torres Martinez Miguel Angel
struct Simbolo {
    std::string nombre;
    TipoDato tipo;
    std::string alcance;
    int linea;
    int columna;
    std::string claseAsociada;
};

// Nombres de integrantes:
// 1. Anguiano Garcia Angel Yahir Guadalupe
// 2. Figueroa Robles Axel Israel
// 3. Molina Alvarado Alvaro Moises
// 4. Torres Martinez Miguel Angel
struct SimboloFuncion {
    std::string nombre;
    TipoDato tipoRetorno;
    std::vector<TipoDato> tiposParametros;
    int linea;
    int columna;
    std::string etiqueta;
    std::string clasePerteneciente;
};

// Nombres de integrantes:
// 1. Anguiano Garcia Angel Yahir Guadalupe
// 2. Figueroa Robles Axel Israel
// 3. Molina Alvarado Alvaro Moises
// 4. Torres Martinez Miguel Angel
class TablaSimbolos {
private:
    std::vector<std::unordered_map<std::string, Simbolo>> pilaAmbitos;
    std::vector<Simbolo> historialSimbolos;
    std::unordered_map<std::string, SimboloFuncion> tablaFunciones;
    std::unordered_set<std::string> tablaClases;
    std::function<void(const std::string&, int, int)> notificadorError;

    void reportar(const std::string& msg, int linea, int columna) {
        if (notificadorError) {
            notificadorError(msg, linea, columna);
        } else {
            std::cout << "Error Semantico: " << msg << " (Linea " << linea << ", Columna " << columna << ").\n";
        }
    }

public:
    TablaSimbolos() { 
        entrarAmbito(); 
    }

    void configurarNotificadorError(std::function<void(const std::string&, int, int)> callback) {
        notificadorError = callback;
    }

    void reiniciar() {
        pilaAmbitos.clear();
        historialSimbolos.clear();
        tablaFunciones.clear();
        tablaClases.clear();
        entrarAmbito();
    }

    void entrarAmbito() {
        pilaAmbitos.push_back(std::unordered_map<std::string, Simbolo>());
    }

    void salirAmbito() {
        if (pilaAmbitos.size() > 1) {
            pilaAmbitos.pop_back();
        }
    }

    bool insertarClase(const std::string& nombreClase, int linea, int columna) {
        if (tablaClases.count(nombreClase)) {
            reportar("La clase '" + nombreClase + "' ya ha sido declarada previamente.", linea, columna);
            return false;
        }
        tablaClases.insert(nombreClase);
        return true;
    }

    bool existeClase(const std::string& nombreClase) const {
        return tablaClases.count(nombreClase) > 0;
    }

    bool insertarSimbolo(const std::string& nombre, TipoDato tipo, int linea, int columna, const std::string& claseAsociada = "") {
        auto& ambitoActual = pilaAmbitos.back();
        
        if (ambitoActual.find(nombre) != ambitoActual.end()) {
            reportar("El identificador '" + nombre + "' ya ha sido declarado en este ambito.", linea, columna);
            return false;
        }

        std::string alcance = (pilaAmbitos.size() == 1) ? "global" : "local";
        Simbolo nuevoSimbolo = {nombre, tipo, alcance, linea, columna, claseAsociada};
        ambitoActual[nombre] = nuevoSimbolo;
        historialSimbolos.push_back(nuevoSimbolo);
        return true;
    }

    Simbolo* buscarSimbolo(const std::string& nombre, int linea, int columna, bool silencioso = false) {
        for (auto it = pilaAmbitos.rbegin(); it != pilaAmbitos.rend(); ++it) {
            if (it->find(nombre) != it->end()) {
                return &((*it)[nombre]);
            }
        }
        if (!silencioso) {
            reportar("Identificador '" + nombre + "' no declarado.", linea, columna);
        }
        return nullptr;
    }

    bool verificarAsignacion(const std::string& nombreVariable, TipoDato tipoValor, int linea, int columna) {
        Simbolo* sim = buscarSimbolo(nombreVariable, linea, columna);
        if (sim == nullptr) return false;

        if (tipoValor == TipoDato::DESCONOCIDO) return false;
        if (sim->tipo == tipoValor) return true;

        if (sim->tipo == TipoDato::FLOAT && tipoValor == TipoDato::INT) {
            return true; 
        }

        reportar("Tipo de dato incompatible en la asignacion a '" + nombreVariable + 
                 "' (esperado: " + tipoDatoToString(sim->tipo) + 
                 ", recibido: " + tipoDatoToString(tipoValor) + ").", linea, columna);
        return false;
    }

    bool insertarFuncion(const std::string& nombre, TipoDato tipoRetorno, 
                         const std::vector<TipoDato>& params, int linea, int columna,
                         const std::string& etiqueta = "", const std::string& clasePerteneciente = "") {
        if (tablaFunciones.find(nombre) != tablaFunciones.end()) {
            reportar("El metodo '" + nombre + "' ya fue declarado previamente.", linea, columna);
            return false;
        }

        tablaFunciones[nombre] = {nombre, tipoRetorno, params, linea, columna, etiqueta, clasePerteneciente};
        return true;
    }

    SimboloFuncion* buscarFuncion(const std::string& nombre, int linea, int columna) {
        auto it = tablaFunciones.find(nombre);
        if (it != tablaFunciones.end()) {
            return &(it->second);
        }
        reportar("El metodo '" + nombre + "' no ha sido declarado.", linea, columna);
        return nullptr;
    }

    const std::vector<Simbolo>& obtenerHistorialSimbolos() const {
        return historialSimbolos;
    }

    const std::unordered_map<std::string, SimboloFuncion>& obtenerTablaFunciones() const {
        return tablaFunciones;
    }

    const std::unordered_set<std::string>& obtenerTablaClases() const {
        return tablaClases;
    }

    void imprimirTablaSimbolos() const {
        std::cout << "\n+--------------------------------------------------------------------------------------+\n";
        std::cout << "| TABLA DE SIMBOLOS SEMANTICA (VARIABLES, OBJETOS, CLASES Y METODOS)                   |\n";
        std::cout << "+------+----------------------+--------------+------------+-------+-------+------------+\n";
        std::cout << "| No.  | Identificador        | Tipo de Dato | Alcance    | Linea | Col.  | Clase/Ref  |\n";
        std::cout << "+------+----------------------+--------------+------------+-------+-------+------------+\n";

        if (historialSimbolos.empty()) {
            std::cout << "|  --  | (Sin variables)      | --           | --         |   --  |   --  | --         |\n";
        } else {
            int n = 1;
            for (const auto& s : historialSimbolos) {
                std::string claseRef = s.claseAsociada.empty() ? "--" : s.claseAsociada;
                std::cout << "| " << std::right << std::setw(3) << n++ << "  | "
                          << std::left << std::setw(20) << s.nombre << " | "
                          << std::left << std::setw(12) << tipoDatoToString(s.tipo) << " | "
                          << std::left << std::setw(10) << s.alcance << " | "
                          << std::right << std::setw(5) << s.linea << " | "
                          << std::right << std::setw(5) << s.columna << " | "
                          << std::left << std::setw(10) << claseRef << " |\n";
            }
        }
        std::cout << "+------+----------------------+--------------+------------+-------+-------+------------+\n";

        if (!tablaClases.empty() || !tablaFunciones.empty()) {
            std::cout << "| [CLASES Y METODOS REGISTRADOS EN TABLA DE SIMBOLOS]:                                 |\n";
            for (const auto& c : tablaClases) {
                std::string infoClase = "  * Clase declarada : " + c;
                std::cout << "| " << std::left << std::setw(84) << infoClase << " |\n";
            }
            for (const auto& par : tablaFunciones) {
                const auto& f = par.second;
                std::string firma = f.nombre + "(";
                for (size_t i = 0; i < f.tiposParametros.size(); ++i) {
                    if (i > 0) firma += ", ";
                    firma += tipoDatoToString(f.tiposParametros[i]);
                }
                firma += ") -> " + tipoDatoToString(f.tipoRetorno);
                if (!f.etiqueta.empty()) firma += " [Etiqueta: " + f.etiqueta + "]";
                if (!f.clasePerteneciente.empty()) firma += " [Clase: " + f.clasePerteneciente + "]";
                std::string infoMetodo = "  * Metodo declarado: " + firma;
                if (infoMetodo.size() > 84) infoMetodo = infoMetodo.substr(0, 81) + "...";
                std::cout << "| " << std::left << std::setw(84) << infoMetodo << " |\n";
            }
            std::cout << "+--------------------------------------------------------------------------------------+\n";
        }
    }
};

#endif
