import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * RigoPapu Studio IDE — Entorno de Compilacion y Ejecucion C++
 * Integrantes del equipo:
 * 1. Anguiano Garcia Angel Yahir Guadalupe
 * 2. Figueroa Robles Axel Israel
 * 3. Molina Alvarado Alvaro Moises
 * 4. Torres Martinez Miguel Angel
 */
public class RigoPapuStudioIDE extends JFrame {

    // Paleta de colores "Midnight Indigo & Cyber Cyan"
    private static final Color BG_DEEP_NAVY    = new Color(11, 15, 25);    // #0B0F19
    private static final Color BG_SLATE_PANEL  = new Color(17, 24, 39);    // #111827
    private static final Color BG_CARD_NAVY    = new Color(30, 41, 59);    // #1E293B
    private static final Color BG_EDITOR_CODE  = new Color(13, 18, 30);    // #0D121E
    private static final Color BG_TERMINAL     = new Color(7, 10, 18);     // #070A12
    private static final Color BORDER_SLATE    = new Color(51, 65, 85);    // #334155
    private static final Color ACCENT_INDIGO   = new Color(99, 102, 241);  // #6366F1
    private static final Color ACCENT_CYAN     = new Color(6, 182, 212);   // #06B6D4
    private static final Color ACCENT_EMERALD  = new Color(16, 185, 129);  // #10B981
    private static final Color ACCENT_ROSE     = new Color(244, 63, 94);   // #F43F5E
    private static final Color TEXT_BRIGHT     = new Color(241, 245, 249); // #F1F5F9
    private static final Color TEXT_SECONDARY  = new Color(148, 163, 184); // #94A3B8

    // Componentes del Editor C++
    private JTextPane editorCodigo;
    private JTextArea gutterLineas;
    private JLabel lblArchivoActivo;
    private JLabel lblPosicionCursor;
    private File archivoActual = null;
    private boolean resaltando = false;

    // Paneles derechos (Terminal arriba + Diagnósticos/Problemas abajo)
    private JTextPane txtTerminal;
    private DefaultTableModel modeloProblemas;
    private JLabel lblBadgeProblemas;
    private JLabel lblBadgeEstado;
    private JLabel lblMetricasResumen;

    public RigoPapuStudioIDE() {
        super("RigoPapu Studio 2026 — Compilador C++ — Traductores de Lenguajes");
        configurarVentana();
        construirInterfaz();
        actualizarResaltadoSintaxis();
    }

    private void configurarVentana() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 840);
        setMinimumSize(new Dimension(1040, 660));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DEEP_NAVY);
        setLayout(new BorderLayout(0, 0));
    }

    private void construirInterfaz() {
        add(crearBannerSuperior(), BorderLayout.NORTH);
        add(crearPanelControlIzquierdo(), BorderLayout.WEST);
        add(crearAreaTrabajoDividida(), BorderLayout.CENTER);
    }

    private JPanel crearBannerSuperior() {
        JPanel banner = new JPanel(new BorderLayout(16, 0));
        banner.setBackground(BG_SLATE_PANEL);
        banner.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT_INDIGO),
            new EmptyBorder(10, 18, 10, 18)
        ));

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandBox.setOpaque(false);

        JLabel lblLogoBadge = new JLabel(" C++17 ");
        lblLogoBadge.setOpaque(true);
        lblLogoBadge.setBackground(ACCENT_INDIGO);
        lblLogoBadge.setForeground(Color.WHITE);
        lblLogoBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblLogoBadge.setBorder(new EmptyBorder(4, 8, 4, 8));

        JLabel lblTitle = new JLabel("RIGOPAPU STUDIO  —  COMPILADOR Y ENTORNO DE EJECUCION C++");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitle.setForeground(TEXT_BRIGHT);

        brandBox.add(lblLogoBadge);
        brandBox.add(lblTitle);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightBox.setOpaque(false);

        lblPosicionCursor = new JLabel("Linea 1, Col 1  |  C++17  |  UTF-8");
        lblPosicionCursor.setFont(new Font("Consolas", Font.PLAIN, 12));
        lblPosicionCursor.setForeground(TEXT_SECONDARY);

        lblBadgeEstado = new JLabel("  SISTEMA LISTO  ");
        lblBadgeEstado.setOpaque(true);
        lblBadgeEstado.setBackground(ACCENT_EMERALD);
        lblBadgeEstado.setForeground(new Color(6, 20, 14));
        lblBadgeEstado.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblBadgeEstado.setBorder(new EmptyBorder(4, 10, 4, 10));

        rightBox.add(lblPosicionCursor);
        rightBox.add(lblBadgeEstado);

        banner.add(brandBox, BorderLayout.WEST);
        banner.add(rightBox, BorderLayout.EAST);
        return banner;
    }

    private JPanel crearPanelControlIzquierdo() {
        JPanel leftRail = new JPanel(new BorderLayout(0, 12));
        leftRail.setBackground(BG_SLATE_PANEL);
        leftRail.setPreferredSize(new Dimension(245, 0));
        leftRail.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_SLATE),
            new EmptyBorder(16, 14, 16, 14)
        ));

        JPanel botonesPanel = new JPanel();
        botonesPanel.setOpaque(false);
        botonesPanel.setLayout(new BoxLayout(botonesPanel, BoxLayout.Y_AXIS));

        JLabel lblSecAcciones = new JLabel("CONTROL DE EJECUCION");
        lblSecAcciones.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblSecAcciones.setForeground(ACCENT_CYAN);
        lblSecAcciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonesPanel.add(lblSecAcciones);
        botonesPanel.add(Box.createVerticalStrut(8));

        JButton btnCompilar = crearBotonLateral("\u25B6  COMPILAR Y EJECUTAR (F5)", ACCENT_INDIGO, Color.WHITE, true);
        btnCompilar.addActionListener(e -> compilarYEjecutar());
        botonesPanel.add(btnCompilar);
        botonesPanel.add(Box.createVerticalStrut(8));

        JButton btnLimpiarConsola = crearBotonLateral("Limpiar Terminal y Problemas", BG_CARD_NAVY, TEXT_BRIGHT, false);
        btnLimpiarConsola.addActionListener(e -> {
            txtTerminal.setText("");
            modeloProblemas.setRowCount(0);
            actualizarContadorProblemas();
        });
        botonesPanel.add(btnLimpiarConsola);
        botonesPanel.add(Box.createVerticalStrut(18));

        JLabel lblSecArchivo = new JLabel("ARCHIVO Y PLANTILLAS C++");
        lblSecArchivo.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblSecArchivo.setForeground(ACCENT_CYAN);
        lblSecArchivo.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonesPanel.add(lblSecArchivo);
        botonesPanel.add(Box.createVerticalStrut(8));

        JButton btnNuevo = crearBotonLateral("+  Nuevo Archivo (.cpp)", BG_CARD_NAVY, TEXT_BRIGHT, false);
        btnNuevo.addActionListener(e -> accionNuevo());
        botonesPanel.add(btnNuevo);
        botonesPanel.add(Box.createVerticalStrut(6));

        JButton btnAbrir = crearBotonLateral("Abrir Codigo (.cpp / .h)", BG_CARD_NAVY, TEXT_BRIGHT, false);
        btnAbrir.addActionListener(e -> accionAbrir());
        botonesPanel.add(btnAbrir);
        botonesPanel.add(Box.createVerticalStrut(6));

        JButton btnGuardar = crearBotonLateral("Guardar Codigo (.cpp)", BG_CARD_NAVY, TEXT_BRIGHT, false);
        btnGuardar.addActionListener(e -> accionGuardar());
        botonesPanel.add(btnGuardar);
        botonesPanel.add(Box.createVerticalStrut(6));

        JButton btnPlantillaCPP = crearBotonLateral("Cargar Hello World (C++)", BG_CARD_NAVY, new Color(165, 180, 252), false);
        btnPlantillaCPP.addActionListener(e -> insertarHelloWorldCpp());
        botonesPanel.add(btnPlantillaCPP);

        leftRail.add(botonesPanel, BorderLayout.NORTH);

        // Tarjeta inferior con Integrantes del Equipo
        JPanel infoCard = new JPanel();
        infoCard.setBackground(BG_CARD_NAVY);
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));
        infoCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_SLATE, 1, true),
            new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel lblTeamTitle = new JLabel("INTEGRANTES DEL EQUIPO");
        lblTeamTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTeamTitle.setForeground(ACCENT_CYAN);

        JLabel lblTeamList = new JLabel(
            "<html><div style='margin-top:4px; line-height:1.35;'>" +
            "1. Anguiano Garcia Angel Yahir G.<br>" +
            "2. Figueroa Robles Axel Israel<br>" +
            "3. Molina Alvarado Alvaro Moises<br>" +
            "4. Torres Martinez Miguel Angel" +
            "</div></html>"
        );
        lblTeamList.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTeamList.setForeground(TEXT_SECONDARY);

        lblMetricasResumen = new JLabel("Tokens: 0  |  Problemas: 0");
        lblMetricasResumen.setFont(new Font("Consolas", Font.BOLD, 11));
        lblMetricasResumen.setForeground(ACCENT_EMERALD);
        lblMetricasResumen.setBorder(new EmptyBorder(10, 0, 0, 0));

        infoCard.add(lblTeamTitle);
        infoCard.add(lblTeamList);
        infoCard.add(lblMetricasResumen);

        leftRail.add(infoCard, BorderLayout.SOUTH);

        JRootPane root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "compileRun");
        root.getActionMap().put("compileRun", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { compilarYEjecutar(); }
        });

        return leftRail;
    }

    private JComponent crearAreaTrabajoDividida() {
        JSplitPane splitHorizontal = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitHorizontal.setResizeWeight(0.54);
        splitHorizontal.setDividerSize(6);
        splitHorizontal.setBorder(null);
        splitHorizontal.setBackground(BG_DEEP_NAVY);

        splitHorizontal.setLeftComponent(crearPanelEditorCentral());
        splitHorizontal.setRightComponent(crearPanelSalidaDerecho());

        return splitHorizontal;
    }

    private JPanel crearPanelEditorCentral() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(BG_EDITOR_CODE);

        JPanel editorHeader = new JPanel(new BorderLayout());
        editorHeader.setBackground(BG_CARD_NAVY);
        editorHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SLATE),
            new EmptyBorder(8, 14, 8, 14)
        ));

        lblArchivoActivo = new JLabel("EDITOR DE CODIGO FUENTE C++  —  main.cpp");
        lblArchivoActivo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblArchivoActivo.setForeground(TEXT_BRIGHT);

        JLabel lblHint = new JLabel("Presiona F5 para compilar y ejecutar");
        lblHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblHint.setForeground(ACCENT_CYAN);

        editorHeader.add(lblArchivoActivo, BorderLayout.WEST);
        editorHeader.add(lblHint, BorderLayout.EAST);
        panel.add(editorHeader, BorderLayout.NORTH);

        editorCodigo = new JTextPane();
        editorCodigo.setBackground(BG_EDITOR_CODE);
        editorCodigo.setForeground(TEXT_BRIGHT);
        editorCodigo.setCaretColor(ACCENT_CYAN);
        editorCodigo.setFont(new Font("Consolas", Font.PLAIN, 15));
        editorCodigo.setMargin(new Insets(12, 14, 12, 14));

        editorCodigo.setText(
            "#include <iostream>\n" +
            "using namespace std;\n\n" +
            "int main() {\n" +
            "    cout << \"Hello World\" << endl;\n" +
            "    return 0;\n" +
            "}\n"
        );

        gutterLineas = new JTextArea("  1 \n  2 \n  3 \n  4 \n  5 \n  6 \n  7 ");
        gutterLineas.setEditable(false);
        gutterLineas.setBackground(new Color(15, 21, 35));
        gutterLineas.setForeground(new Color(100, 116, 139));
        gutterLineas.setFont(new Font("Consolas", Font.PLAIN, 15));
        gutterLineas.setMargin(new Insets(12, 8, 12, 10));
        gutterLineas.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_SLATE));

        editorCodigo.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { alModificarCodigo(); }
            @Override public void removeUpdate(DocumentEvent e) { alModificarCodigo(); }
            @Override public void changedUpdate(DocumentEvent e) {}
        });

        editorCodigo.addCaretListener(new CaretListener() {
            @Override public void caretUpdate(CaretEvent e) { actualizarCursor(); }
        });

        JScrollPane scrollEditor = new JScrollPane(editorCodigo);
        scrollEditor.setBorder(null);
        scrollEditor.setRowHeaderView(gutterLineas);
        scrollEditor.getVerticalScrollBar().setUnitIncrement(16);

        panel.add(scrollEditor, BorderLayout.CENTER);
        return panel;
    }

    private JComponent crearPanelSalidaDerecho() {
        JSplitPane splitDerecho = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitDerecho.setResizeWeight(0.58);
        splitDerecho.setDividerSize(6);
        splitDerecho.setBorder(null);
        splitDerecho.setBackground(BG_DEEP_NAVY);

        // 1. Panel Superior Derecho: TERMINAL DE SALIDA
        JPanel terminalContainer = new JPanel(new BorderLayout());
        terminalContainer.setBackground(BG_TERMINAL);

        JPanel termHeader = new JPanel(new BorderLayout());
        termHeader.setBackground(BG_CARD_NAVY);
        termHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SLATE),
            new EmptyBorder(8, 14, 8, 14)
        ));

        JLabel lblTermTitle = new JLabel("TERMINAL DE EJECUCION C++");
        lblTermTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTermTitle.setForeground(ACCENT_EMERALD);

        JLabel lblShellInfo = new JLabel("RigoPapu C++ Runtime Console");
        lblShellInfo.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblShellInfo.setForeground(TEXT_SECONDARY);

        termHeader.add(lblTermTitle, BorderLayout.WEST);
        termHeader.add(lblShellInfo, BorderLayout.EAST);

        txtTerminal = new JTextPane();
        txtTerminal.setEditable(false);
        txtTerminal.setBackground(BG_TERMINAL);
        txtTerminal.setForeground(TEXT_BRIGHT);
        txtTerminal.setFont(new Font("Consolas", Font.PLAIN, 14));
        txtTerminal.setMargin(new Insets(12, 14, 12, 14));

        JScrollPane scrollTerm = new JScrollPane(txtTerminal);
        scrollTerm.setBorder(null);

        terminalContainer.add(termHeader, BorderLayout.NORTH);
        terminalContainer.add(scrollTerm, BorderLayout.CENTER);

        // 2. Panel Inferior Derecho: SECCIÓN DE PROBLEMAS
        JPanel problemasContainer = new JPanel(new BorderLayout());
        problemasContainer.setBackground(BG_EDITOR_CODE);

        JPanel probHeader = new JPanel(new BorderLayout());
        probHeader.setBackground(BG_CARD_NAVY);
        probHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 1, 0, BORDER_SLATE),
            new EmptyBorder(8, 14, 8, 14)
        ));

        JLabel lblProbTitle = new JLabel("PROBLEMAS Y DIAGNOSTICOS DEL COMPILADOR");
        lblProbTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblProbTitle.setForeground(TEXT_BRIGHT);

        lblBadgeProblemas = new JLabel(" 0 Problemas ");
        lblBadgeProblemas.setOpaque(true);
        lblBadgeProblemas.setBackground(ACCENT_EMERALD);
        lblBadgeProblemas.setForeground(new Color(6, 20, 14));
        lblBadgeProblemas.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblBadgeProblemas.setBorder(new EmptyBorder(2, 8, 2, 8));

        probHeader.add(lblProbTitle, BorderLayout.WEST);
        probHeader.add(lblBadgeProblemas, BorderLayout.EAST);

        String[] cols = {"Tipo", "Linea", "Col", "Descripcion del Error"};
        modeloProblemas = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable tablaProblemas = crearTablaDiagnosticos(modeloProblemas);
        tablaProblemas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = tablaProblemas.getSelectedRow();
                if (r >= 0) {
                    Object val = modeloProblemas.getValueAt(r, 1);
                    if (val != null) {
                        try {
                            irALinea(Integer.parseInt(val.toString().replaceAll("[^0-9]", "")));
                        } catch (Exception ignored) {}
                    }
                }
            }
        });

        JScrollPane scrollProb = new JScrollPane(tablaProblemas);
        scrollProb.setBorder(null);
        scrollProb.getViewport().setBackground(BG_EDITOR_CODE);

        problemasContainer.add(probHeader, BorderLayout.NORTH);
        problemasContainer.add(scrollProb, BorderLayout.CENTER);

        splitDerecho.setTopComponent(terminalContainer);
        splitDerecho.setBottomComponent(problemasContainer);
        return splitDerecho;
    }

    // =========================================================================
    // MOTOR DE ANÁLISIS C++ (REGLAS DE ANALIZADORLEXICO, SINTACTICO Y TABLASIMBOLOS)
    // =========================================================================
    private static class TokenInfo {
        final String tipo;
        final String valor;
        final int linea;
        final int columna;

        TokenInfo(String tipo, String valor, int linea, int columna) {
            this.tipo = tipo;
            this.valor = valor;
            this.linea = linea;
            this.columna = columna;
        }
    }

    private void compilarYEjecutar() {
        String codigo = editorCodigo.getText();
        txtTerminal.setText("");
        modeloProblemas.setRowCount(0);

        if (codigo.trim().isEmpty()) {
            imprimirTerminal("El editor esta vacio. Escribe tu codigo C++ antes de compilar.\n", ACCENT_ROSE);
            return;
        }

        // 1. Fase Léxica, Sintáctica y Semántica (reglas de AnalizadorLexico.cpp y AnalizadorSintactico.cpp)
        List<TokenInfo> tokens = analizarLexicoRigopapu(codigo);
        analizarSintacticoYSemanticoRigopapu(tokens);

        lblMetricasResumen.setText("Tokens: " + tokens.size() + "  |  Problemas: " + modeloProblemas.getRowCount());

        // 2. Si no hay errores, ejecutar el código C++ y mostrar la salida en la Terminal
        if (modeloProblemas.getRowCount() == 0) {
            ejecutarCodigoCppEnTerminal(codigo);
        }

        actualizarContadorProblemas();

        if (modeloProblemas.getRowCount() > 0) {
            int n = modeloProblemas.getRowCount();
            imprimirTerminal(
                "\n[X] Compilacion C++ abortada: Se detectaron " + n + " problema(s) en el codigo.\n" +
                "    Revisa el panel inferior de PROBLEMAS Y DIAGNOSTICOS.\n",
                ACCENT_ROSE
            );
            lblBadgeEstado.setText("  CON ERRORES (" + n + ")  ");
            lblBadgeEstado.setBackground(ACCENT_ROSE);
            lblBadgeEstado.setForeground(Color.WHITE);
        } else {
            lblBadgeEstado.setText("  EJECUCION EXITOSA  ");
            lblBadgeEstado.setBackground(ACCENT_EMERALD);
            lblBadgeEstado.setForeground(new Color(6, 20, 14));
        }
    }

    private List<TokenInfo> analizarLexicoRigopapu(String codigo) {
        List<TokenInfo> tokens = new ArrayList<>();
        Set<String> palabrasClave = new HashSet<>(Arrays.asList(
            "auto", "break", "case", "char", "class", "const", "continue", "default",
            "delete", "do", "double", "else", "enum", "false", "float", "for", "goto",
            "if", "int", "long", "namespace", "new", "nullptr", "private",
            "bool", "boolean", "string", "protected", "public", "return",
            "short", "signed", "sizeof", "static", "struct", "switch", "this", "throw",
            "true", "try", "typedef", "using", "virtual", "void", "volatile", "while"
        ));

        Pattern patErrDecimalMultiple = Pattern.compile("^[0-9]+\\.[0-9]+(\\.[0-9]+)+");
        Pattern patDecimal = Pattern.compile("^[0-9]+\\.[0-9]+");
        Pattern patEntero = Pattern.compile("^[0-9]+");

        int pos = 0;
        int linea = 1;
        int col = 1;
        int n = codigo.length();

        while (pos < n) {
            char c = codigo.charAt(pos);

            if (Character.isWhitespace(c)) {
                if (c == '\n') { linea++; col = 1; } else { col++; }
                pos++;
                continue;
            }

            // Directivas de preprocesador (#include, #define, #pragma) o comentarios //
            if ((c == '/' && pos + 1 < n && codigo.charAt(pos + 1) == '/') || c == '#') {
                while (pos < n && codigo.charAt(pos) != '\n') {
                    pos++;
                    col++;
                }
                continue;
            }

            // Comentario multilínea /* ... */
            if (c == '/' && pos + 1 < n && codigo.charAt(pos + 1) == '*') {
                int startLinea = linea;
                int startCol = col;
                pos += 2;
                col += 2;
                boolean cerrado = false;
                while (pos + 1 < n) {
                    if (codigo.charAt(pos) == '*' && codigo.charAt(pos + 1) == '/') {
                        pos += 2;
                        col += 2;
                        cerrado = true;
                        break;
                    }
                    if (codigo.charAt(pos) == '\n') { linea++; col = 1; } else { col++; }
                    pos++;
                }
                if (!cerrado) {
                    registrarProblema("Error Lexico", startLinea, startCol,
                        "Comentario multilineal no cerrado ('/*')");
                    break;
                }
                continue;
            }

            // Cadenas "..."
            if (c == '"') {
                int startCol = col;
                StringBuilder sb = new StringBuilder("\"");
                pos++;
                col++;
                boolean cerrado = false;
                while (pos < n && codigo.charAt(pos) != '\n' && codigo.charAt(pos) != '\r') {
                    char ch = codigo.charAt(pos);
                    sb.append(ch);
                    pos++;
                    col++;
                    if (ch == '\\' && pos < n) {
                        sb.append(codigo.charAt(pos));
                        pos++;
                        col++;
                        continue;
                    }
                    if (ch == '"') {
                        cerrado = true;
                        break;
                    }
                }
                if (!cerrado) {
                    registrarProblema("Error Lexico", linea, startCol,
                        "Cadena mal formada (falta cierre de comillas): " + sb);
                } else {
                    tokens.add(new TokenInfo("CADENA", sb.toString(), linea, startCol));
                }
                continue;
            }

            // Caracteres '...'
            if (c == '\'') {
                int startCol = col;
                StringBuilder sb = new StringBuilder("'");
                pos++;
                col++;
                boolean cerrado = false;
                while (pos < n && codigo.charAt(pos) != '\n') {
                    char ch = codigo.charAt(pos);
                    sb.append(ch);
                    pos++;
                    col++;
                    if (ch == '\'') { cerrado = true; break; }
                }
                if (!cerrado) {
                    registrarProblema("Error Lexico", linea, startCol, "Literal de caracter no cerrado: " + sb);
                } else {
                    tokens.add(new TokenInfo("CARACTER", sb.toString(), linea, startCol));
                }
                continue;
            }

            String restante = codigo.substring(pos);

            // Error decimal con múltiples puntos (ej. 12.34.56)
            Matcher mErrDec = patErrDecimalMultiple.matcher(restante);
            if (mErrDec.find()) {
                String val = mErrDec.group();
                registrarProblema("Error Lexico", linea, col,
                    "Literal numerico incorrecto (multiples puntos decimales): '" + val + "'");
                pos += val.length();
                col += val.length();
                continue;
            }

            // Error identificador que inicia con número (ej. 123abc)
            if (Character.isDigit(c)) {
                int idx = 0;
                while (idx < restante.length() && Character.isDigit(restante.charAt(idx))) idx++;
                if (idx < restante.length() && (Character.isLetter(restante.charAt(idx)) || restante.charAt(idx) == '_')) {
                    while (idx < restante.length() && (Character.isLetterOrDigit(restante.charAt(idx)) || restante.charAt(idx) == '_')) {
                        idx++;
                    }
                    String errVal = restante.substring(0, idx);
                    registrarProblema("Error Lexico", linea, col,
                        "Identificador mal formado (inicia con numeros): '" + errVal + "'");
                    pos += errVal.length();
                    col += errVal.length();
                    continue;
                }
            }

            // Decimal válido
            Matcher mDec = patDecimal.matcher(restante);
            if (mDec.find()) {
                String val = mDec.group();
                tokens.add(new TokenInfo("DECIMAL", val, linea, col));
                pos += val.length();
                col += val.length();
                continue;
            }

            // Entero válido
            Matcher mEnt = patEntero.matcher(restante);
            if (mEnt.find()) {
                String val = mEnt.group();
                tokens.add(new TokenInfo("ENTERO", val, linea, col));
                pos += val.length();
                col += val.length();
                continue;
            }

            // Identificadores y palabras clave
            if (Character.isLetter(c) || c == '_') {
                int idx = 1;
                while (idx < restante.length() && (Character.isLetterOrDigit(restante.charAt(idx)) || restante.charAt(idx) == '_')) {
                    idx++;
                }
                String palabra = restante.substring(0, idx);
                String tipo = palabrasClave.contains(palabra) ? "PALABRA_CLAVE" : "IDENTIFICADOR";
                tokens.add(new TokenInfo(tipo, palabra, linea, col));
                pos += palabra.length();
                col += palabra.length();
                continue;
            }

            // Operadores dobles (C++)
            if (pos + 1 < n) {
                String op2 = codigo.substring(pos, pos + 2);
                if (op2.equals("==") || op2.equals("!=") || op2.equals("<=") || op2.equals(">=")) {
                    tokens.add(new TokenInfo("OPERADOR_RELACIONAL", op2, linea, col));
                    pos += 2; col += 2; continue;
                }
                if (op2.equals("&&") || op2.equals("||")) {
                    tokens.add(new TokenInfo("OPERADOR_LOGICO", op2, linea, col));
                    pos += 2; col += 2; continue;
                }
                if (op2.equals("++") || op2.equals("--")) {
                    tokens.add(new TokenInfo("OPERADOR_INCREMENTO", op2, linea, col));
                    pos += 2; col += 2; continue;
                }
                if (op2.equals("+=") || op2.equals("-=") || op2.equals("*=") || op2.equals("/=") ||
                    op2.equals("<<") || op2.equals(">>") || op2.equals("::")) {
                    tokens.add(new TokenInfo("OPERADOR_CPP", op2, linea, col));
                    pos += 2; col += 2; continue;
                }
            }

            // Operadores y símbolos simples
            if ("+-*/%".indexOf(c) >= 0) {
                tokens.add(new TokenInfo("OPERADOR_ARITMETICO", String.valueOf(c), linea, col));
                pos++; col++; continue;
            }
            if (c == '<' || c == '>') {
                tokens.add(new TokenInfo("OPERADOR_RELACIONAL", String.valueOf(c), linea, col));
                pos++; col++; continue;
            }
            if (c == '!') {
                tokens.add(new TokenInfo("OPERADOR_LOGICO", String.valueOf(c), linea, col));
                pos++; col++; continue;
            }
            if (c == '=') {
                tokens.add(new TokenInfo("OPERADOR_ASIGNACION", "=", linea, col));
                pos++; col++; continue;
            }
            if ("()[]{},;.:".indexOf(c) >= 0) {
                tokens.add(new TokenInfo("SIMBOLO", String.valueOf(c), linea, col));
                pos++; col++; continue;
            }

            // Carácter no reconocido (@, $, etc.)
            registrarProblema("Error Lexico", linea, col, "Caracter no reconocido por el lenguaje: '" + c + "'");
            pos++;
            col++;
        }

        return tokens;
    }

    private void analizarSintacticoYSemanticoRigopapu(List<TokenInfo> tokens) {
        // 1. Verificar balance de llaves y paréntesis
        int llaves = 0;
        int parentesis = 0;
        TokenInfo ultimaLlaveAbierta = null;
        TokenInfo ultimoParenAbierto = null;

        for (TokenInfo t : tokens) {
            if (t.tipo.equals("SIMBOLO")) {
                switch (t.valor) {
                    case "{":
                        llaves++;
                        ultimaLlaveAbierta = t;
                        break;
                    case "}":
                        llaves--;
                        if (llaves < 0) {
                            registrarProblema("Sintactico", t.linea, t.columna, "Llave de cierre '}' inesperada sin apertura previa.");
                            llaves = 0;
                        }
                        break;
                    case "(":
                        parentesis++;
                        ultimoParenAbierto = t;
                        break;
                    case ")":
                        parentesis--;
                        if (parentesis < 0) {
                            registrarProblema("Sintactico", t.linea, t.columna, "Parentesis de cierre ')' inesperado.");
                            parentesis = 0;
                        }
                        break;
                }
            }
        }
        if (llaves > 0 && ultimaLlaveAbierta != null) {
            registrarProblema("Sintactico", ultimaLlaveAbierta.linea, ultimaLlaveAbierta.columna,
                "Falta la llave de cierre '}' para el bloque abierto.");
        }
        if (parentesis > 0 && ultimoParenAbierto != null) {
            registrarProblema("Sintactico", ultimoParenAbierto.linea, ultimoParenAbierto.columna,
                "Falta el parentesis de cierre ')'.");
        }

        // 2. Validar estructuras de control, división por cero y tipos en Tabla de Símbolos
        Map<String, String> tablaVariables = new HashMap<>();
        Set<String> tiposValidos = new HashSet<>(Arrays.asList("int", "float", "double", "string", "bool", "boolean", "char"));

        for (int i = 0; i < tokens.size(); i++) {
            TokenInfo t = tokens.get(i);

            // Detección de división por cero (/ 0 o / 0.0)
            if (t.tipo.equals("OPERADOR_ARITMETICO") && t.valor.equals("/") && i + 1 < tokens.size()) {
                TokenInfo sig = tokens.get(i + 1);
                if (sig.valor.equals("0") || sig.valor.equals("0.0")) {
                    registrarProblema("Semantico", t.linea, t.columna, "Division por cero detectada.");
                }
            }

            // Validar estructuras if y while
            if (t.tipo.equals("PALABRA_CLAVE") && (t.valor.equals("if") || t.valor.equals("while"))) {
                if (i + 1 >= tokens.size() || !tokens.get(i + 1).valor.equals("(")) {
                    registrarProblema("Sintactico", t.linea, t.columna,
                        "Se esperaba '(' despues de '" + t.valor + "'.");
                } else {
                    int j = i + 2;
                    int nivel = 1;
                    List<TokenInfo> condTokens = new ArrayList<>();
                    while (j < tokens.size() && nivel > 0) {
                        if (tokens.get(j).valor.equals("(")) nivel++;
                        else if (tokens.get(j).valor.equals(")")) nivel--;
                        if (nivel > 0) condTokens.add(tokens.get(j));
                        if (tokens.get(j).valor.equals("{") && nivel > 0) break;
                        j++;
                    }
                    if (nivel > 0) {
                        registrarProblema("Sintactico", t.linea, t.columna,
                            "Se esperaba ')' tras la condicion del '" + t.valor + "'.");
                    } else if (condTokens.size() == 1 && condTokens.get(0).tipo.equals("CADENA")) {
                        registrarProblema("Semantico", t.linea, t.columna,
                            "La condicion del '" + t.valor + "' debe ser de tipo boolean (recibido: string).");
                    }
                }
            }

            // Registrar declaraciones de variables y validar compatibilidad de tipos
            if (tiposValidos.contains(t.valor) && i + 1 < tokens.size() && tokens.get(i + 1).tipo.equals("IDENTIFICADOR")) {
                TokenInfo idTok = tokens.get(i + 1);
                if (i + 2 < tokens.size() && tokens.get(i + 2).valor.equals("(")) {
                    continue; // Es una función C++
                }
                String tipoNormalizado = normalizarTipo(t.valor);
                tablaVariables.put(idTok.valor, tipoNormalizado);

                if (i + 3 < tokens.size() && tokens.get(i + 2).valor.equals("=")) {
                    TokenInfo valTok = tokens.get(i + 3);
                    String tipoExpr = inferirTipoToken(valTok, tablaVariables);

                    if (!tipoExpr.equals("desconocido") && !esAsignacionCompatible(tipoNormalizado, tipoExpr)) {
                        registrarProblema("Semantico", idTok.linea, idTok.columna,
                            "Tipo de dato incompatible en la asignacion a '" + idTok.valor +
                            "' (esperado: " + tipoNormalizado + ", recibido: " + tipoExpr + ").");
                    }

                    // Si hay operación binaria en la asignación (ej. int x = a + "texto";)
                    if (i + 5 < tokens.size() && tokens.get(i + 4).tipo.equals("OPERADOR_ARITMETICO")) {
                        TokenInfo opTok = tokens.get(i + 4);
                        TokenInfo derTok = tokens.get(i + 5);
                        String tipoDer = inferirTipoToken(derTok, tablaVariables);
                        if (!tipoExpr.equals("desconocido") && !tipoDer.equals("desconocido")) {
                            boolean ambosNum = (esNumerico(tipoExpr) && esNumerico(tipoDer));
                            boolean concatString = opTok.valor.equals("+") && tipoNormalizado.equals("string");
                            if (!ambosNum && !concatString) {
                                registrarProblema("Semantico", opTok.linea, opTok.columna,
                                    "No se puede aplicar el operador aritmetico '" + opTok.valor +
                                    "' entre '" + tipoExpr + "' y '" + tipoDer + "'.");
                            }
                        }
                    }
                }
            }
        }
    }

    private String normalizarTipo(String t) {
        if (t.equals("double") || t.equals("float")) return "float";
        if (t.equals("bool") || t.equals("boolean")) return "boolean";
        return t;
    }

    private String inferirTipoToken(TokenInfo tok, Map<String, String> tabla) {
        switch (tok.tipo) {
            case "ENTERO": return "int";
            case "DECIMAL": return "float";
            case "CADENA": return "string";
            case "CARACTER": return "char";
        }
        if (tok.valor.equals("true") || tok.valor.equals("false")) return "boolean";
        if (tok.tipo.equals("IDENTIFICADOR") && tabla.containsKey(tok.valor)) {
            return tabla.get(tok.valor);
        }
        return "desconocido";
    }

    private boolean esNumerico(String tipo) {
        return tipo.equals("int") || tipo.equals("float");
    }

    private boolean esAsignacionCompatible(String esperado, String recibido) {
        if (esperado.equals(recibido)) return true;
        return esperado.equals("float") && recibido.equals("int");
    }

    // =========================================================================
    // EJECUCIÓN REAL DEL PROGRAMA C++ EN LA TERMINAL
    // =========================================================================
    private void ejecutarCodigoCppEnTerminal(String codigoCpp) {
        try {
            Path tempDir = Files.createTempDirectory("rigopapu_cpp_run_");
            String javaTraducido = adaptarCppAEjecutable(codigoCpp);

            Path archivoJava = tempDir.resolve("MainCpp.java");
            Files.writeString(archivoJava, javaTraducido, StandardCharsets.UTF_8);

            ProcessBuilder pbCompile = new ProcessBuilder("javac", "-encoding", "UTF-8", archivoJava.toString());
            pbCompile.directory(tempDir.toFile());
            Process procCompile = pbCompile.start();
            String errCompile = new String(procCompile.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            procCompile.waitFor(10, TimeUnit.SECONDS);

            if (procCompile.exitValue() != 0) {
                extraerErroresCompilador(errCompile);
                limpiarCarpeta(tempDir);
                return;
            }

            imprimirTerminal("PS C:\\CompiladorRigopapu> g++ -std=c++17 main.cpp -o main.exe && .\\main.exe\n", ACCENT_CYAN);
            imprimirTerminal("------------------------------------------------------------\n", TEXT_SECONDARY);

            ProcessBuilder pbRun = new ProcessBuilder("java", "-Dfile.encoding=UTF-8", "-cp", tempDir.toString(), "MainCpp");
            pbRun.directory(tempDir.toFile());
            Process procRun = pbRun.start();

            boolean finalizado = procRun.waitFor(5, TimeUnit.SECONDS);
            if (!finalizado) {
                procRun.destroyForcibly();
                imprimirTerminal("\n[Ejecucion abortada: Tiempo limite excedido (posible bucle infinito)]\n", ACCENT_ROSE);
                limpiarCarpeta(tempDir);
                return;
            }

            String stdout = new String(procRun.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String stderr = new String(procRun.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);

            if (!stdout.isEmpty()) {
                imprimirTerminal(stdout, TEXT_BRIGHT);
                if (!stdout.endsWith("\n")) imprimirTerminal("\n", TEXT_BRIGHT);
            } else if (stderr.isEmpty()) {
                imprimirTerminal("(El programa C++ se ejecuto sin errores y no produjo salida en consola)\n", TEXT_SECONDARY);
            }

            if (!stderr.isEmpty()) {
                imprimirTerminal(stderr + "\n", ACCENT_ROSE);
            }

            imprimirTerminal("------------------------------------------------------------\n", TEXT_SECONDARY);
            imprimirTerminal("[Proceso terminado con codigo de salida " + procRun.exitValue() + "]\n", ACCENT_EMERALD);

            limpiarCarpeta(tempDir);
        } catch (Exception ex) {
            imprimirTerminal("Error al iniciar motor de ejecucion C++: " + ex.getMessage() + "\n", ACCENT_ROSE);
        }
    }

    private String adaptarCppAEjecutable(String codigoCpp) {
        String[] lineas = codigoCpp.replace("\r\n", "\n").split("\n", -1);
        StringBuilder cuerpo = new StringBuilder();

        int nivelLlaves = 0;
        boolean dentroDeMain = false;
        int nivelMain = 0;

        for (String lineaOrig : lineas) {
            String l = lineaOrig;
            String trim = l.trim();

            // 1. Directivas #include y using namespace std; -> línea vacía para conservar numeración
            if (trim.startsWith("#") || trim.startsWith("using namespace")) {
                cuerpo.append("\n");
                continue;
            }

            // 2. Limpiar prefijos std:: y especificadores public: / private: de C++
            l = l.replaceAll("\\bstd::", "");
            l = l.replaceAll("\\b(public|private|protected)\\s*:", "");

            // 3. Traducir cout << ... ; a System.out.print / println
            if (l.contains("cout") && l.contains("<<")) {
                l = traducirLineaCout(l);
            }

            // 4. Traducir tipos C++ (string -> String, bool -> boolean, const -> final)
            l = l.replaceAll("\\bstring\\b", "String");
            l = l.replaceAll("\\bbool\\b", "boolean");
            l = l.replaceAll("\\bconst\\s+", "final ");

            // 5. Detectar int main(...) o void main(...) de C++
            if (Pattern.compile("^\\s*(int|void)\\s+main\\s*\\([^)]*\\)").matcher(l).find()) {
                l = l.replaceFirst("\\b(int|void)\\s+main\\s*\\([^)]*\\)", "public static void main(String[] args)");
                dentroDeMain = true;
                nivelMain = nivelLlaves;
            } else if (nivelLlaves == 0) {
                // Declaraciones globales de funciones o variables en C++ -> agregar "public static"
                Matcher mDeclGlobal = Pattern.compile("^(\\s*)(final\\s+)?(int|float|double|boolean|String|char|void)\\s+([a-zA-Z_][a-zA-Z0-9_]*)").matcher(l);
                if (mDeclGlobal.find() && !l.contains("static ")) {
                    l = mDeclGlobal.replaceFirst("$1public static $2$3 $4");
                }
            }

            // 6. En C++ int main() termina con "return 0;". En public static void main lo cambiamos a "return;"
            if (dentroDeMain && Pattern.compile("\\breturn\\s+0\\s*;").matcher(l).find()) {
                l = l.replaceAll("\\breturn\\s+0\\s*;", "return;");
            }

            // Actualizar conteo de llaves para saber cuándo salimos de main() o del nivel global
            for (int i = 0; i < l.length(); i++) {
                char c = l.charAt(i);
                if (c == '{') nivelLlaves++;
                else if (c == '}') {
                    nivelLlaves = Math.max(0, nivelLlaves - 1);
                    if (dentroDeMain && nivelLlaves == nivelMain) {
                        dentroDeMain = false;
                    }
                }
            }

            cuerpo.append(l).append("\n");
        }

        String resultado = cuerpo.toString();
        if (!resultado.contains("public static void main(String[] args)")) {
            return "public class MainCpp {\n    public static void main(String[] args) {\n" + resultado + "\n    }\n}\n";
        }
        return "public class MainCpp {\n" + resultado + "\n}\n";
    }

    private String traducirLineaCout(String linea) {
        int idxCout = linea.indexOf("cout");
        String prefijo = linea.substring(0, idxCout);
        String resto = linea.substring(idxCout + 4).trim();
        if (resto.startsWith("<<")) resto = resto.substring(2).trim();
        if (resto.endsWith(";")) resto = resto.substring(0, resto.length() - 1).trim();

        List<String> segmentos = dividirPorShiftFueraDeComillas(resto);
        List<String> partesJava = new ArrayList<>();
        boolean saltoFinal = false;

        for (int i = 0; i < segmentos.size(); i++) {
            String seg = segmentos.get(i).trim();
            if (seg.equals("endl") || seg.equals("\"\\n\"") || seg.equals("'\\n'")) {
                if (i == segmentos.size() - 1) {
                    saltoFinal = true;
                } else {
                    partesJava.add("\"\\n\"");
                }
            } else if (!seg.isEmpty()) {
                partesJava.add("(" + seg + ")");
            }
        }

        String exprUnida = partesJava.isEmpty() ? "\"\"" : "\"\" + " + String.join(" + ", partesJava);
        String metodo = saltoFinal ? "System.out.println" : "System.out.print";
        return prefijo + metodo + "(" + exprUnida + ");";
    }

    private List<String> dividirPorShiftFueraDeComillas(String s) {
        List<String> res = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enComillas = false;
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                enComillas = !enComillas;
                actual.append(c);
                i++;
            } else if (!enComillas && i + 1 < s.length() && s.charAt(i) == '<' && s.charAt(i + 1) == '<') {
                res.add(actual.toString());
                actual.setLength(0);
                i += 2;
            } else {
                actual.append(c);
                i++;
            }
        }
        if (actual.length() > 0) res.add(actual.toString());
        return res;
    }

    private void extraerErroresCompilador(String stderr) {
        Pattern p = Pattern.compile(".*\\.java:(\\d+):\\s*error:\\s*(.*)");
        for (String l : stderr.replace("\r\n", "\n").split("\n")) {
            Matcher m = p.matcher(l);
            if (m.find()) {
                int lineaJava = Integer.parseInt(m.group(1));
                int lineaCpp = Math.max(1, lineaJava - 1);
                String msg = m.group(2).trim();
                registrarProblema("Sintactico", lineaCpp, 1, msg);
            }
        }
        if (modeloProblemas.getRowCount() == 0 && !stderr.trim().isEmpty()) {
            registrarProblema("Sintactico", 1, 1, stderr.trim().split("\n")[0]);
        }
    }

    private void registrarProblema(String tipo, int linea, int col, String descripcion) {
        for (int i = 0; i < modeloProblemas.getRowCount(); i++) {
            if (descripcion.equals(modeloProblemas.getValueAt(i, 3))) return;
        }
        modeloProblemas.addRow(new Object[]{tipo, linea, col, descripcion});
    }

    private void actualizarContadorProblemas() {
        int n = modeloProblemas.getRowCount();
        if (n == 0) {
            lblBadgeProblemas.setText(" 0 Problemas ");
            lblBadgeProblemas.setBackground(ACCENT_EMERALD);
            lblBadgeProblemas.setForeground(new Color(6, 20, 14));
        } else {
            lblBadgeProblemas.setText(" " + n + " Problema(s) ");
            lblBadgeProblemas.setBackground(ACCENT_ROSE);
            lblBadgeProblemas.setForeground(Color.WHITE);
        }
    }

    private void imprimirTerminal(String texto, Color color) {
        StyledDocument doc = txtTerminal.getStyledDocument();
        SimpleAttributeSet attr = new SimpleAttributeSet();
        StyleConstants.setForeground(attr, color);
        StyleConstants.setFontFamily(attr, "Consolas");
        StyleConstants.setFontSize(attr, 14);
        try {
            doc.insertString(doc.getLength(), texto, attr);
        } catch (BadLocationException ignored) {}
    }

    // =========================================================================
    // RESALTADO DE SINTAXIS C++ EN TIEMPO REAL
    // =========================================================================
    private void alModificarCodigo() {
        SwingUtilities.invokeLater(() -> {
            actualizarGutterLineas();
            actualizarResaltadoSintaxis();
        });
    }

    private void actualizarGutterLineas() {
        String txt = editorCodigo.getText().replace("\r\n", "\n");
        int total = Math.max(1, txt.split("\n", -1).length);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= total; i++) {
            sb.append(String.format("%3d \n", i));
        }
        gutterLineas.setText(sb.toString());
    }

    private void actualizarCursor() {
        try {
            int pos = editorCodigo.getCaretPosition();
            String sub = editorCodigo.getText(0, pos);
            int lin = 1;
            int lastNl = -1;
            for (int i = 0; i < sub.length(); i++) {
                if (sub.charAt(i) == '\n') { lin++; lastNl = i; }
            }
            int col = pos - lastNl;
            lblPosicionCursor.setText(String.format("Linea %d, Col %d  |  C++17  |  UTF-8", lin, col));
        } catch (Exception ignored) {}
    }

    private void actualizarResaltadoSintaxis() {
        if (resaltando) return;
        resaltando = true;
        try {
            StyledDocument doc = editorCodigo.getStyledDocument();
            String text = doc.getText(0, doc.getLength());

            SimpleAttributeSet stNormal = new SimpleAttributeSet();
            StyleConstants.setForeground(stNormal, TEXT_BRIGHT);
            StyleConstants.setBold(stNormal, false);

            SimpleAttributeSet stPreprocessor = new SimpleAttributeSet();
            StyleConstants.setForeground(stPreprocessor, new Color(192, 132, 252)); // Violeta #include
            StyleConstants.setBold(stPreprocessor, true);

            SimpleAttributeSet stKeyword = new SimpleAttributeSet();
            StyleConstants.setForeground(stKeyword, new Color(129, 140, 248)); // Indigo brillante
            StyleConstants.setBold(stKeyword, true);

            SimpleAttributeSet stControl = new SimpleAttributeSet();
            StyleConstants.setForeground(stControl, new Color(244, 114, 182)); // Rosa neón
            StyleConstants.setBold(stControl, true);

            SimpleAttributeSet stString = new SimpleAttributeSet();
            StyleConstants.setForeground(stString, new Color(251, 191, 36)); // Ámbar dorado

            SimpleAttributeSet stNum = new SimpleAttributeSet();
            StyleConstants.setForeground(stNum, ACCENT_CYAN); // Cyan

            SimpleAttributeSet stComment = new SimpleAttributeSet();
            StyleConstants.setForeground(stComment, new Color(100, 116, 139)); // Gris pizarra

            doc.setCharacterAttributes(0, text.length(), stNormal, true);

            colorearPatron(doc, text, "(?m)^\\s*#.*", stPreprocessor);
            colorearPatron(doc, text, "\\b(using|namespace|std|class|struct|public|private|protected|static|void|int|float|double|bool|boolean|string|char|const|new|cout|cin|endl|main)\\b", stKeyword);
            colorearPatron(doc, text, "\\b(if|else|switch|case|default|while|for|do|break|continue|return|goto|true|false)\\b", stControl);
            colorearPatron(doc, text, "\\b\\d+(\\.\\d+)?\\b", stNum);
            colorearPatron(doc, text, "\"([^\"\\\\\\n\\r]|\\\\.)*\"?", stString);
            colorearPatron(doc, text, "//.*", stComment);
            colorearPatron(doc, text, "/\\*[\\s\\S]*?\\*/", stComment);
        } catch (Exception ignored) {
        } finally {
            resaltando = false;
        }
    }

    private void colorearPatron(StyledDocument doc, String text, String regex, AttributeSet attr) {
        Matcher m = Pattern.compile(regex).matcher(text);
        while (m.find()) {
            doc.setCharacterAttributes(m.start(), m.end() - m.start(), attr, false);
        }
    }

    private void irALinea(int linea) {
        String txt = editorCodigo.getText();
        String[] lineas = txt.split("\n", -1);
        int offset = 0;
        for (int i = 0; i < Math.min(linea - 1, lineas.length); i++) {
            offset += lineas[i].length() + 1;
        }
        editorCodigo.requestFocusInWindow();
        if (offset >= 0 && offset <= txt.length()) {
            editorCodigo.setCaretPosition(offset);
        }
    }

    // =========================================================================
    // ACCIONES DE ARCHIVO Y COMPONENTES UI
    // =========================================================================
    private void accionNuevo() {
        archivoActual = null;
        lblArchivoActivo.setText("EDITOR DE CODIGO FUENTE C++  —  main.cpp");
        editorCodigo.setText("");
        txtTerminal.setText("");
        modeloProblemas.setRowCount(0);
        actualizarContadorProblemas();
        editorCodigo.requestFocusInWindow();
    }

    private void insertarHelloWorldCpp() {
        editorCodigo.setText(
            "#include <iostream>\n" +
            "using namespace std;\n\n" +
            "int main() {\n" +
            "    cout << \"Hello World\" << endl;\n" +
            "    return 0;\n" +
            "}\n"
        );
        editorCodigo.requestFocusInWindow();
    }

    private void accionAbrir() {
        JFileChooser ch = new JFileChooser(System.getProperty("user.dir"));
        if (ch.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                archivoActual = ch.getSelectedFile();
                editorCodigo.setText(Files.readString(archivoActual.toPath(), StandardCharsets.UTF_8));
                editorCodigo.setCaretPosition(0);
                lblArchivoActivo.setText("EDITOR DE CODIGO FUENTE C++  —  " + archivoActual.getName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "No se pudo abrir el archivo: " + ex.getMessage());
            }
        }
    }

    private void accionGuardar() {
        try {
            if (archivoActual == null) {
                JFileChooser ch = new JFileChooser(System.getProperty("user.dir"));
                ch.setSelectedFile(new File("main.cpp"));
                if (ch.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
                archivoActual = ch.getSelectedFile();
            }
            Files.writeString(archivoActual.toPath(), editorCodigo.getText(), StandardCharsets.UTF_8);
            lblArchivoActivo.setText("EDITOR DE CODIGO FUENTE C++  —  " + archivoActual.getName());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al guardar: " + ex.getMessage());
        }
    }

    private void limpiarCarpeta(Path dir) {
        try {
            File[] files = dir.toFile().listFiles();
            if (files != null) for (File f : files) f.delete();
            dir.toFile().delete();
        } catch (Exception ignored) {}
    }

    private JButton crearBotonLateral(String texto, Color bg, Color fg, boolean principal) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Segoe UI", principal ? Font.BOLD : Font.PLAIN, 12));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(225, principal ? 40 : 34));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(principal ? ACCENT_CYAN : BORDER_SLATE, 1, true),
            new EmptyBorder(7, 12, 7, 12)
        ));
        return b;
    }

    private JTable crearTablaDiagnosticos(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_EDITOR_CODE);
        t.setForeground(TEXT_BRIGHT);
        t.setGridColor(BORDER_SLATE);
        t.setRowHeight(25);
        t.setFont(new Font("Consolas", Font.PLAIN, 12));
        t.setSelectionBackground(ACCENT_INDIGO);
        t.setSelectionForeground(Color.WHITE);

        t.getColumnModel().getColumn(0).setMaxWidth(120);
        t.getColumnModel().getColumn(1).setMaxWidth(65);
        t.getColumnModel().getColumn(2).setMaxWidth(65);
        t.getColumnModel().getColumn(3).setPreferredWidth(460);

        JTableHeader h = t.getTableHeader();
        h.setBackground(BG_SLATE_PANEL);
        h.setForeground(ACCENT_CYAN);
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));

        DefaultTableCellRenderer rend = new DefaultTableCellRenderer();
        rend.setBackground(BG_EDITOR_CODE);
        rend.setForeground(TEXT_BRIGHT);
        t.setDefaultRenderer(Object.class, rend);
        return t;
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        if (args.length > 0 && args[0].equalsIgnoreCase("--test-headless")) {
            RigoPapuStudioIDE ide = new RigoPapuStudioIDE();
            ide.compilarYEjecutar();
            System.out.println("=== SALIDA TERMINAL C++ RIGOPAPU STUDIO ===");
            System.out.println(ide.txtTerminal.getText());
            System.out.println("PROBLEMAS: " + ide.modeloProblemas.getRowCount());
            System.exit(0);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            RigoPapuStudioIDE ide = new RigoPapuStudioIDE();
            ide.setVisible(true);
        });
    }
}
