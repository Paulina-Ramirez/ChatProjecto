package Cliente;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.net.*;
import java.io.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.HTMLDocument;

public class ChatClient extends JFrame {
    
    private static final int PUERTO_TCP = 9999;
    private static final int PUERTO_UDP = 9998;
    
    private Socket socketTCP;
    private PrintWriter salidaTCP;
    private BufferedReader entradaTCP;
    private DatagramSocket socketUDP;
    private InetAddress servidorIP;
    private String nombreUsuario;
    private boolean temaOscuro = false;
    private boolean hayNotificacionGrupos = false;
    private boolean cargandoDatos = false;
    private String ultimoChatSeleccionado = null;
    private volatile boolean cambiandoChat = false;
    private volatile boolean renderizandoChat = false;
    
    // Chats separados
    private String chatPrivadoActual = null;
    private String grupoActual = null;
    
    // Componentes principales
    private DefaultListModel<ChatItem> modeloChats;
    private DefaultListModel<ChatItem> modeloGrupos;
    private JList<ChatItem> listaChats;
    private JList<ChatItem> listaGrupos;
    private JTabbedPane tabsChats;
    private JTextPane areaChat;
    private JTextField campoMensaje;
    private JLabel chatHeaderLabel;
    private JLabel chatStatusLabel;
    private JLabel estadoLabel;
    private JPanel topBar;
    private JPanel bottomPanel;
    private JPanel tiposPanel;
    private JPanel inputPanel;
    private JPanel headerPanel;
    private JPanel btnGroupPanel;
    private JButton btnCrearGrupo;
    
    // Componentes de selección
    private JButton btnBroadcast, btnUnicast, btnMulticast, btnAnycast;
    private JButton btnTCP, btnUDP;
    private String tipoSeleccionado = "broadcast";
    private boolean usarTCP = true;
    
    // Datos - Usando ConcurrentHashMap para thread-safety
    private final ConcurrentHashMap<String, java.util.List<MensajeData>> mensajesPorChat = new ConcurrentHashMap<>();
    private java.util.List<String> listaUsuarios;
    private java.util.List<String> listaGruposNombres;
    private java.util.Map<String, Integer> notificacionesChats;
    private java.util.Map<String, Integer> notificacionesGrupos;
    
    // ========== COLOR UNIFICADO AZUL MARINO ==========
    private final Color AZUL_MARINO = new Color(44, 82, 130);
    private final Color AZUL_MARINO_CLARO = new Color(64, 102, 150);
    private final Color AZUL_MARINO_OSCURO = new Color(30, 60, 100);
    private final Color AZUL_FUERTE = new Color(25, 118, 210);
    private final Color AZUL_HOVER = new Color(98, 128, 190);
    
    // ========== PALETA DE COLORES MODO CLARO ==========
    private final Color LIGHT_BG_MAIN = new Color(248, 246, 242);
    private final Color LIGHT_BG_SIDEBAR = new Color(255, 253, 250);
    private final Color LIGHT_BG_CHAT = new Color(245, 242, 238);
    private final Color LIGHT_BG_INPUT = new Color(255, 255, 255);
    private final Color LIGHT_BORDER = new Color(180, 175, 168);
    private final Color LIGHT_BORDER_DARK = new Color(160, 155, 148);
    private final Color LIGHT_TEXT = new Color(28, 28, 30);
    private final Color LIGHT_TEXT_SEC = new Color(100, 95, 90);
    private final Color LIGHT_HOVER = new Color(240, 235, 228);
    private final Color LIGHT_BUBBLE_MINE = new Color(225, 235, 220);
    private final Color LIGHT_BUBBLE_OTHER = new Color(255, 255, 255);
    private final Color LIGHT_TAB_BG = new Color(248, 246, 242);
    private final Color LIGHT_TAB_SELECTED_BG = new Color(44, 82, 130);
    private final Color LIGHT_TAB_FG = new Color(28, 28, 30);
    private final Color LIGHT_TAB_SELECTED_FG = Color.BLACK;
    
    // Colores FUERTES para etiquetas - modo claro
    private final Color LIGHT_BROADCAST = new Color(33, 150, 243);
    private final Color LIGHT_UNICAST = new Color(156, 39, 176);
    private final Color LIGHT_MULTICAST = new Color(255, 87, 34);
    private final Color LIGHT_ANYCAST = new Color(233, 30, 99);
    private final Color LIGHT_TCP = new Color(0, 166, 81);
    private final Color LIGHT_UDP = new Color(255, 152, 0);
    
    // ========== PALETA DE COLORES MODO OSCURO ==========
    private final Color DARK_BG_MAIN = new Color(18, 22, 30);
    private final Color DARK_BG_SIDEBAR = new Color(24, 28, 38);
    private final Color DARK_BG_CHAT = new Color(20, 24, 32);
    private final Color DARK_BG_INPUT = new Color(30, 35, 45);
    private final Color DARK_BORDER = new Color(50, 55, 68);
    private final Color DARK_BORDER_DARK = new Color(45, 50, 62);
    private final Color DARK_TEXT = new Color(235, 238, 245);
    private final Color DARK_TEXT_SEC = new Color(170, 178, 195);
    private final Color DARK_HOVER = new Color(32, 38, 50);
    private final Color DARK_BUBBLE_MINE = new Color(45, 65, 95);
    private final Color DARK_BUBBLE_OTHER = new Color(35, 42, 55);
    private final Color DARK_TAB_BG = AZUL_MARINO_OSCURO;
    private final Color DARK_TAB_SELECTED_BG = AZUL_FUERTE;
    private final Color DARK_TAB_FG = new Color(200, 210, 230);
    private final Color DARK_TAB_SELECTED_FG = Color.BLACK;
    
    private final Color DARK_BROADCAST = new Color(100, 181, 246);
    private final Color DARK_UNICAST = new Color(206, 147, 216);
    private final Color DARK_MULTICAST = new Color(255, 138, 101);
    private final Color DARK_ANYCAST = new Color(240, 98, 146);
    private final Color DARK_TCP = new Color(46, 204, 113);
    private final Color DARK_UDP = new Color(255, 193, 77);
    
    private Color bgMain, bgSidebar, bgChat, bgInput, border, borderDark, textPrimary, textSecondary, hoverBg, bubbleMine, bubbleOther;
    private Color tabBg, tabSelectedBg, tabFg, tabSelectedFg;
    private Color azulPrincipal;
    private Color broadcastColor, unicastColor, multicastColor, anycastColor, tcpColor, udpColor;
    private JButton temaToggle;
    private JLabel userLabel;
    
    public ChatClient() {
        setTitle("Chat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 800);
        setLocationRelativeTo(null);
        
        listaUsuarios = new ArrayList<>();
        listaGruposNombres = new ArrayList<>();
        notificacionesChats = new HashMap<>();
        notificacionesGrupos = new HashMap<>();
        
        if (!mostrarVentanaConexion()) System.exit(0);
        
        setTitle("Chat · " + nombreUsuario);
        aplicarTema();
        crearInterfaz();
        conectarAlServidor();
    }
    
    private void aplicarTema() {
        if (temaOscuro) {
            bgMain = DARK_BG_MAIN;
            bgSidebar = DARK_BG_SIDEBAR;
            bgChat = DARK_BG_CHAT;
            bgInput = DARK_BG_INPUT;
            border = DARK_BORDER;
            borderDark = DARK_BORDER_DARK;
            textPrimary = DARK_TEXT;
            textSecondary = DARK_TEXT_SEC;
            hoverBg = DARK_HOVER;
            bubbleMine = DARK_BUBBLE_MINE;
            bubbleOther = DARK_BUBBLE_OTHER;
            tabBg = DARK_TAB_BG;
            tabSelectedBg = DARK_TAB_SELECTED_BG;
            tabFg = DARK_TAB_FG;
            tabSelectedFg = DARK_TAB_SELECTED_FG;
            azulPrincipal = AZUL_MARINO_CLARO;
            broadcastColor = DARK_BROADCAST;
            unicastColor = DARK_UNICAST;
            multicastColor = DARK_MULTICAST;
            anycastColor = DARK_ANYCAST;
            tcpColor = DARK_TCP;
            udpColor = DARK_UDP;
        } else {
            bgMain = LIGHT_BG_MAIN;
            bgSidebar = LIGHT_BG_SIDEBAR;
            bgChat = LIGHT_BG_CHAT;
            bgInput = LIGHT_BG_INPUT;
            border = LIGHT_BORDER;
            borderDark = LIGHT_BORDER_DARK;
            textPrimary = LIGHT_TEXT;
            textSecondary = LIGHT_TEXT_SEC;
            hoverBg = LIGHT_HOVER;
            bubbleMine = LIGHT_BUBBLE_MINE;
            bubbleOther = LIGHT_BUBBLE_OTHER;
            tabBg = LIGHT_TAB_BG;
            tabSelectedBg = LIGHT_TAB_SELECTED_BG;
            tabFg = LIGHT_TAB_FG;
            tabSelectedFg = LIGHT_TAB_SELECTED_FG;
            azulPrincipal = AZUL_MARINO;
            broadcastColor = LIGHT_BROADCAST;
            unicastColor = LIGHT_UNICAST;
            multicastColor = LIGHT_MULTICAST;
            anycastColor = LIGHT_ANYCAST;
            tcpColor = LIGHT_TCP;
            udpColor = LIGHT_UDP;
        }
    }
    
    private void agregarHoverBoton(JButton boton, Color colorNormal, Color colorHover) {
        boton.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                boton.setBackground(colorHover);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                boton.setBackground(colorNormal);
            }
        });
    }
    
    private void actualizarIndicadorGrupos() {
        SwingUtilities.invokeLater(() -> {
            if (hayNotificacionGrupos) {
                tabsChats.setTitleAt(1, "Grupos •");
            } else {
                tabsChats.setTitleAt(1, "Grupos");
            }
        });
    }
    
    private String obtenerChatActivo() {
        int tab = tabsChats.getSelectedIndex();
        // Usuarios (tab 0)
        if (tab == 0) {
            return chatPrivadoActual;
        }
        // Grupos (tab 1)
        return grupoActual;
    }
    
    private boolean mostrarVentanaConexion() {
        JDialog dialog = new JDialog(this, "Chat", true);
        dialog.setSize(500, 500);
        dialog.setLocationRelativeTo(null);
        dialog.getContentPane().setBackground(new Color(236, 240, 248));
        dialog.setUndecorated(true);
        dialog.setShape(new RoundRectangle2D.Double(0, 0, dialog.getWidth(), dialog.getHeight(), 25, 25));
        
        // Panel principal con GridBagLayout
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(new Color(248, 250, 255));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(35, 30, 35, 30));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        
        // Título
        JLabel titulo = new JLabel("chat");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 36));
        titulo.setForeground(new Color(65, 72, 110));
        titulo.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.insets = new Insets(0, 0, 25, 0);
        mainPanel.add(titulo, gbc);
        
        // Campo IP
        JLabel ipLabel = new JLabel("servidor");
        ipLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        ipLabel.setForeground(new Color(110, 115, 140));
        gbc.insets = new Insets(0, 0, 6, 0);
        mainPanel.add(ipLabel, gbc);
        
        JTextField campoIP = new JTextField("127.0.0.1");
        campoIP.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        campoIP.setBackground(Color.WHITE);
        campoIP.setForeground(new Color(50, 55, 75));
        campoIP.setCaretColor(new Color(110, 120, 170));
        campoIP.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 190, 210), 1),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        campoIP.setPreferredSize(new Dimension(380, 48));
        campoIP.setMaximumSize(new Dimension(380, 48));
        gbc.insets = new Insets(0, 0, 18, 0);
        mainPanel.add(campoIP, gbc);
        
        // Campo nombre
        JLabel nombreLabel = new JLabel("usuario");
        nombreLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        nombreLabel.setForeground(new Color(110, 115, 140));
        gbc.insets = new Insets(0, 0, 6, 0);
        mainPanel.add(nombreLabel, gbc);
        
        JTextField campoNombre = new JTextField();
        campoNombre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        campoNombre.setBackground(Color.WHITE);
        campoNombre.setForeground(new Color(50, 55, 75));
        campoNombre.setCaretColor(new Color(110, 120, 170));
        campoNombre.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 190, 210), 1),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        campoNombre.setPreferredSize(new Dimension(380, 48));
        campoNombre.setMaximumSize(new Dimension(380, 48));
        gbc.insets = new Insets(0, 0, 28, 0);
        mainPanel.add(campoNombre, gbc);
        
        // Botón Conectar
        JButton btnConectar = new JButton("conectar");
        btnConectar.setFocusPainted(false);
        btnConectar.setBorderPainted(false);
        btnConectar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnConectar.setBackground(new Color(110, 130, 200));
        btnConectar.setForeground(Color.WHITE);
        btnConectar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnConectar.setBorder(BorderFactory.createLineBorder(new Color(90, 110, 175), 1));
        agregarHoverBoton(btnConectar, new Color(110, 130, 200), new Color(130, 150, 215));
        btnConectar.setPreferredSize(new Dimension(380, 48));
        btnConectar.setMaximumSize(new Dimension(380, 48));
        btnConectar.addActionListener(e -> {
            String ip = campoIP.getText().trim();
            String nombre = campoNombre.getText().trim();
            if (nombre.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "ingresa tu nombre 🩷");
                return;
            }
            try {
                servidorIP = InetAddress.getByName(ip);
                nombreUsuario = nombre;
                dialog.dispose();
            } catch(Exception ex) {
                JOptionPane.showMessageDialog(dialog, "ip inválida 🫢");
            }
        });
        gbc.insets = new Insets(0, 0, 14, 0);
        mainPanel.add(btnConectar, gbc);
        
        // Botón Salir
        JButton btnSalir = new JButton("salir");
        btnSalir.setFocusPainted(false);
        btnSalir.setBorderPainted(false);
        btnSalir.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSalir.setBackground(new Color(220, 225, 240));
        btnSalir.setForeground(new Color(80, 85, 110));
        btnSalir.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnSalir.setBorder(BorderFactory.createLineBorder(new Color(190, 200, 220), 1));
        agregarHoverBoton(btnSalir, new Color(220, 225, 240), new Color(200, 208, 230));
        btnSalir.setPreferredSize(new Dimension(380, 44));
        btnSalir.setMaximumSize(new Dimension(380, 44));
        btnSalir.addActionListener(e -> {
            System.exit(0);
        });
        gbc.insets = new Insets(0, 0, 0, 0);
        mainPanel.add(btnSalir, gbc);
        
        // Wrapper tipo tarjeta suave
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(new Color(236, 240, 248));
        
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(new Color(248, 250, 255));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 210, 230), 1),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        card.add(mainPanel);
        wrapper.add(card);
        dialog.add(wrapper);
        
        dialog.setVisible(true);
        return true;
    }
    
    private void crearInterfaz() {
        setLayout(new BorderLayout());
        
        // Barra superior
        topBar = new JPanel(new BorderLayout());
        topBar.setBackground(bgMain);
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, borderDark));
        topBar.setPreferredSize(new Dimension(0, 60));
        
        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        leftTop.setOpaque(false);
        
        userLabel = new JLabel("● " + nombreUsuario);
        userLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        userLabel.setForeground(temaOscuro ? Color.WHITE : textPrimary);
        leftTop.add(userLabel);
        
        estadoLabel = new JLabel("conectado");
        estadoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        estadoLabel.setForeground(new Color(130, 145, 210));
        leftTop.add(estadoLabel);
        
        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        rightTop.setOpaque(false);
        
        temaToggle = new JButton(temaOscuro ? "Modo Claro" : "Modo Oscuro");
        actualizarBotonTema();
        temaToggle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        temaToggle.setFocusPainted(false);
        temaToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        temaToggle.addActionListener(e -> {
            temaOscuro = !temaOscuro;
            temaToggle.setText(temaOscuro ? "Modo Claro" : "Modo Oscuro");
            actualizarBotonTema();
            aplicarTema();
            actualizarTema();
            userLabel.setForeground(temaOscuro ? Color.WHITE : textPrimary);
            if (btnCrearGrupo != null) {
                if (temaOscuro) {
                    btnCrearGrupo.setBackground(new Color(44, 62, 90));
                } else {
                    btnCrearGrupo.setBackground(azulPrincipal);
                }
            }
        });
        
        rightTop.add(temaToggle);
        topBar.add(leftTop, BorderLayout.WEST);
        topBar.add(rightTop, BorderLayout.EAST);
        
        // Panel dividido
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.32);
        split.setBorder(null);
        
        // Sidebar
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(bgSidebar);
        
        tabsChats = new JTabbedPane();
        tabsChats.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        tabsChats.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
            }
            
            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
            }
        });
        
        // Panel de Chats
        JPanel chatsPanel = new JPanel(new BorderLayout());
        chatsPanel.setBackground(bgSidebar);
        
        modeloChats = new DefaultListModel<>();
        listaChats = new JList<>(modeloChats);
        listaChats.setCellRenderer(new ChatItemRenderer());
        listaChats.setBackground(bgSidebar);
        listaChats.setBorder(null);
        listaChats.setFixedCellHeight(70);
        listaChats.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !cargandoDatos && tabsChats.getSelectedIndex() == 0) {
                SwingUtilities.invokeLater(() -> {
                    cambiandoChat = true;
                    ChatItem sel = listaChats.getSelectedValue();
                    if (sel != null && !sel.esGrupo && (ultimoChatSeleccionado == null || !sel.nombre.equals(ultimoChatSeleccionado))) {
                        ultimoChatSeleccionado = sel.nombre;
                        notificacionesChats.remove(sel.nombre);
                        sel.noLeidos = 0;
                        chatPrivadoActual = sel.nombre;
                        modeloChats.set(listaChats.getSelectedIndex(), sel);
                        abrirChat(sel);
                    }
                    cambiandoChat = false;
                });
            }
        });
        
        JScrollPane scrollChats = new JScrollPane(listaChats);
        scrollChats.setBorder(null);
        scrollChats.getViewport().setBackground(bgSidebar);
        chatsPanel.add(scrollChats, BorderLayout.CENTER);
        
        // Panel de Grupos
        JPanel gruposPanel = new JPanel(new BorderLayout());
        gruposPanel.setBackground(bgSidebar);
        
        modeloGrupos = new DefaultListModel<>();
        listaGrupos = new JList<>(modeloGrupos);
        listaGrupos.setCellRenderer(new ChatItemRenderer());
        listaGrupos.setBackground(bgSidebar);
        listaGrupos.setBorder(null);
        listaGrupos.setFixedCellHeight(70);
        listaGrupos.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !cargandoDatos && tabsChats.getSelectedIndex() == 1) {
                SwingUtilities.invokeLater(() -> {
                    cambiandoChat = true;
                    ChatItem sel = listaGrupos.getSelectedValue();
                    if (sel != null && sel.esGrupo && (ultimoChatSeleccionado == null || !sel.nombre.equals(ultimoChatSeleccionado))) {
                        ultimoChatSeleccionado = sel.nombre;
                        notificacionesGrupos.remove(sel.nombre);
                        sel.noLeidos = 0;
                        grupoActual = sel.nombre;
                        modeloGrupos.set(listaGrupos.getSelectedIndex(), sel);
                        hayNotificacionGrupos = false;
                        actualizarIndicadorGrupos();
                        abrirChat(sel);
                    }
                    cambiandoChat = false;
                });
            }
        });
        
        JScrollPane scrollGrupos = new JScrollPane(listaGrupos);
        scrollGrupos.setBorder(null);
        scrollGrupos.getViewport().setBackground(bgSidebar);
        gruposPanel.add(scrollGrupos, BorderLayout.CENTER);
        
        // Botón crear grupo
        btnGroupPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 12));
        btnGroupPanel.setBackground(bgSidebar);
        btnGroupPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, borderDark));
        
        btnCrearGrupo = new JButton("+ nuevo grupo");
        if (temaOscuro) {
            btnCrearGrupo.setBackground(new Color(44, 62, 90));
        } else {
            btnCrearGrupo.setBackground(azulPrincipal);
        }
        btnCrearGrupo.setForeground(Color.WHITE);
        btnCrearGrupo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCrearGrupo.setFocusPainted(false);
        btnCrearGrupo.setBorderPainted(false);
        btnCrearGrupo.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btnCrearGrupo.setPreferredSize(new Dimension(130, 32));
        btnCrearGrupo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        agregarHoverBoton(btnCrearGrupo, temaOscuro ? new Color(44, 62, 90) : azulPrincipal, AZUL_HOVER);
        btnCrearGrupo.addActionListener(e -> mostrarDialogoCrearGrupo());
        btnGroupPanel.add(btnCrearGrupo);
        
        gruposPanel.add(btnGroupPanel, BorderLayout.SOUTH);
        
        tabsChats.addTab("chats", chatsPanel);
        tabsChats.addTab("grupos", gruposPanel);
        
        tabsChats.addChangeListener(e -> {
            int selected = tabsChats.getSelectedIndex();
            
            // Limpiar selección opuesta para evitar conflictos
            if (selected == 0) {
                listaGrupos.clearSelection();
            } else {
                listaChats.clearSelection();
            }
            
            if (selected == 1) {
                hayNotificacionGrupos = false;
                actualizarIndicadorGrupos();
            }
            
            // Recargar el chat activo al cambiar de pestaña
            SwingUtilities.invokeLater(() -> {
                String chatActivo = obtenerChatActivo();
                if (chatActivo != null) {
                    actualizarAreaChat();
                } else {
                    mostrarBienvenida();
                }
            });
        });
        
        tabsChats.setBackgroundAt(0, tabBg);
        tabsChats.setBackgroundAt(1, tabBg);
        tabsChats.setForegroundAt(0, tabFg);
        tabsChats.setForegroundAt(1, tabFg);
        
        tabsChats.addChangeListener(e -> {
            int selectedIndex = tabsChats.getSelectedIndex();
            for (int i = 0; i < tabsChats.getTabCount(); i++) {
                if (i == selectedIndex) {
                    tabsChats.setForegroundAt(i, tabSelectedFg);
                    tabsChats.setBackgroundAt(i, tabSelectedBg);
                } else {
                    tabsChats.setForegroundAt(i, tabFg);
                    tabsChats.setBackgroundAt(i, tabBg);
                }
            }
        });
        
        leftPanel.add(tabsChats, BorderLayout.CENTER);
        
        // Área de chat
        JPanel rightPanelChat = new JPanel(new BorderLayout());
        rightPanelChat.setBackground(bgChat);
        
        // Header
        headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(bgMain);
        headerPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, borderDark));
        headerPanel.setPreferredSize(new Dimension(0, 70));
        
        JPanel headerInfo = new JPanel(new BorderLayout());
        headerInfo.setOpaque(false);
        headerInfo.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 0));
        
        chatHeaderLabel = new JLabel("chat");
        chatHeaderLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        chatHeaderLabel.setForeground(textPrimary);
        headerInfo.add(chatHeaderLabel, BorderLayout.NORTH);
        
        chatStatusLabel = new JLabel("selecciona un chat");
        chatStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chatStatusLabel.setForeground(textSecondary);
        headerInfo.add(chatStatusLabel, BorderLayout.SOUTH);
        
        headerPanel.add(headerInfo, BorderLayout.WEST);
        
        rightPanelChat.add(headerPanel, BorderLayout.NORTH);
        
        areaChat = new JTextPane();
        areaChat.setEditable(false);
        areaChat.setBackground(bgChat);
        areaChat.setContentType("text/html");
        areaChat.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);
        
        JScrollPane scrollChat = new JScrollPane(areaChat);
        scrollChat.setBorder(null);
        scrollChat.getViewport().setBackground(bgChat);
        rightPanelChat.add(scrollChat, BorderLayout.CENTER);
        
        // Panel inferior
        bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(bgMain);
        
        // Tipos de mensaje
        tiposPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        tiposPanel.setBackground(bgMain);
        tiposPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, borderDark));
        
        btnBroadcast = crearBotonTipo("🌐", "broadcast", broadcastColor);
        btnUnicast = crearBotonTipo("👤", "unicast", unicastColor);
        btnMulticast = crearBotonTipo("👥", "multicast", multicastColor);
        btnAnycast = crearBotonTipo("🎲", "anycast", anycastColor);
        
        btnBroadcast.addActionListener(e -> { tipoSeleccionado = "broadcast"; actualizarSeleccion(); });
        btnUnicast.addActionListener(e -> { tipoSeleccionado = "unicast"; actualizarSeleccion(); });
        btnMulticast.addActionListener(e -> { tipoSeleccionado = "multicast"; actualizarSeleccion(); });
        btnAnycast.addActionListener(e -> { tipoSeleccionado = "anycast"; actualizarSeleccion(); });
        
        tiposPanel.add(btnBroadcast);
        tiposPanel.add(btnUnicast);
        tiposPanel.add(btnMulticast);
        tiposPanel.add(btnAnycast);
        
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 32));
        sep.setForeground(borderDark);
        tiposPanel.add(sep);
        
        JLabel protoLabel = new JLabel("🔌");
        protoLabel.setForeground(textSecondary);
        protoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tiposPanel.add(protoLabel);
        
        btnTCP = crearBotonProtocolo("TCP", tcpColor);
        btnUDP = crearBotonProtocolo("UDP", udpColor);
        
        btnTCP.addActionListener(e -> { usarTCP = true; actualizarProtocolo(); });
        btnUDP.addActionListener(e -> { usarTCP = false; actualizarProtocolo(); });
        
        tiposPanel.add(btnTCP);
        tiposPanel.add(btnUDP);
        
        // Campo de mensaje
        inputPanel = new JPanel(new BorderLayout(12, 0));
        inputPanel.setBackground(bgMain);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(14, 20, 16, 20));
        
        campoMensaje = new JTextField();
        campoMensaje.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        campoMensaje.setBackground(bgInput);
        campoMensaje.setForeground(textPrimary);
        campoMensaje.setCaretColor(azulPrincipal);
        campoMensaje.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderDark),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)));
        campoMensaje.addActionListener(e -> enviarMensaje());
        
        JButton btnEnviar = new JButton("enviar");
        btnEnviar.setBackground(azulPrincipal);
        btnEnviar.setForeground(Color.WHITE);
        btnEnviar.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEnviar.setFocusPainted(false);
        btnEnviar.setBorderPainted(false);
        btnEnviar.setPreferredSize(new Dimension(85, 48));
        btnEnviar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        agregarHoverBoton(btnEnviar, azulPrincipal, AZUL_HOVER);
        btnEnviar.addActionListener(e -> enviarMensaje());
        
        inputPanel.add(campoMensaje, BorderLayout.CENTER);
        inputPanel.add(btnEnviar, BorderLayout.EAST);
        
        bottomPanel.add(tiposPanel, BorderLayout.NORTH);
        bottomPanel.add(inputPanel, BorderLayout.CENTER);
        
        split.setLeftComponent(leftPanel);
        split.setRightComponent(rightPanelChat);
        
        add(topBar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
        
        actualizarSeleccion();
        actualizarProtocolo();
        mostrarBienvenida();
    }
    
    private void actualizarBotonTema() {
        temaToggle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        temaToggle.setFocusPainted(false);
        temaToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        temaToggle.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        
        if (!temaOscuro) {
            temaToggle.setBackground(new Color(230, 236, 250));
            temaToggle.setForeground(new Color(100, 105, 130));
            temaToggle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 235), 1),
                BorderFactory.createEmptyBorder(4, 16, 4, 16)
            ));
        } else {
            temaToggle.setBackground(new Color(38, 50, 72));
            temaToggle.setForeground(Color.WHITE);
            temaToggle.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(72, 92, 124), 1),
                BorderFactory.createEmptyBorder(4, 16, 4, 16)
            ));
        }
    }
    
    private void abrirChat(ChatItem sel) {
        if (sel == null) return;
        
        chatHeaderLabel.setText(sel.nombre);
        chatStatusLabel.setText(sel.esGrupo ? "grupo" : "en línea");
        
        if (sel.esGrupo) {
            tipoSeleccionado = "multicast";
        } else {
            tipoSeleccionado = "unicast";
        }
        actualizarSeleccion();
        
        // Actualizar el área de chat en el EDT
        SwingUtilities.invokeLater(() -> actualizarAreaChat());
    }
    
private void mostrarDialogoCrearGrupo() {
    if (listaUsuarios.isEmpty()) {
        JOptionPane.showMessageDialog(this, "no hay otros usuarios para agregar al grupo 🩷");
        return;
    }
    
    JDialog dialog = new JDialog(this, "crear grupo", true);
    dialog.setSize(420, 480);
    dialog.setLocationRelativeTo(this);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.getContentPane().setBackground(new Color(248, 250, 255));
    
    JPanel mainPanel = new JPanel();
    mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
    mainPanel.setBackground(new Color(248, 250, 255));
    mainPanel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
    
    // Título
    JLabel titleLabel = new JLabel("crear grupo");
    titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
    titleLabel.setForeground(new Color(75, 82, 120));
    titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(titleLabel);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
    
    // Campo nombre del grupo
    JLabel nombreLabel = new JLabel("nombre del grupo");
    nombreLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    nombreLabel.setForeground(new Color(100, 105, 130));
    nombreLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(nombreLabel);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 5)));
    
    JTextField nombreGrupo = new JTextField();
    nombreGrupo.setMaximumSize(new Dimension(350, 44));
    nombreGrupo.setPreferredSize(new Dimension(350, 44));
    nombreGrupo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    nombreGrupo.setBackground(Color.WHITE);
    nombreGrupo.setForeground(new Color(70, 70, 85));
    nombreGrupo.setCaretColor(new Color(110, 120, 170));
    nombreGrupo.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(new Color(180, 190, 210), 1),
        BorderFactory.createEmptyBorder(10, 14, 10, 14)));
    nombreGrupo.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(nombreGrupo);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));
    
    // Etiqueta de participantes
    JLabel miembrosLabel = new JLabel("agregar participantes");
    miembrosLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    miembrosLabel.setForeground(new Color(100, 105, 130));
    miembrosLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(miembrosLabel);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 8)));
    
    // JList con modelo de usuarios
    DefaultListModel<String> modeloUsuarios = new DefaultListModel<>();
    for (String user : listaUsuarios) {
        if (!user.equals(nombreUsuario)) {
            modeloUsuarios.addElement(user);
        }
    }
    
    JList<String> listaUsuariosSeleccion = new JList<>(modeloUsuarios);
    // Usar SINGLE_SELECTION y manejarlo manualmente para múltiple sin CTRL
    listaUsuariosSeleccion.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    listaUsuariosSeleccion.setBackground(new Color(248, 250, 255));
    listaUsuariosSeleccion.setForeground(new Color(70, 75, 95));
    listaUsuariosSeleccion.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    listaUsuariosSeleccion.setFixedCellHeight(42);
    listaUsuariosSeleccion.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
    
    // Conjunto para almacenar los seleccionados manualmente
    java.util.Set<String> seleccionadosSet = new HashSet<>();
    
    // Renderer personalizado
    listaUsuariosSeleccion.setCellRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, false, cellHasFocus);
            label.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            
            String nombre = value.toString();
            if (seleccionadosSet.contains(nombre)) {
                label.setBackground(new Color(210, 220, 255));
                label.setForeground(new Color(55, 65, 95));
                label.setText("✓ " + nombre);
            } else {
                label.setBackground(new Color(248, 250, 255));
                label.setForeground(new Color(70, 75, 95));
                label.setText("○ " + nombre);
            }
            
            return label;
        }
    });
    
    // MouseListener para selección múltiple estilo moderno
    listaUsuariosSeleccion.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent e) {
            int index = listaUsuariosSeleccion.locationToIndex(e.getPoint());
            if (index != -1) {
                String usuario = modeloUsuarios.get(index);
                if (seleccionadosSet.contains(usuario)) {
                    seleccionadosSet.remove(usuario);
                } else {
                    seleccionadosSet.add(usuario);
                }
                listaUsuariosSeleccion.repaint();
            }
        }
    });
    
    JScrollPane scrollUsuarios = new JScrollPane(listaUsuariosSeleccion);
    scrollUsuarios.setBorder(BorderFactory.createLineBorder(new Color(180, 190, 210), 1));
    scrollUsuarios.setPreferredSize(new Dimension(350, 220));
    scrollUsuarios.setMaximumSize(new Dimension(350, 220));
    scrollUsuarios.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(scrollUsuarios);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 25)));
    
    // Contador de seleccionados
    JLabel contadorLabel = new JLabel("0 participantes seleccionados");
    contadorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    contadorLabel.setForeground(new Color(140, 145, 170));
    contadorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    mainPanel.add(contadorLabel);
    mainPanel.add(Box.createRigidArea(new Dimension(0, 15)));
    
    // Actualizar contador cuando cambia la selección
    listaUsuariosSeleccion.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent e) {
            contadorLabel.setText(seleccionadosSet.size() + " participantes seleccionados");
        }
    });
    
    // Botón crear grupo
    JButton btnCrear = new JButton("crear grupo");
    btnCrear.setFocusPainted(false);
    btnCrear.setBorderPainted(false);
    btnCrear.setCursor(new Cursor(Cursor.HAND_CURSOR));
    btnCrear.setBackground(new Color(110, 130, 200));
    btnCrear.setForeground(Color.WHITE);
    btnCrear.setFont(new Font("Segoe UI", Font.BOLD, 14));
    btnCrear.setBorder(BorderFactory.createLineBorder(new Color(90, 110, 175), 1));
    btnCrear.setMaximumSize(new Dimension(350, 44));
    btnCrear.setPreferredSize(new Dimension(350, 44));
    btnCrear.setAlignmentX(Component.CENTER_ALIGNMENT);
    agregarHoverBoton(btnCrear, new Color(110, 130, 200), new Color(130, 150, 215));
    btnCrear.addActionListener(e -> {
        String nombre = nombreGrupo.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "ingresa un nombre para el grupo 🩷");
            return;
        }
        
        if (seleccionadosSet.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "selecciona al menos un participante 🩷");
            return;
        }
        
        // Agregar al creador automáticamente
        java.util.List<String> seleccionados = new ArrayList<>(seleccionadosSet);
        seleccionados.add(nombreUsuario);
        
        StringBuilder miembros = new StringBuilder();
        for (int i = 0; i < seleccionados.size(); i++) {
            if (miembros.length() > 0) miembros.append(",");
            miembros.append(seleccionados.get(i));
        }
        
        salidaTCP.println("/crear_grupo " + nombre + "|" + miembros.toString());
        dialog.dispose();
    });
    mainPanel.add(btnCrear);
    
    dialog.add(mainPanel);
    dialog.setVisible(true);
}
    
    private JButton crearBotonTipo(String icono, String texto, Color color) {
        JButton btn = new JButton(icono + " " + texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createLineBorder(color, 2));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(100, 34));
        btn.setBackground(bgMain);
        btn.setForeground(color);
        btn.setContentAreaFilled(true);
        return btn;
    }
    
    private JButton crearBotonProtocolo(String texto, Color color) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createLineBorder(color, 2));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(65, 32));
        btn.setBackground(bgMain);
        btn.setForeground(color);
        btn.setContentAreaFilled(true);
        return btn;
    }
    
    private void actualizarSeleccion() {
        JButton[] botones = {btnBroadcast, btnUnicast, btnMulticast, btnAnycast};
        String[] tipos = {"broadcast", "unicast", "multicast", "anycast"};
        Color[] colores = {broadcastColor, unicastColor, multicastColor, anycastColor};
        
        for (int i = 0; i < botones.length; i++) {
            if (tipoSeleccionado.equals(tipos[i])) {
                botones[i].setBorder(BorderFactory.createLineBorder(colores[i], 3));
                botones[i].setBackground(colores[i]);
                botones[i].setForeground(Color.WHITE);
            } else {
                botones[i].setBorder(BorderFactory.createLineBorder(colores[i], 2));
                botones[i].setBackground(bgMain);
                botones[i].setForeground(colores[i]);
            }
        }
    }
    
    private void actualizarProtocolo() {
        if (usarTCP) {
            btnTCP.setBorder(BorderFactory.createLineBorder(tcpColor, 3));
            btnTCP.setBackground(tcpColor);
            btnTCP.setForeground(Color.WHITE);
            btnUDP.setBorder(BorderFactory.createLineBorder(udpColor, 2));
            btnUDP.setBackground(bgMain);
            btnUDP.setForeground(udpColor);
        } else {
            btnUDP.setBorder(BorderFactory.createLineBorder(udpColor, 3));
            btnUDP.setBackground(udpColor);
            btnUDP.setForeground(Color.WHITE);
            btnTCP.setBorder(BorderFactory.createLineBorder(tcpColor, 2));
            btnTCP.setBackground(bgMain);
            btnTCP.setForeground(tcpColor);
        }
    }
    
    private void mostrarBienvenida() {
        String estrellaColor = temaOscuro ? "#FFFFFF" : "#1C1C1E";
        String html = "<html><body style='font-family: -apple-system, Segoe UI; text-align: center; padding: 80px 40px; background-color: " + colorToHex(bgChat) + ";'>" +
                      "<div style='font-size: 64px; opacity: 0.8; color: " + estrellaColor + ";'>✨</div>" +
                      "<h3 style='color: " + colorToHex(textPrimary) + "; margin-top: 24px; font-weight: 400;'>bienvenido a chat</h3>" +
                      "<p style='color: " + colorToHex(textSecondary) + "; font-size: 13px; margin-top: 8px;'>selecciona un chat para comenzar</p>" +
                      "</body></html>";
        SwingUtilities.invokeLater(() -> areaChat.setText(html));
    }
    
    private void actualizarTema() {
        SwingUtilities.invokeLater(() -> {
            getContentPane().setBackground(bgMain);
            topBar.setBackground(bgMain);
            bottomPanel.setBackground(bgMain);
            tiposPanel.setBackground(bgMain);
            inputPanel.setBackground(bgMain);
            headerPanel.setBackground(bgMain);
            
            tabsChats.setBackground(tabBg);
            tabsChats.setForeground(tabFg);
            
            int selectedIndex = tabsChats.getSelectedIndex();
            for (int i = 0; i < tabsChats.getTabCount(); i++) {
                tabsChats.setBackgroundAt(i, i == selectedIndex ? tabSelectedBg : tabBg);
                tabsChats.setForegroundAt(i, i == selectedIndex ? tabSelectedFg : tabFg);
            }
            
            listaChats.setBackground(bgSidebar);
            listaGrupos.setBackground(bgSidebar);
            listaChats.repaint();
            listaGrupos.repaint();
            
            areaChat.setBackground(bgChat);
            chatHeaderLabel.setForeground(textPrimary);
            chatStatusLabel.setForeground(textSecondary);
            
            for (JButton btn : new JButton[]{btnBroadcast, btnUnicast, btnMulticast, btnAnycast}) {
                btn.setBackground(bgMain);
            }
            btnTCP.setBackground(bgMain);
            btnUDP.setBackground(bgMain);
            
            actualizarSeleccion();
            actualizarProtocolo();
            
            campoMensaje.setBackground(bgInput);
            campoMensaje.setForeground(textPrimary);
            campoMensaje.setCaretColor(azulPrincipal);
            campoMensaje.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderDark),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));
            
            actualizarBotonTema();
            
            if (btnGroupPanel != null) {
                btnGroupPanel.setBackground(bgSidebar);
                btnGroupPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, borderDark));
            }
            
            String chatActual = obtenerChatActivo();
            if (chatActual == null) {
                mostrarBienvenida();
            } else {
                actualizarAreaChat();
            }
            
            SwingUtilities.updateComponentTreeUI(ChatClient.this);
            repaint();
        });
    }
    
    private void conectarAlServidor() {
        try {
            socketTCP = new Socket(servidorIP, PUERTO_TCP);
            salidaTCP = new PrintWriter(new OutputStreamWriter(socketTCP.getOutputStream(), "UTF-8"), true);
            entradaTCP = new BufferedReader(new InputStreamReader(socketTCP.getInputStream(), "UTF-8"));
            
            socketUDP = new DatagramSocket();
            salidaTCP.println(nombreUsuario);
            salidaTCP.println(socketUDP.getLocalPort());
            
            // Hilo TCP con EDT
            new Thread(() -> {
                try {
                    String line;
                    while ((line = entradaTCP.readLine()) != null) {
                        final String mensaje = line;
                        SwingUtilities.invokeLater(() -> procesarMensaje(mensaje));
                    }
                } catch(IOException e) {
                    SwingUtilities.invokeLater(() -> agregarMensajeSistema("desconectado del servidor"));
                }
            }).start();
            
            // Hilo UDP con EDT
            new Thread(() -> {
                try {
                    byte[] buffer = new byte[65536];
                    while (true) {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        socketUDP.receive(packet);
                        String mensaje = new String(packet.getData(), 0, packet.getLength(), "UTF-8");
                        final String mensajeFinal = mensaje;
                        SwingUtilities.invokeLater(() -> procesarMensaje(mensajeFinal));
                    }
                } catch(Exception e) {
                    System.out.println("Error en UDP: " + e.getMessage());
                }
            }).start();
            
            // Hilo de actualización periódica
            new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(5000);
                        if (salidaTCP != null) {
                            salidaTCP.println("/list");
                            salidaTCP.println("/ver_grupos");
                        }
                    } catch(Exception e) {}
                }
            }).start();
            
        } catch(Exception e) {
            agregarMensajeSistema("Error: " + e.getMessage());
        }
    }
    
    private void procesarMensaje(String linea) {
        if (cambiandoChat) return;
        
        if (linea.startsWith("/mensaje ")) {
            String jsonStr = linea.substring(9);
            try {
                JSONObject json = new JSONObject(jsonStr);
                String tipo = json.getString("tipo");
                String emisor = json.getString("emisor");
                String contenido = json.getString("contenido");
                String protocolo = json.optString("protocolo", "TCP");
                String hora = json.optString("timestamp", 
                    LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                
                if (!emisor.equals(nombreUsuario)) {
                    String chatDestino;
                    boolean esGrupo = false;
                    
                    if (tipo.equals("multicast") && json.has("grupo")) {
                        chatDestino = json.getString("grupo");
                        esGrupo = true;
                        
                        boolean existeGrupo = false;
                        for (int i = 0; i < modeloGrupos.size(); i++) {
                            if (modeloGrupos.get(i).nombre.equals(chatDestino)) {
                                existeGrupo = true;
                                break;
                            }
                        }
                        
                        if (!existeGrupo && !listaGruposNombres.contains(chatDestino)) {
                            cargandoDatos = true;
                            listaGruposNombres.add(chatDestino);
                            modeloGrupos.addElement(new ChatItem(chatDestino, "👥", "grupo", 0, true));
                            if (!mensajesPorChat.containsKey(chatDestino)) {
                                mensajesPorChat.put(chatDestino, java.util.Collections.synchronizedList(new ArrayList<>()));
                            }
                            cargandoDatos = false;
                        }
                    } else {
                        chatDestino = emisor;
                    }
                    
                    agregarMensajeAChat(chatDestino, emisor, contenido, hora, protocolo, tipo, false, esGrupo);
                    
                    String chatActual = obtenerChatActivo();
                    if (!chatDestino.equals(chatActual)) {
                        if (esGrupo) {
                            if (tabsChats.getSelectedIndex() != 1) {
                                hayNotificacionGrupos = true;
                                actualizarIndicadorGrupos();
                            }
                            int count = notificacionesGrupos.getOrDefault(chatDestino, 0) + 1;
                            notificacionesGrupos.put(chatDestino, count);
                            actualizarNotificacionGrupo(chatDestino, count);
                        } else {
                            int count = notificacionesChats.getOrDefault(chatDestino, 0) + 1;
                            notificacionesChats.put(chatDestino, count);
                            actualizarNotificacionChat(chatDestino, count);
                        }
                    }
                    
                    if (!esGrupo && !emisor.equals(nombreUsuario)) {
                        boolean existe = false;
                        for (int i = 0; i < modeloChats.size(); i++) {
                            if (modeloChats.get(i).nombre.equals(emisor)) {
                                existe = true;
                                break;
                            }
                        }
                        if (!existe) {
                            modeloChats.addElement(new ChatItem(emisor, "👤", contenido, 1, false));
                            if (!mensajesPorChat.containsKey(emisor)) {
                                mensajesPorChat.put(emisor, java.util.Collections.synchronizedList(new ArrayList<>()));
                            }
                        }
                    }
                }
            } catch(Exception e) {
                e.printStackTrace();
            }
        }
        else if (linea.startsWith("/lista_usuarios ")) {
            String[] parts = linea.substring(16).split(",");
            listaUsuarios.clear();
            for (String u : parts) {
                String user = u.trim();
                if (!user.isEmpty()) {
                    listaUsuarios.add(user);
                    if (!user.equals(nombreUsuario)) {
                        boolean existe = false;
                        for (int i = 0; i < modeloChats.size(); i++) {
                            if (modeloChats.get(i).nombre.equals(user)) {
                                existe = true;
                                break;
                            }
                        }
                        if (!existe) {
                            modeloChats.addElement(new ChatItem(user, "👤", "conectado", 0, false));
                            if (!mensajesPorChat.containsKey(user)) {
                                mensajesPorChat.put(user, java.util.Collections.synchronizedList(new ArrayList<>()));
                            }
                        }
                    }
                }
            }
        }
        else if (linea.startsWith("/grupo_nuevo ")) {
            String grupo = linea.substring(13).trim();
            if (!listaGruposNombres.contains(grupo)) {
                cargandoDatos = true;
                listaGruposNombres.add(grupo);
                modeloGrupos.addElement(new ChatItem(grupo, "👥", "grupo creado", 0, true));
                if (!mensajesPorChat.containsKey(grupo)) {
                    mensajesPorChat.put(grupo, java.util.Collections.synchronizedList(new ArrayList<>()));
                }
                cargandoDatos = false;
            }
        }
        else if (linea.startsWith("/grupo_lista ")) {
            String grupo = linea.substring(13).trim();
            if (!listaGruposNombres.contains(grupo)) {
                cargandoDatos = true;
                listaGruposNombres.add(grupo);
                modeloGrupos.addElement(new ChatItem(grupo, "👥", "grupo", 0, true));
                if (!mensajesPorChat.containsKey(grupo)) {
                    mensajesPorChat.put(grupo, java.util.Collections.synchronizedList(new ArrayList<>()));
                }
                cargandoDatos = false;
            }
        }
        else if (linea.startsWith("{\"tipo\":\"sistema\"")) {
            try {
                JSONObject json = new JSONObject(linea);
                agregarMensajeSistema(json.getString("contenido"));
            } catch(Exception e) {}
        }
        else if (linea.startsWith("{\"tipo\":\"error\"")) {
            try {
                JSONObject json = new JSONObject(linea);
                agregarMensajeSistema("⚠ " + json.getString("contenido"));
            } catch(Exception e) {}
        }
        else if (linea.startsWith("{\"tipo\":\"anycast_confirmado\"")) {
            try {
                JSONObject json = new JSONObject(linea);
                agregarMensajeSistema("✨ " + json.getString("contenido"));
            } catch(Exception e) {}
        }
    }
    
    private void actualizarNotificacionChat(String chat, int count) {
        for (int i = 0; i < modeloChats.size(); i++) {
            if (modeloChats.get(i).nombre.equals(chat)) {
                ChatItem item = modeloChats.get(i);
                item.noLeidos = count;
                modeloChats.set(i, item);
                break;
            }
        }
    }
    
    private void actualizarNotificacionGrupo(String grupo, int count) {
        for (int i = 0; i < modeloGrupos.size(); i++) {
            if (modeloGrupos.get(i).nombre.equals(grupo)) {
                ChatItem item = modeloGrupos.get(i);
                item.noLeidos = count;
                modeloGrupos.set(i, item);
                break;
            }
        }
    }
    
    private void agregarMensajeAChat(String chat, String emisor, String mensaje, String hora, String protocolo, String tipo, boolean esPropio, boolean esGrupo) {
        // Obtener o crear la lista de mensajes para este chat
        java.util.List<MensajeData> mensajes = mensajesPorChat.get(chat);
        if (mensajes == null) {
            mensajes = java.util.Collections.synchronizedList(new ArrayList<>());
            mensajesPorChat.put(chat, mensajes);
        }
        
        mensajes.add(new MensajeData(emisor, mensaje, hora, protocolo, tipo, esPropio));
        
        // Actualizar la UI SOLO si es el chat actual y no estamos cambiando de chat
        String chatActual = obtenerChatActivo();
        if (chat.equals(chatActual) && !cambiandoChat && !renderizandoChat) {
            SwingUtilities.invokeLater(() -> actualizarAreaChat());
        }
        
        // Actualizar el último mensaje en la lista de chats o grupos
        if (esGrupo) {
            for (int i = 0; i < modeloGrupos.size(); i++) {
                if (modeloGrupos.get(i).nombre.equals(chat)) {
                    final int index = i;
                    ChatItem item = modeloGrupos.get(i);
                    item.ultimoMensaje = mensaje.length() > 50 ? mensaje.substring(0, 47) + "..." : mensaje;
                    SwingUtilities.invokeLater(() -> modeloGrupos.set(index, item));
                    break;
                }
            }
        } else {
            for (int i = 0; i < modeloChats.size(); i++) {
                if (modeloChats.get(i).nombre.equals(chat)) {
                    final int index = i;
                    ChatItem item = modeloChats.get(i);
                    item.ultimoMensaje = mensaje.length() > 50 ? mensaje.substring(0, 47) + "..." : mensaje;
                    SwingUtilities.invokeLater(() -> modeloChats.set(index, item));
                    break;
                }
            }
        }
    }
    
    private void agregarMensajeSistema(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        
        String chatActual = obtenerChatActivo();
        if (chatActual != null) {
            java.util.List<MensajeData> mensajes = mensajesPorChat.get(chatActual);
            if (mensajes == null) {
                mensajes = java.util.Collections.synchronizedList(new ArrayList<>());
                mensajesPorChat.put(chatActual, mensajes);
            }
            mensajes.add(new MensajeData("sistema", mensaje, hora, "", "sistema", false));
            SwingUtilities.invokeLater(() -> actualizarAreaChat());
        }
    }
    
    private void actualizarAreaChat() {
        if (renderizandoChat) return;
        
        renderizandoChat = true;
        
        try {
            String chatActual = obtenerChatActivo();
            if (chatActual == null) {
                mostrarBienvenida();
                return;
            }
            
            // Ejecutar en EDT
            SwingUtilities.invokeLater(() -> {
                java.util.List<MensajeData> mensajes = mensajesPorChat.get(chatActual);
                if (mensajes == null) {
                    mensajes = new ArrayList<>();
                    mensajesPorChat.put(chatActual, mensajes);
                }
                
                StringBuilder sb = new StringBuilder();
                sb.append("<html><body style='font-family: -apple-system, Segoe UI; margin: 0; padding: 20px; background-color: ").append(colorToHex(bgChat)).append(";'>");
                
                // Usar copia sincronizada para evitar ConcurrentModificationException
                java.util.List<MensajeData> copiaMensajes;
                synchronized (mensajes) {
                    copiaMensajes = new ArrayList<>(mensajes);
                }
                
                for (MensajeData msg : copiaMensajes) {
                    if (msg.tipo.equals("sistema")) {
                        sb.append(formatearMensajeSistema(msg.contenido, msg.hora));
                    } else if (msg.esPropio) {
                        sb.append(formatearMensajePropio(msg.contenido, msg.hora, msg.protocolo, msg.tipo));
                    } else {
                        sb.append(formatearMensajeOtro(msg.emisor, msg.contenido, msg.hora, msg.protocolo, msg.tipo));
                    }
                }
                
                sb.append("</body></html>");
                areaChat.setText(sb.toString());
                areaChat.setCaretPosition(areaChat.getDocument().getLength());
            });
        } finally {
            renderizandoChat = false;
        }
    }
    
    private String formatearMensajePropio(String mensaje, String hora, String protocolo, String tipo) {
        String badgeTipo = "";
        if (tipo.equals("anycast")) {
            badgeTipo = "<span style='background-color: " + colorToHex(anycastColor) + "; color: white; padding: 2px 12px; border-radius: 14px; font-size: 10px; margin-left: 20px;'>ANYCAST</span>";
        } else if (tipo.equals("broadcast")) {
            badgeTipo = "<span style='background-color: " + colorToHex(broadcastColor) + "; color: white; padding: 2px 12px; border-radius: 14px; font-size: 10px; margin-left: 20px;'>BROADCAST</span>";
        }
        
        return String.format(
            "<div style='display: flex; justify-content: flex-end; margin: 8px 0;'>" +
            "<div style='max-width: 65%%; background-color: %s; border-radius: 20px; padding: 10px 16px;'>" +
            "<div style='display: flex; align-items: center; justify-content: flex-end; margin-bottom: 6px;'>" +
            "<span style='font-weight: 600; color: %s; font-size: 13px;'>tú</span>%s" +
            "</div>" +
            "<div style='font-size: 14px; color: %s; word-wrap: break-word;'>%s</div>" +
            "<div style='display: flex; justify-content: space-between; align-items: center; margin-top: 6px;'>" +
            "<span style='font-size: 10px; color: %s;'>%s</span>" +
            "<span style='background-color: " + colorToHex(protocolo.equals("TCP") ? tcpColor : udpColor) + "; color: white; padding: 2px 10px; border-radius: 14px; font-size: 9px;'>%s</span>" +
            "</div></div></div>",
            colorToHex(bubbleMine), colorToHex(azulPrincipal), badgeTipo, colorToHex(textPrimary), 
            escaparHTML(mensaje), colorToHex(textSecondary), hora, protocolo
        );
    }
    
    private String formatearMensajeOtro(String emisor, String mensaje, String hora, String protocolo, String tipo) {
        String badgeTipo = "";
        if (tipo.equals("anycast")) {
            badgeTipo = "<span style='background-color: " + colorToHex(anycastColor) + "; color: white; padding: 2px 12px; border-radius: 14px; font-size: 10px; margin-left: 20px;'>ANYCAST</span>";
        } else if (tipo.equals("broadcast")) {
            badgeTipo = "<span style='background-color: " + colorToHex(broadcastColor) + "; color: white; padding: 2px 12px; border-radius: 14px; font-size: 10px; margin-left: 20px;'>BROADCAST</span>";
        }
        
        return String.format(
            "<div style='display: flex; justify-content: flex-start; margin: 8px 0;'>" +
            "<div style='max-width: 65%%; background-color: %s; border-radius: 20px; padding: 10px 16px;'>" +
            "<div style='display: flex; align-items: center; margin-bottom: 6px;'>" +
            "<span style='font-weight: 600; color: %s; font-size: 13px;'>%s</span>%s" +
            "</div>" +
            "<div style='font-size: 14px; color: %s; word-wrap: break-word;'>%s</div>" +
            "<div style='display: flex; justify-content: space-between; align-items: center; margin-top: 6px;'>" +
            "<span style='font-size: 10px; color: %s;'>%s</span>" +
            "<span style='background-color: " + colorToHex(protocolo.equals("TCP") ? tcpColor : udpColor) + "; color: white; padding: 2px 10px; border-radius: 14px; font-size: 9px;'>%s</span>" +
            "</div></div></div>",
            colorToHex(bubbleOther), colorToHex(azulPrincipal), emisor, badgeTipo, colorToHex(textPrimary), 
            escaparHTML(mensaje), colorToHex(textSecondary), hora, protocolo
        );
    }
    
    private String formatearMensajeSistema(String mensaje, String hora) {
        return String.format(
            "<div style='text-align: center; margin: 16px 0;'>" +
            "<span style='background-color: %s; padding: 4px 12px; border-radius: 16px; font-size: 11px; color: %s;'>%s • %s</span>" +
            "</div>",
            colorToHex(bgMain), colorToHex(textSecondary), hora, mensaje
        );
    }
    
    private String escaparHTML(String texto) {
        return texto.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
    
    private String colorToHex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }
    
    private void enviarMensaje() {
        String texto = campoMensaje.getText().trim();
        if (texto.isEmpty()) return;
        
        String protocolo = usarTCP ? "TCP" : "UDP";
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        
        JSONObject json = new JSONObject();
        json.put("emisor", nombreUsuario);
        json.put("contenido", texto);
        json.put("protocolo", protocolo);
        json.put("timestamp", hora);
        
        try {
            if (tipoSeleccionado.equals("broadcast")) {
                json.put("tipo", "broadcast");
                String mensajeJson = json.toString();
                
                if (usarTCP) {
                    salidaTCP.println("/broadcast " + mensajeJson);
                } else {
                    byte[] data = mensajeJson.getBytes("UTF-8");
                    DatagramPacket packet = new DatagramPacket(data, data.length, servidorIP, PUERTO_UDP);
                    socketUDP.send(packet);
                }
                agregarMensajeSistema("mensaje broadcast enviado");
            }
            else if (tipoSeleccionado.equals("unicast")) {
                String chatActual = obtenerChatActivo();
                if (chatActual == null || chatActual.equals("")) {
                    agregarMensajeSistema("selecciona un chat");
                    return;
                }
                
                boolean esGrupo = false;
                for (int i = 0; i < modeloGrupos.size(); i++) {
                    if (modeloGrupos.get(i).nombre.equals(chatActual)) {
                        esGrupo = true;
                        break;
                    }
                }
                
                if (esGrupo) {
                    json.put("tipo", "multicast");
                    json.put("grupo", chatActual);
                    String mensajeJson = json.toString();
                    salidaTCP.println("/multicast " + chatActual + "||" + mensajeJson);
                    agregarMensajeAChat(chatActual, nombreUsuario, texto, hora, protocolo, "multicast", true, true);
                } else {
                    json.put("tipo", "unicast");
                    json.put("destino", chatActual);
                    String mensajeJson = json.toString();
                    
                    if (usarTCP) {
                        salidaTCP.println("/unicast " + chatActual + "||" + mensajeJson);
                    } else {
                        byte[] data = mensajeJson.getBytes("UTF-8");
                        DatagramPacket packet = new DatagramPacket(data, data.length, servidorIP, PUERTO_UDP);
                        socketUDP.send(packet);
                    }
                    agregarMensajeAChat(chatActual, nombreUsuario, texto, hora, protocolo, "unicast", true, false);
                }
            }
            else if (tipoSeleccionado.equals("multicast")) {
                String chatActual = obtenerChatActivo();
                if (chatActual == null || chatActual.equals("")) {
                    agregarMensajeSistema("selecciona un grupo");
                    return;
                }
                
                json.put("tipo", "multicast");
                json.put("grupo", chatActual);
                String mensajeJson = json.toString();
                salidaTCP.println("/multicast " + chatActual + "||" + mensajeJson);
                agregarMensajeAChat(chatActual, nombreUsuario, texto, hora, protocolo, "multicast", true, true);
            }
            else if (tipoSeleccionado.equals("anycast")) {
                json.put("tipo", "anycast");
                salidaTCP.println("/anycast " + json.toString());
                agregarMensajeSistema("buscando destinatario...");
            }
            
        } catch(Exception e) {
            agregarMensajeSistema("error: " + e.getMessage());
            e.printStackTrace();
        }
        
        campoMensaje.setText("");
    }
    
    class ChatItem {
        String nombre;
        String icono;
        String ultimoMensaje;
        int noLeidos;
        boolean esGrupo;
        
        ChatItem(String nombre, String icono, String ultimoMensaje, int noLeidos, boolean esGrupo) {
            this.nombre = nombre;
            this.icono = icono;
            this.ultimoMensaje = ultimoMensaje;
            this.noLeidos = noLeidos;
            this.esGrupo = esGrupo;
        }
        
        @Override
        public String toString() {
            return nombre;
        }
    }
    
    class ChatItemRenderer extends JPanel implements ListCellRenderer<ChatItem> {
        private JLabel nombreLabel;
        private JLabel mensajeLabel;
        private JLabel badgeLabel;
        private JLabel iconoLabel;
        
        ChatItemRenderer() {
            setLayout(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            
            iconoLabel = new JLabel();
            iconoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 28));
            
            JPanel textPanel = new JPanel(new BorderLayout());
            textPanel.setOpaque(false);
            
            nombreLabel = new JLabel();
            nombreLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            
            mensajeLabel = new JLabel();
            mensajeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            mensajeLabel.setForeground(textSecondary);
            
            textPanel.add(nombreLabel, BorderLayout.NORTH);
            textPanel.add(mensajeLabel, BorderLayout.CENTER);
            
            badgeLabel = new JLabel();
            badgeLabel.setOpaque(true);
            badgeLabel.setBackground(azulPrincipal);
            badgeLabel.setForeground(Color.WHITE);
            badgeLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badgeLabel.setHorizontalAlignment(JLabel.CENTER);
            badgeLabel.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            
            add(iconoLabel, BorderLayout.WEST);
            add(textPanel, BorderLayout.CENTER);
        }
        
        @Override
        public Component getListCellRendererComponent(JList<? extends ChatItem> list, ChatItem value, int index, boolean isSelected, boolean cellHasFocus) {
            iconoLabel.setText(value.icono);
            nombreLabel.setText(value.nombre);
            mensajeLabel.setText(value.ultimoMensaje);
            
            if (value.noLeidos > 0) {
                badgeLabel.setText(String.valueOf(value.noLeidos));
                add(badgeLabel, BorderLayout.EAST);
                nombreLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
                mensajeLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            } else {
                remove(badgeLabel);
                nombreLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                mensajeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            }
            
            if (isSelected) {
                setBackground(hoverBg);
                nombreLabel.setForeground(azulPrincipal);
            } else {
                setBackground(bgSidebar);
                nombreLabel.setForeground(textPrimary);
            }
            
            return this;
        }
    }
    
    class MensajeData {
        String emisor;
        String contenido;
        String hora;
        String protocolo;
        String tipo;
        boolean esPropio;
        
        MensajeData(String emisor, String contenido, String hora, String protocolo, String tipo, boolean esPropio) {
            this.emisor = emisor;
            this.contenido = contenido;
            this.hora = hora;
            this.protocolo = protocolo;
            this.tipo = tipo;
            this.esPropio = esPropio;
        }
    }
    
    public static void main(String[] args) {
        try { 
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); 
        } catch(Exception e) {}
        SwingUtilities.invokeLater(() -> new ChatClient().setVisible(true));
    }
}
