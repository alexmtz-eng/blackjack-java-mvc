package vista;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import modelo.CatalogoTienda;
import modelo.CatalogoTienda.Categoria;
import modelo.CatalogoTienda.ItemTienda;
import modelo.CatalogoTienda.SalaTorneo;

/**
 * Ventana unificada del cliente Casino Blackjack con navegación mediante CardLayout.
 * Integra Menú Principal, Salas de Torneo, Sala de Espera, Mesa de Juego interactiva,
 * Tienda de Personalización, Estadísticas/Ranking y Opciones.
 *
 * @author Alejandro Martínez Torres
 * @version 4.0
 * @since 2026-11-23
 */
public class VistaCliente extends JFrame {

    private static final long serialVersionUID = 1L;

    public static final String CARD_MENU = "MENU";
    public static final String CARD_MESA = "MESA";
    public static final String CARD_TORNEOS = "TORNEOS";
    public static final String CARD_ESPERA_TORNEO = "ESPERA_TORNEO";
    public static final String CARD_TIENDA = "TIENDA";
    public static final String CARD_ESTADISTICAS = "ESTADISTICAS";
    public static final String CARD_OPCIONES = "OPCIONES";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contenedorCards = new JPanel(cardLayout);

    // --- ESTADO DE PERFIL LOCAL ---
    private String usuarioActual = "";
    private int saldoReal = 100;
    private String tapeteEquipado = "TAPETE_VERDE";
    private String reversoEquipado = "REVERSO_AZUL";
    private String emblemaEquipado = "EMBLEMA_NINGUNO";
    private final Set<String> inventario = new HashSet<>();
    private Categoria categoriaTiendaActiva = Categoria.TAPETE;

    // --- PANTALLA 1: MENÚ PRINCIPAL ---
    private EstiloCasino.PanelTapete fondoMenu;
    private JLabel lblUsuarioMenu;
    private JLabel lblSaldoMenu;
    private EstiloCasino.BotonCasino btnBonoDiario;
    private EstiloCasino.BotonCasino btnCerrarSesion;
    private EstiloCasino.BotonCasino btnMenuJugarSolo;
    private EstiloCasino.BotonCasino btnMenuMultijugador;
    private EstiloCasino.BotonCasino btnMenuTienda;
    private EstiloCasino.BotonCasino btnMenuEstadisticas;
    private EstiloCasino.BotonCasino btnMenuOpciones;

    // --- PANTALLA 2: MESA DE JUEGO ---
    private final PanelMesaJuego panelMesa;

    // --- PANTALLA 3: SALAS DE TORNEO ---
    private JLabel lblSaldoTorneos;
    private final Map<String, JLabel> labelsEstadoSala = new HashMap<>();
    private final Map<String, EstiloCasino.BotonCasino> botonesUnirseSala = new HashMap<>();

    // --- PANTALLA 4: SALA DE ESPERA DE TORNEO ---
    private JLabel lblEsperaSalaTitulo;
    private JLabel lblEsperaContador;
    private JLabel lblEsperaJugadores;
    private JLabel lblEsperaCuentaAtras;

    // --- PANTALLA 5: TIENDA ---
    private JLabel lblSaldoTienda;
    private JPanel panelGridTienda;
    private EstiloCasino.BotonCasino btnTabTapetes;
    private EstiloCasino.BotonCasino btnTabReversos;
    private EstiloCasino.BotonCasino btnTabEmblemas;

    // --- PANTALLA 6: ESTADÍSTICAS Y RANKING ---
    private JLabel lblStatFichas;
    private JLabel lblStatJugadas;
    private JLabel lblStatGanadas;
    private JLabel lblStatEmpPerd;
    private JLabel lblStatPorcentaje;
    private DefaultTableModel modeloRanking;

    // --- PANTALLA 7: OPCIONES ---
    private JCheckBox chkAutoDefecto;
    private JComboBox<Integer> cmbUmbralAuto;
    private JLabel lblResumenCosmeticos;

    // --- CALLBACKS HACIA CLIENTEBLACKJACK ---
    private Runnable onEntrarSolo;
    private Runnable onAbrirTorneos;
    private Consumer<String> onUnirseTorneo;
    private Runnable onCancelarEsperaTorneo;
    private Runnable onAbrirTienda;
    private Consumer<String> onComprarItem;
    private Consumer<String> onEquiparItem;
    private Runnable onReclamarBono;
    private Runnable onAbrirEstadisticas;
    private Runnable onCerrarSesion;

    public VistaCliente() {
        setTitle("Casino Blackjack — Salón Clásico");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1080, 770);
        setMinimumSize(new Dimension(960, 720));
        setLocationRelativeTo(null);

        // Capa transparente para el arrastre fluido de fichas sobre la mesa
        setGlassPane(new PanelMesaJuego.CapaArrastre());

        panelMesa = new PanelMesaJuego();

        contenedorCards.add(construirPanelMenu(), CARD_MENU);
        contenedorCards.add(panelMesa, CARD_MESA);
        contenedorCards.add(construirPanelTorneos(), CARD_TORNEOS);
        contenedorCards.add(construirPanelEsperaTorneo(), CARD_ESPERA_TORNEO);
        contenedorCards.add(construirPanelTienda(), CARD_TIENDA);
        contenedorCards.add(construirPanelEstadisticas(), CARD_ESTADISTICAS);
        contenedorCards.add(construirPanelOpciones(), CARD_OPCIONES);

        setContentPane(contenedorCards);
    }

    // ==================== 1. MENÚ PRINCIPAL ====================

    private JPanel construirPanelMenu() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(EstiloCasino.FONDO_OSCURO);

        // Barra superior
        JPanel barraTop = crearBarraSuperiorBase();

        lblUsuarioMenu = new JLabel("Jugador");
        lblUsuarioMenu.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblUsuarioMenu.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        barraTop.add(lblUsuarioMenu, BorderLayout.WEST);

        JPanel derechaTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        derechaTop.setOpaque(false);

        lblSaldoMenu = crearPildoraSaldo("Fichas: 100");
        derechaTop.add(lblSaldoMenu);

        btnBonoDiario = EstiloCasino.BotonCasino.primario("Bono Diario +100");
        btnBonoDiario.setPreferredSize(new Dimension(155, 34));
        btnBonoDiario.addActionListener(e -> {
            if (onReclamarBono != null) onReclamarBono.run();
        });
        derechaTop.add(btnBonoDiario);

        btnCerrarSesion = EstiloCasino.BotonCasino.peligro("Cerrar Sesión");
        btnCerrarSesion.setPreferredSize(new Dimension(130, 34));
        btnCerrarSesion.addActionListener(e -> {
            if (onCerrarSesion != null) onCerrarSesion.run();
        });
        derechaTop.add(btnCerrarSesion);

        barraTop.add(derechaTop, BorderLayout.EAST);
        raiz.add(barraTop, BorderLayout.NORTH);

        // Centro sobre el tapete equipado
        fondoMenu = new EstiloCasino.PanelTapete();
        fondoMenu.setLayout(new GridBagLayout());

        JPanel tarjetaCentral = new JPanel();
        tarjetaCentral.setLayout(new BoxLayout(tarjetaCentral, BoxLayout.Y_AXIS));
        tarjetaCentral.setBackground(new Color(12, 24, 18, 225));
        tarjetaCentral.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 2),
                new EmptyBorder(28, 46, 30, 46)));

        JLabel lblTitulo = new JLabel("♠ CASINO BLACKJACK ♠");
        lblTitulo.setFont(new Font(Font.SERIF, Font.BOLD, 34));
        lblTitulo.setForeground(EstiloCasino.DORADO_CLARO);
        lblTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Salón Clásico  ·  Banca Persistente  ·  Torneos Contrarreloj");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblSub.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        tarjetaCentral.add(lblTitulo);
        tarjetaCentral.add(Box.createVerticalStrut(6));
        tarjetaCentral.add(lblSub);
        tarjetaCentral.add(Box.createVerticalStrut(26));

        Dimension dimBtn = new Dimension(310, 46);

        btnMenuJugarSolo = EstiloCasino.BotonCasino.primario("Jugar — Modo Individual");
        configurarBotonMenu(btnMenuJugarSolo, dimBtn, () -> {
            if (onEntrarSolo != null) onEntrarSolo.run();
        });

        btnMenuMultijugador = EstiloCasino.BotonCasino.primario("Modo Multijugador (Torneos)");
        configurarBotonMenu(btnMenuMultijugador, dimBtn, () -> {
            if (onAbrirTorneos != null) onAbrirTorneos.run();
        });

        btnMenuTienda = EstiloCasino.BotonCasino.secundario("Tienda y Personalización");
        configurarBotonMenu(btnMenuTienda, dimBtn, () -> {
            if (onAbrirTienda != null) onAbrirTienda.run();
        });

        btnMenuEstadisticas = EstiloCasino.BotonCasino.secundario("Estadísticas y Ranking");
        configurarBotonMenu(btnMenuEstadisticas, dimBtn, () -> {
            if (onAbrirEstadisticas != null) onAbrirEstadisticas.run();
        });

        btnMenuOpciones = EstiloCasino.BotonCasino.secundario("Opciones");
        configurarBotonMenu(btnMenuOpciones, dimBtn, () -> {
            actualizarResumenOpciones();
            mostrarPantalla(CARD_OPCIONES);
        });

        tarjetaCentral.add(btnMenuJugarSolo);
        tarjetaCentral.add(Box.createVerticalStrut(12));
        tarjetaCentral.add(btnMenuMultijugador);
        tarjetaCentral.add(Box.createVerticalStrut(12));
        tarjetaCentral.add(btnMenuTienda);
        tarjetaCentral.add(Box.createVerticalStrut(12));
        tarjetaCentral.add(btnMenuEstadisticas);
        tarjetaCentral.add(Box.createVerticalStrut(12));
        tarjetaCentral.add(btnMenuOpciones);

        fondoMenu.add(tarjetaCentral);
        raiz.add(fondoMenu, BorderLayout.CENTER);

        return raiz;
    }

    private void configurarBotonMenu(EstiloCasino.BotonCasino btn, Dimension dim, Runnable accion) {
        btn.setPreferredSize(dim);
        btn.setMinimumSize(dim);
        btn.setMaximumSize(dim);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setFont(new Font("SansSerif", Font.BOLD, 15));
        btn.addActionListener(e -> accion.run());
    }

    // ==================== 2. SALAS DE TORNEO ====================

    private JPanel construirPanelTorneos() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(EstiloCasino.FONDO_OSCURO);

        JPanel barraTop = crearBarraSuperiorBase();
        EstiloCasino.BotonCasino btnVolver = EstiloCasino.BotonCasino.secundario("← Menú");
        btnVolver.setPreferredSize(new Dimension(110, 34));
        btnVolver.addActionListener(e -> mostrarPantalla(CARD_MENU));
        barraTop.add(btnVolver, BorderLayout.WEST);

        JLabel lblTit = new JLabel("TORNEOS MULTIJUGADOR CONTRARRELOJ", SwingConstants.CENTER);
        lblTit.setFont(new Font(Font.SERIF, Font.BOLD, 20));
        lblTit.setForeground(EstiloCasino.DORADO_CLARO);
        barraTop.add(lblTit, BorderLayout.CENTER);

        lblSaldoTorneos = crearPildoraSaldo("Fichas: 100");
        barraTop.add(lblSaldoTorneos, BorderLayout.EAST);
        raiz.add(barraTop, BorderLayout.NORTH);

        EstiloCasino.PanelTapete centro = new EstiloCasino.PanelTapete();
        centro.setLayout(new BorderLayout(0, 18));
        centro.setBorder(new EmptyBorder(26, 30, 30, 30));

        JLabel lblInfo = new JLabel(
                "Todos empiezan con las mismas fichas de torneo y juegan contra el crupier. Quien acabe con más fichas gana el bote.",
                SwingConstants.CENTER);
        lblInfo.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblInfo.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        centro.add(lblInfo, BorderLayout.NORTH);

        JPanel gridSalas = new JPanel(new GridLayout(1, 3, 20, 0));
        gridSalas.setOpaque(false);

        for (SalaTorneo sala : CatalogoTienda.getSalasTorneo()) {
            gridSalas.add(crearTarjetaSala(sala));
        }

        centro.add(gridSalas, BorderLayout.CENTER);
        raiz.add(centro, BorderLayout.CENTER);
        return raiz;
    }

    private JPanel crearTarjetaSala(SalaTorneo sala) {
        Color colorBorde;
        if ("ORO".equals(sala.getId())) {
            colorBorde = EstiloCasino.DORADO_CLARO;
        } else if ("PLATA".equals(sala.getId())) {
            colorBorde = new Color(195, 208, 220);
        } else {
            colorBorde = new Color(205, 138, 78);
        }

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(14, 26, 20, 232));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(colorBorde, 2),
                new EmptyBorder(22, 18, 22, 18)));

        JLabel lblNombre = new JLabel(sala.getNombre().toUpperCase());
        lblNombre.setFont(new Font(Font.SERIF, Font.BOLD, 22));
        lblNombre.setForeground(colorBorde);
        lblNombre.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblPremioTit = new JLabel("PREMIO AL 1º");
        lblPremioTit.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblPremioTit.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblPremioTit.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblPremio = new JLabel(sala.getPremioPrimero() + " FICHAS");
        lblPremio.setFont(new Font("SansSerif", Font.BOLD, 26));
        lblPremio.setForeground(EstiloCasino.DORADO_CLARO);
        lblPremio.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblDetalles = new JLabel("<html><center>"
                + "Entrada: <b>" + sala.getEntrada() + " fichas</b><br><br>"
                + "Fichas de torneo: <b>" + sala.getFichasIniciales() + "</b><br><br>"
                + "Duración: <b>" + (sala.getDuracionSegundos() / 60) + " minutos</b><br><br>"
                + "Jugadores: <b>" + sala.getMinJugadores() + " – " + sala.getMaxJugadores() + "</b>"
                + "</center></html>", SwingConstants.CENTER);
        lblDetalles.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblDetalles.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lblDetalles.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblEstado = new JLabel("0/" + sala.getMaxJugadores() + " en espera");
        lblEstado.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblEstado.setForeground(new Color(125, 228, 158));
        lblEstado.setAlignmentX(Component.CENTER_ALIGNMENT);
        labelsEstadoSala.put(sala.getId(), lblEstado);

        EstiloCasino.BotonCasino btnUnirse = EstiloCasino.BotonCasino.primario("Unirse (" + sala.getEntrada() + ")");
        Dimension dimBtn = new Dimension(190, 42);
        btnUnirse.setPreferredSize(dimBtn);
        btnUnirse.setMaximumSize(dimBtn);
        btnUnirse.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnUnirse.addActionListener(e -> {
            if (onUnirseTorneo != null) onUnirseTorneo.accept(sala.getId());
        });
        botonesUnirseSala.put(sala.getId(), btnUnirse);

        card.add(lblNombre);
        card.add(Box.createVerticalStrut(16));
        card.add(lblPremioTit);
        card.add(Box.createVerticalStrut(4));
        card.add(lblPremio);
        card.add(Box.createVerticalStrut(20));
        card.add(lblDetalles);
        card.add(Box.createVerticalGlue());
        card.add(lblEstado);
        card.add(Box.createVerticalStrut(14));
        card.add(btnUnirse);

        return card;
    }

    // ==================== 3. SALA DE ESPERA DE TORNEO ====================

    private JPanel construirPanelEsperaTorneo() {
        EstiloCasino.PanelTapete raiz = new EstiloCasino.PanelTapete();
        raiz.setLayout(new GridBagLayout());

        JPanel tarjeta = new JPanel();
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBackground(new Color(12, 24, 18, 232));
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 2),
                new EmptyBorder(30, 46, 30, 46)));

        lblEsperaSalaTitulo = new JLabel("SALA DE ESPERA");
        lblEsperaSalaTitulo.setFont(new Font(Font.SERIF, Font.BOLD, 26));
        lblEsperaSalaTitulo.setForeground(EstiloCasino.DORADO_CLARO);
        lblEsperaSalaTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblEsperaContador = new JLabel("Jugadores: 1 / 4");
        lblEsperaContador.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblEsperaContador.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lblEsperaContador.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblEsperaJugadores = new JLabel("Conectados: -");
        lblEsperaJugadores.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblEsperaJugadores.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblEsperaJugadores.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblEsperaCuentaAtras = new JLabel("Esperando a que entre otro jugador...");
        lblEsperaCuentaAtras.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblEsperaCuentaAtras.setForeground(new Color(255, 222, 110));
        lblEsperaCuentaAtras.setAlignmentX(Component.CENTER_ALIGNMENT);

        EstiloCasino.BotonCasino btnCancelar = EstiloCasino.BotonCasino.peligro("Cancelar y Volver");
        Dimension dimBtn = new Dimension(200, 40);
        btnCancelar.setPreferredSize(dimBtn);
        btnCancelar.setMaximumSize(dimBtn);
        btnCancelar.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnCancelar.addActionListener(e -> {
            if (onCancelarEsperaTorneo != null) onCancelarEsperaTorneo.run();
        });

        tarjeta.add(lblEsperaSalaTitulo);
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(lblEsperaContador);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(lblEsperaJugadores);
        tarjeta.add(Box.createVerticalStrut(20));
        tarjeta.add(lblEsperaCuentaAtras);
        tarjeta.add(Box.createVerticalStrut(26));
        tarjeta.add(btnCancelar);

        raiz.add(tarjeta);
        return raiz;
    }

    // ==================== 4. TIENDA Y PERSONALIZACIÓN ====================

    private JPanel construirPanelTienda() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(EstiloCasino.FONDO_OSCURO);

        JPanel barraTop = crearBarraSuperiorBase();
        EstiloCasino.BotonCasino btnVolver = EstiloCasino.BotonCasino.secundario("← Menú");
        btnVolver.setPreferredSize(new Dimension(110, 34));
        btnVolver.addActionListener(e -> mostrarPantalla(CARD_MENU));
        barraTop.add(btnVolver, BorderLayout.WEST);

        JLabel lblTit = new JLabel("TIENDA Y PERSONALIZACIÓN", SwingConstants.CENTER);
        lblTit.setFont(new Font(Font.SERIF, Font.BOLD, 20));
        lblTit.setForeground(EstiloCasino.DORADO_CLARO);
        barraTop.add(lblTit, BorderLayout.CENTER);

        lblSaldoTienda = crearPildoraSaldo("Fichas: 100");
        barraTop.add(lblSaldoTienda, BorderLayout.EAST);
        raiz.add(barraTop, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 14));
        cuerpo.setBackground(EstiloCasino.FONDO_OSCURO);
        cuerpo.setBorder(new EmptyBorder(16, 24, 20, 24));

        JPanel barraTabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        barraTabs.setOpaque(false);

        btnTabTapetes = EstiloCasino.BotonCasino.primario("Tapetes de Mesa");
        btnTabReversos = EstiloCasino.BotonCasino.secundario("Reversos de Cartas");
        btnTabEmblemas = EstiloCasino.BotonCasino.secundario("Emblemas de Perfil");

        Dimension dimTab = new Dimension(185, 38);
        btnTabTapetes.setPreferredSize(dimTab);
        btnTabReversos.setPreferredSize(dimTab);
        btnTabEmblemas.setPreferredSize(dimTab);

        btnTabTapetes.addActionListener(e -> seleccionarCategoriaTienda(Categoria.TAPETE));
        btnTabReversos.addActionListener(e -> seleccionarCategoriaTienda(Categoria.REVERSO));
        btnTabEmblemas.addActionListener(e -> seleccionarCategoriaTienda(Categoria.EMBLEMA));

        barraTabs.add(btnTabTapetes);
        barraTabs.add(btnTabReversos);
        barraTabs.add(btnTabEmblemas);
        cuerpo.add(barraTabs, BorderLayout.NORTH);

        panelGridTienda = new JPanel(new GridLayout(0, 3, 16, 16));
        panelGridTienda.setBackground(EstiloCasino.FONDO_OSCURO);

        JScrollPane scroll = new JScrollPane(panelGridTienda);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(EstiloCasino.FONDO_OSCURO);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        cuerpo.add(scroll, BorderLayout.CENTER);

        raiz.add(cuerpo, BorderLayout.CENTER);
        return raiz;
    }

    private void seleccionarCategoriaTienda(Categoria categoria) {
        this.categoriaTiendaActiva = categoria;
        btnTabTapetes.setEstiloPrimario(categoria == Categoria.TAPETE);
        btnTabReversos.setEstiloPrimario(categoria == Categoria.REVERSO);
        btnTabEmblemas.setEstiloPrimario(categoria == Categoria.EMBLEMA);
        reconstruirGridTienda();
    }

    private void reconstruirGridTienda() {
        panelGridTienda.removeAll();
        List<ItemTienda> items = CatalogoTienda.getItemsPorCategoria(categoriaTiendaActiva);

        for (ItemTienda item : items) {
            panelGridTienda.add(crearTarjetaItemTienda(item));
        }

        panelGridTienda.revalidate();
        panelGridTienda.repaint();
    }

    private JPanel crearTarjetaItemTienda(ItemTienda item) {
        boolean equipado = item.getId().equals(tapeteEquipado)
                || item.getId().equals(reversoEquipado)
                || item.getId().equals(emblemaEquipado);
        boolean poseido = item.esGratis() || inventario.contains(item.getId());

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(EstiloCasino.PANEL_TARJETA);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(equipado ? EstiloCasino.DORADO_CLARO : new Color(75, 95, 82), equipado ? 2 : 1),
                new EmptyBorder(16, 16, 16, 16)));

        // Vista previa según categoría
        JPanel preview = new JPanel(new GridBagLayout());
        preview.setPreferredSize(new Dimension(170, 88));
        preview.setMaximumSize(new Dimension(210, 88));
        preview.setAlignmentX(Component.CENTER_ALIGNMENT);
        preview.setBackground(item.getColorCentro());
        preview.setBorder(BorderFactory.createLineBorder(item.getColorBorde(), 3));

        if (item.getCategoria() == Categoria.EMBLEMA) {
            String simb = (item.getClaveRecurso() != null && !item.getClaveRecurso().isEmpty())
                    ? item.getClaveRecurso() : "—";
            JLabel lblSimb = new JLabel(simb);
            lblSimb.setFont(new Font(Font.SERIF, Font.BOLD, 38));
            lblSimb.setForeground(new Color(18, 22, 18));
            preview.add(lblSimb);
        } else if (item.getCategoria() == Categoria.REVERSO) {
            JLabel lblRev = new JLabel("♠ REVERSO ♠");
            lblRev.setFont(new Font(Font.SERIF, Font.BOLD, 14));
            lblRev.setForeground(EstiloCasino.DORADO_CLARO);
            preview.add(lblRev);
        } else {
            JLabel lblTap = new JLabel("TAPETE");
            lblTap.setFont(new Font(Font.SERIF, Font.BOLD, 14));
            lblTap.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
            preview.add(lblTap);
        }

        JLabel lblNombre = new JLabel(item.getNombre());
        lblNombre.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblNombre.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lblNombre.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblDesc = new JLabel("<html><center>" + item.getDescripcion() + "</center></html>", SwingConstants.CENTER);
        lblDesc.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblDesc.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblDesc.setAlignmentX(Component.CENTER_ALIGNMENT);

        EstiloCasino.BotonCasino btnAccion;
        if (equipado) {
            btnAccion = EstiloCasino.BotonCasino.secundario("Equipado ✓");
            btnAccion.setEnabled(false);
        } else if (poseido) {
            btnAccion = EstiloCasino.BotonCasino.secundario("Equipar");
            btnAccion.addActionListener(e -> {
                if (onEquiparItem != null) onEquiparItem.accept(item.getId());
            });
        } else {
            btnAccion = EstiloCasino.BotonCasino.primario("Comprar — " + item.getPrecio());
            btnAccion.setEnabled(saldoReal >= item.getPrecio());
            btnAccion.addActionListener(e -> {
                if (onComprarItem != null) onComprarItem.accept(item.getId());
            });
        }

        Dimension dimBtn = new Dimension(170, 36);
        btnAccion.setPreferredSize(dimBtn);
        btnAccion.setMaximumSize(dimBtn);
        btnAccion.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(preview);
        card.add(Box.createVerticalStrut(12));
        card.add(lblNombre);
        card.add(Box.createVerticalStrut(4));
        card.add(lblDesc);
        card.add(Box.createVerticalGlue());
        card.add(Box.createVerticalStrut(12));
        card.add(btnAccion);

        return card;
    }

    // ==================== 5. ESTADÍSTICAS Y RANKING ====================

    private JPanel construirPanelEstadisticas() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(EstiloCasino.FONDO_OSCURO);

        JPanel barraTop = crearBarraSuperiorBase();
        EstiloCasino.BotonCasino btnVolver = EstiloCasino.BotonCasino.secundario("← Menú");
        btnVolver.setPreferredSize(new Dimension(110, 34));
        btnVolver.addActionListener(e -> mostrarPantalla(CARD_MENU));
        barraTop.add(btnVolver, BorderLayout.WEST);

        JLabel lblTit = new JLabel("ESTADÍSTICAS Y RANKING GLOBAL", SwingConstants.CENTER);
        lblTit.setFont(new Font(Font.SERIF, Font.BOLD, 20));
        lblTit.setForeground(EstiloCasino.DORADO_CLARO);
        barraTop.add(lblTit, BorderLayout.CENTER);

        EstiloCasino.BotonCasino btnRefrescar = EstiloCasino.BotonCasino.secundario("Actualizar");
        btnRefrescar.setPreferredSize(new Dimension(110, 34));
        btnRefrescar.addActionListener(e -> {
            if (onAbrirEstadisticas != null) onAbrirEstadisticas.run();
        });
        barraTop.add(btnRefrescar, BorderLayout.EAST);
        raiz.add(barraTop, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 18));
        cuerpo.setBackground(EstiloCasino.FONDO_OSCURO);
        cuerpo.setBorder(new EmptyBorder(18, 26, 22, 26));

        // Tarjetas superiores de métricas personales
        JPanel filaTarjetas = new JPanel(new GridLayout(1, 5, 12, 0));
        filaTarjetas.setOpaque(false);

        lblStatFichas = crearValorTarjeta();
        lblStatJugadas = crearValorTarjeta();
        lblStatGanadas = crearValorTarjeta();
        lblStatEmpPerd = crearValorTarjeta();
        lblStatPorcentaje = crearValorTarjeta();

        filaTarjetas.add(envolverTarjetaStat("FICHAS", lblStatFichas));
        filaTarjetas.add(envolverTarjetaStat("JUGADAS", lblStatJugadas));
        filaTarjetas.add(envolverTarjetaStat("GANADAS", lblStatGanadas));
        filaTarjetas.add(envolverTarjetaStat("EMP / PERD", lblStatEmpPerd));
        filaTarjetas.add(envolverTarjetaStat("% VICTORIAS", lblStatPorcentaje));

        cuerpo.add(filaTarjetas, BorderLayout.NORTH);

        // Tabla de Ranking
        String[] columnas = {"Pos", "Jugador", "Fichas", "% Victorias", "Ganadas / Jugadas"};
        modeloRanking = new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable tabla = new JTable(modeloRanking);
        tabla.setRowHeight(32);
        tabla.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tabla.setBackground(EstiloCasino.PANEL_TARJETA);
        tabla.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        tabla.setGridColor(new Color(42, 66, 52));
        tabla.setSelectionBackground(new Color(38, 92, 60));
        tabla.setSelectionForeground(EstiloCasino.DORADO_CLARO);

        JTableHeader header = tabla.getTableHeader();
        header.setBackground(EstiloCasino.MADERA_OSCURA);
        header.setForeground(EstiloCasino.DORADO_CLARO);
        header.setFont(new Font("SansSerif", Font.BOLD, 13));

        DefaultTableCellRenderer centroRenderer = new DefaultTableCellRenderer();
        centroRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < columnas.length; i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(centroRenderer);
        }

        JScrollPane scrollTabla = new JScrollPane(tabla);
        scrollTabla.setBorder(BorderFactory.createLineBorder(EstiloCasino.DORADO, 1));
        scrollTabla.getViewport().setBackground(EstiloCasino.PANEL_TARJETA);
        cuerpo.add(scrollTabla, BorderLayout.CENTER);

        raiz.add(cuerpo, BorderLayout.CENTER);
        return raiz;
    }

    private JLabel crearValorTarjeta() {
        JLabel lbl = new JLabel("—", SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 24));
        lbl.setForeground(EstiloCasino.DORADO_CLARO);
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        return lbl;
    }

    private JPanel envolverTarjetaStat(String titulo, JLabel lblValor) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(EstiloCasino.PANEL_TARJETA);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 1),
                new EmptyBorder(14, 10, 14, 10)));

        JLabel lblTit = new JLabel(titulo, SwingConstants.CENTER);
        lblTit.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblTit.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblTit.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(lblTit);
        p.add(Box.createVerticalStrut(6));
        p.add(lblValor);
        return p;
    }

    // ==================== 6. OPCIONES ====================

    private JPanel construirPanelOpciones() {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(EstiloCasino.FONDO_OSCURO);

        JPanel barraTop = crearBarraSuperiorBase();
        EstiloCasino.BotonCasino btnVolver = EstiloCasino.BotonCasino.secundario("← Menú");
        btnVolver.setPreferredSize(new Dimension(110, 34));
        btnVolver.addActionListener(e -> mostrarPantalla(CARD_MENU));
        barraTop.add(btnVolver, BorderLayout.WEST);

        JLabel lblTit = new JLabel("OPCIONES DEL JUEGO", SwingConstants.CENTER);
        lblTit.setFont(new Font(Font.SERIF, Font.BOLD, 20));
        lblTit.setForeground(EstiloCasino.DORADO_CLARO);
        barraTop.add(lblTit, BorderLayout.CENTER);

        JLabel hueco = new JLabel();
        hueco.setPreferredSize(new Dimension(110, 34));
        barraTop.add(hueco, BorderLayout.EAST);
        raiz.add(barraTop, BorderLayout.NORTH);

        EstiloCasino.PanelTapete centro = new EstiloCasino.PanelTapete();
        centro.setLayout(new GridBagLayout());

        JPanel tarjeta = new JPanel();
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBackground(new Color(14, 26, 20, 232));
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 2),
                new EmptyBorder(26, 36, 26, 36)));

        JLabel lblAutoTit = new JLabel("CONFIGURACIÓN DEL MODO AUTOMÁTICO");
        lblAutoTit.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblAutoTit.setForeground(EstiloCasino.DORADO_CLARO);
        lblAutoTit.setAlignmentX(Component.LEFT_ALIGNMENT);

        chkAutoDefecto = new JCheckBox("Activar Modo Automático al entrar en la mesa");
        chkAutoDefecto.setOpaque(false);
        chkAutoDefecto.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        chkAutoDefecto.setFont(new Font("SansSerif", Font.PLAIN, 13));
        chkAutoDefecto.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkAutoDefecto.addActionListener(e -> panelMesa.setModoAutoActivo(chkAutoDefecto.isSelected()));

        JPanel filaUmbral = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filaUmbral.setOpaque(false);
        filaUmbral.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblUmbral = new JLabel("Plantarse automáticamente a partir de:  ");
        lblUmbral.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lblUmbral.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cmbUmbralAuto = new JComboBox<>(new Integer[]{15, 16, 17, 18, 19});
        cmbUmbralAuto.setSelectedItem(17);
        filaUmbral.add(lblUmbral);
        filaUmbral.add(cmbUmbralAuto);

        JLabel lblCosmTit = new JLabel("PERSONALIZACIÓN EQUIPADA");
        lblCosmTit.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblCosmTit.setForeground(EstiloCasino.DORADO_CLARO);
        lblCosmTit.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblResumenCosmeticos = new JLabel("Tapete: Verde Esmeralda  ·  Reverso: Azul Clásico");
        lblResumenCosmeticos.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblResumenCosmeticos.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblResumenCosmeticos.setAlignmentX(Component.LEFT_ALIGNMENT);

        EstiloCasino.BotonCasino btnIrTienda = EstiloCasino.BotonCasino.primario("Abrir Tienda y Personalización");
        Dimension dimBtn = new Dimension(250, 38);
        btnIrTienda.setPreferredSize(dimBtn);
        btnIrTienda.setMaximumSize(dimBtn);
        btnIrTienda.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnIrTienda.addActionListener(e -> {
            if (onAbrirTienda != null) onAbrirTienda.run();
        });

        JLabel lblReglas = new JLabel("<html><b>Reglas de la Mesa:</b><br>"
                + "• Arrastra fichas al círculo dorado (o haz clic sobre ellas) y pulsa el mazo brillante para repartir.<br>"
                + "• Blackjack natural paga 3:2. El crupier roba hasta alcanzar 17.<br>"
                + "• Puedes doblar la apuesta (x2) con tus dos cartas iniciales.<br>"
                + "• En Torneos Multijugador todos inician con las mismas fichas y el 1º al agotarse el tiempo se lleva el bote.</html>");
        lblReglas.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        lblReglas.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblReglas.setAlignmentX(Component.LEFT_ALIGNMENT);

        tarjeta.add(lblAutoTit);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(chkAutoDefecto);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(filaUmbral);
        tarjeta.add(Box.createVerticalStrut(22));
        tarjeta.add(lblCosmTit);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(lblResumenCosmeticos);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(btnIrTienda);
        tarjeta.add(Box.createVerticalStrut(22));
        tarjeta.add(lblReglas);

        centro.add(tarjeta);
        raiz.add(centro, BorderLayout.CENTER);
        return raiz;
    }

    private void actualizarResumenOpciones() {
        ItemTienda tap = CatalogoTienda.getItem(tapeteEquipado);
        ItemTienda rev = CatalogoTienda.getItem(reversoEquipado);
        ItemTienda emb = CatalogoTienda.getItem(emblemaEquipado);
        lblResumenCosmeticos.setText("Tapete: " + (tap != null ? tap.getNombre() : "-")
                + "   ·   Reverso: " + (rev != null ? rev.getNombre() : "-")
                + "   ·   Emblema: " + (emb != null ? emb.getNombre() : "-"));
    }

    // ==================== UTILIDADES Y ACTUALIZACIÓN ====================

    private JPanel crearBarraSuperiorBase() {
        JPanel barra = new JPanel(new BorderLayout(12, 0));
        barra.setBackground(EstiloCasino.MADERA_OSCURA);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, EstiloCasino.DORADO),
                new EmptyBorder(10, 16, 10, 16)));
        return barra;
    }

    private JLabel crearPildoraSaldo(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        lbl.setForeground(EstiloCasino.DORADO_CLARO);
        lbl.setOpaque(true);
        lbl.setBackground(new Color(18, 36, 25));
        lbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 1),
                new EmptyBorder(5, 14, 5, 14)));
        return lbl;
    }

    public void mostrarPantalla(String card) {
        SwingUtilities.invokeLater(() -> cardLayout.show(contenedorCards, card));
    }

    public void configurarSesion(String usuario, int saldo) {
        SwingUtilities.invokeLater(() -> {
            this.usuarioActual = usuario;
            this.saldoReal = saldo;
            refrescarCabecerasPerfil();
            mostrarPantalla(CARD_MENU);
        });
    }

    public void actualizarPerfilCompleto(int saldo, String tapeteId, String reversoId,
            String emblemaId, String inventarioCsv) {
        SwingUtilities.invokeLater(() -> {
            this.saldoReal = saldo;
            this.tapeteEquipado = tapeteId;
            this.reversoEquipado = reversoId;
            this.emblemaEquipado = emblemaId;

            this.inventario.clear();
            if (inventarioCsv != null && !inventarioCsv.trim().isEmpty()) {
                for (String id : inventarioCsv.split(",")) {
                    if (!id.trim().isEmpty()) {
                        this.inventario.add(id.trim());
                    }
                }
            }

            // Aplicar tapete equipado a Menú y Mesa
            ItemTienda itemTapete = CatalogoTienda.getItem(tapeteEquipado);
            if (itemTapete != null) {
                fondoMenu.setColores(itemTapete.getColorCentro(), itemTapete.getColorBorde());
                panelMesa.aplicarTapete(itemTapete.getColorCentro(), itemTapete.getColorBorde());
            }

            // Aplicar reverso equipado en GestorCartas y refrescar el mazo
            ItemTienda itemReverso = CatalogoTienda.getItem(reversoEquipado);
            if (itemReverso != null && itemReverso.getClaveRecurso() != null) {
                GestorCartas.setReversoActual(itemReverso.getClaveRecurso());
                panelMesa.refrescarReverso();
            }

            refrescarCabecerasPerfil();
            reconstruirGridTienda();
            actualizarResumenOpciones();
        });
    }

    public void actualizarSaldoReal(int nuevoSaldo) {
        SwingUtilities.invokeLater(() -> {
            this.saldoReal = nuevoSaldo;
            refrescarCabecerasPerfil();
            reconstruirGridTienda();
        });
    }

    private void refrescarCabecerasPerfil() {
        ItemTienda itemEmb = CatalogoTienda.getItem(emblemaEquipado);
        String simb = (itemEmb != null && itemEmb.getClaveRecurso() != null && !itemEmb.getClaveRecurso().isEmpty())
                ? itemEmb.getClaveRecurso() + "  " : "";

        lblUsuarioMenu.setText(simb + usuarioActual);
        String textoSaldo = "Fichas: " + saldoReal;
        lblSaldoMenu.setText(textoSaldo);
        lblSaldoTorneos.setText(textoSaldo);
        lblSaldoTienda.setText(textoSaldo);
    }

    public void actualizarEstadoSalas(String payloadSalas) {
        SwingUtilities.invokeLater(() -> {
            if (payloadSalas == null || payloadSalas.trim().isEmpty()) return;
            for (String entrada : payloadSalas.split(";")) {
                String[] c = entrada.split(":", -1);
                if (c.length < 5) continue;
                String id = c[0];
                String jug = c[1];
                String max = c[2];
                boolean enCurso = "1".equals(c[3]);
                int seg = 0;
                try { seg = Integer.parseInt(c[4]); } catch (NumberFormatException ignored) {}

                JLabel lbl = labelsEstadoSala.get(id);
                EstiloCasino.BotonCasino btn = botonesUnirseSala.get(id);
                if (lbl != null) {
                    if (enCurso) {
                        lbl.setText(String.format("En curso (%02d:%02d restantes)", seg / 60, seg % 60));
                        lbl.setForeground(new Color(255, 165, 110));
                    } else {
                        lbl.setText(jug + "/" + max + " jugadores en espera");
                        lbl.setForeground(new Color(125, 228, 158));
                    }
                }
                if (btn != null) {
                    btn.setEnabled(!enCurso);
                }
            }
        });
    }

    public void mostrarEsperaTorneo(String nombreSala, int jugadores, int max, int cuentaAtras, String nombres) {
        SwingUtilities.invokeLater(() -> {
            lblEsperaSalaTitulo.setText("SALA DE ESPERA — " + nombreSala.toUpperCase());
            lblEsperaContador.setText("Jugadores listos: " + jugadores + " / " + max);
            lblEsperaJugadores.setText("En sala: " + (nombres.isEmpty() ? "-" : nombres));
            if (cuentaAtras > 0) {
                lblEsperaCuentaAtras.setText("¡El torneo comienza en " + cuentaAtras + " s!");
            } else {
                lblEsperaCuentaAtras.setText("Esperando al menos 2 jugadores para empezar...");
            }
            cardLayout.show(contenedorCards, CARD_ESPERA_TORNEO);
        });
    }

    public void mostrarEstadisticasPersonales(String textoStats) {
        SwingUtilities.invokeLater(() -> {
            if (textoStats == null) return;
            String[] segmentos = textoStats.split("\\|");
            String fichas = "-", jugadas = "-", ganadas = "-", empatadas = "0", perdidas = "0", pct = "-";
            for (String seg : segmentos) {
                String s = seg.trim();
                if (s.startsWith("Fichas:")) fichas = s.substring(7).trim();
                else if (s.startsWith("Jugadas:")) jugadas = s.substring(8).trim();
                else if (s.startsWith("Ganadas:")) ganadas = s.substring(8).trim();
                else if (s.startsWith("Empatadas:")) empatadas = s.substring(10).trim();
                else if (s.startsWith("Perdidas:")) perdidas = s.substring(9).trim();
                else if (s.startsWith("% Victorias:")) pct = s.substring(12).trim();
            }

            lblStatFichas.setText(fichas);
            lblStatJugadas.setText(jugadas);
            lblStatGanadas.setText(ganadas);
            lblStatEmpPerd.setText(empatadas + " / " + perdidas);
            lblStatPorcentaje.setText(pct);
        });
    }

    public void mostrarRankingGlobal(String textoRanking) {
        SwingUtilities.invokeLater(() -> {
            modeloRanking.setRowCount(0);
            if (textoRanking == null) return;

            Pattern patron = Pattern.compile("^(\\d+)\\.\\s+(.+?)\\s+-\\s+Fichas:\\s+(\\d+)\\s+-\\s+([\\d.,]+%)\\s+victorias\\s+\\((.+?)\\)$");
            for (String linea : textoRanking.split("\\r?\\n")) {
                Matcher m = patron.matcher(linea.trim());
                if (m.matches()) {
                    modeloRanking.addRow(new Object[]{
                        "#" + m.group(1),
                        m.group(2),
                        m.group(3),
                        m.group(4),
                        m.group(5)
                    });
                }
            }
        });
    }

    // --- GETTERS Y CALLBACKS ---

    public PanelMesaJuego getPanelMesa() { return panelMesa; }
    public int getSaldoReal() { return saldoReal; }
    public String getUsuarioActual() { return usuarioActual; }
    public boolean isAutoDefectoActivo() { return chkAutoDefecto.isSelected(); }
    public int getUmbralModoAuto() {
        Integer v = (Integer) cmbUmbralAuto.getSelectedItem();
        return v != null ? v : 17;
    }

    public void setOnEntrarSolo(Runnable r) { this.onEntrarSolo = r; }
    public void setOnAbrirTorneos(Runnable r) { this.onAbrirTorneos = r; }
    public void setOnUnirseTorneo(Consumer<String> c) { this.onUnirseTorneo = c; }
    public void setOnCancelarEsperaTorneo(Runnable r) { this.onCancelarEsperaTorneo = r; }
    public void setOnAbrirTienda(Runnable r) { this.onAbrirTienda = r; }
    public void setOnComprarItem(Consumer<String> c) { this.onComprarItem = c; }
    public void setOnEquiparItem(Consumer<String> c) { this.onEquiparItem = c; }
    public void setOnReclamarBono(Runnable r) { this.onReclamarBono = r; }
    public void setOnAbrirEstadisticas(Runnable r) { this.onAbrirEstadisticas = r; }
    public void setOnCerrarSesion(Runnable r) { this.onCerrarSesion = r; }
}