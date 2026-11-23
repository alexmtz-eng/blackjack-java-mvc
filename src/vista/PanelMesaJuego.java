package vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Panel principal de la mesa de juego de Casino Blackjack.
 * Integra el tapete personalizable, las cartas del crupier y jugador con puntuación
 * dual exacta para Ases, bandeja de fichas arrastrables hacia el círculo de apuesta,
 * botones de ALL-IN y Retirar, mazo brillante clicable para repartir y marcador lateral
 * en vivo para torneos contrarreloj.
 *
 * @author Alejandro Martínez Torres
 * @version 1.1
 * @since 2026-11-23
 */
public class PanelMesaJuego extends JPanel {

    private static final long serialVersionUID = 1L;

    // --- CAPA TRANSPARENTE (GLASSPANE) PARA ARRASTRE FLUIDO DE FICHAS ---
    public static class CapaArrastre extends JComponent {
        private static final long serialVersionUID = 1L;

        private int valorFicha = 0;
        private Point posicion = null;
        private static final int DIAMETRO_ARRASTRE = 58;

        public CapaArrastre() {
            setOpaque(false);
        }

        public void iniciarOActualizar(int valor, Point punto) {
            this.valorFicha = valor;
            this.posicion = punto;
            if (!isVisible()) setVisible(true);
            repaint();
        }

        public void finalizar() {
            this.valorFicha = 0;
            this.posicion = null;
            setVisible(false);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (valorFicha <= 0 || posicion == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            int x = posicion.x - DIAMETRO_ARRASTRE / 2;
            int y = posicion.y - DIAMETRO_ARRASTRE / 2;
            FichaCasino.dibujarFicha(g2, x, y, DIAMETRO_ARRASTRE, valorFicha, true, true);
            g2.dispose();
        }
    }

    // --- CÍRCULO DE APUESTA SOBRE EL TAPETE ---
    private class ZonaApuesta extends JComponent {
        private static final long serialVersionUID = 1L;

        private boolean resaltadoDrop = false;
        private static final int DIAM_CIRCULO = 92;

        ZonaApuesta() {
            Dimension dim = new Dimension(156, 126);
            setPreferredSize(dim);
            setMinimumSize(dim);
            setMaximumSize(dim);
            setOpaque(false);
            setToolTipText("Arrastra aquí tus fichas (clic para retirar la última ficha)");

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!enMano && !fichasEnMesa.isEmpty()) {
                        if (SwingUtilities.isRightMouseButton(e)) {
                            limpiarApuestaPendiente();
                        } else {
                            retirarUltimaFicha();
                        }
                    }
                }
            });
        }

        void setResaltadoDrop(boolean resaltado) {
            if (this.resaltadoDrop != resaltado) {
                this.resaltadoDrop = resaltado;
                repaint();
            }
        }

        boolean contienePuntoDrop(Point p) {
            double cx = getWidth() / 2.0;
            double cy = 50.0;
            double dx = p.x - cx;
            double dy = p.y - cy;
            return Math.hypot(dx, dy) <= (DIAM_CIRCULO / 2.0 + 24.0);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getWidth() / 2;
            int cy = 50;
            int x = cx - DIAM_CIRCULO / 2;
            int y = cy - DIAM_CIRCULO / 2;

            // Fondo translúcido del círculo de apuesta
            g2.setColor(resaltadoDrop ? new Color(248, 218, 125, 65) : new Color(0, 0, 0, 55));
            g2.fill(new Ellipse2D.Float(x, y, DIAM_CIRCULO, DIAM_CIRCULO));

            // Aro exterior dorado (continuo si está resaltado o apostado, discontinuo si está vacío)
            g2.setColor(resaltadoDrop ? EstiloCasino.DORADO_CLARO : new Color(218, 176, 72, 185));
            if (fichasEnMesa.isEmpty() && !resaltadoDrop) {
                float[] dash = {7f, 5f};
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
            } else {
                g2.setStroke(new BasicStroke(resaltadoDrop ? 3.2f : 2.2f));
            }
            g2.draw(new Ellipse2D.Float(x, y, DIAM_CIRCULO, DIAM_CIRCULO));

            // Contenido del círculo: texto guía o pila de fichas
            if (fichasEnMesa.isEmpty()) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(new Color(245, 238, 210, 195));
                String l1 = "ARRASTRA";
                String l2 = "TUS FICHAS";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(l1, cx - fm.stringWidth(l1) / 2, cy - 2);
                g2.drawString(l2, cx - fm.stringWidth(l2) / 2, cy + 12);
            } else {
                int diamPila = 48;
                int maxVisibles = Math.min(fichasEnMesa.size(), 6);
                int inicio = fichasEnMesa.size() - maxVisibles;
                for (int i = 0; i < maxVisibles; i++) {
                    int val = fichasEnMesa.get(inicio + i);
                    int fx = cx - diamPila / 2;
                    int fy = cy - diamPila / 2 + 6 - (i * 3);
                    FichaCasino.dibujarFicha(g2, fx, fy, diamPila, val, true, false);
                }
            }

            // Etiqueta inferior con la apuesta actual
            String textoApuesta = apuestaPendiente > 0
                    ? "APUESTA: " + apuestaPendiente
                    : "SIN APUESTA";
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(textoApuesta);
            int pillW = tw + 18;
            int pillX = cx - pillW / 2;
            int pillY = getHeight() - 23;

            g2.setColor(new Color(14, 24, 18, 210));
            g2.fill(new RoundRectangle2D.Float(pillX, pillY, pillW, 21, 12, 12));
            g2.setColor(apuestaPendiente > 0 ? EstiloCasino.DORADO : new Color(130, 145, 136));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Float(pillX, pillY, pillW, 21, 12, 12));

            g2.setColor(apuestaPendiente > 0 ? EstiloCasino.DORADO_CLARO : EstiloCasino.TEXTO_SECUNDARIO);
            g2.drawString(textoApuesta, cx - tw / 2, pillY + 15);

            g2.dispose();
        }
    }

    // --- COMPONENTES DE LA MESA ---
    private final EstiloCasino.PanelTapete panelTapete;
    private final EstiloCasino.BotonCasino btnVolverMenu;
    private final JLabel lblModoTitulo;
    private final JLabel lblSaldoTop;

    private final JLabel lblPuntosCrupier;
    private final JPanel panelCartasCrupier;

    private final JLabel lblBannerEstado;
    private final ZonaApuesta zonaApuesta;
    private final EstiloCasino.BotonCasino btnAllIn;
    private final EstiloCasino.BotonCasino btnLimpiarApuesta;
    private final EstiloCasino.MazoBrillante mazoBrillante;

    private final JLabel lblPuntosJugador;
    private final JPanel panelCartasJugador;

    private final EstiloCasino.BotonCasino btnPedir;
    private final EstiloCasino.BotonCasino btnPlantarse;
    private final EstiloCasino.BotonCasino btnDoblar;
    private final JCheckBox chkModoAuto;

    private final List<FichaCasino> fichasBandeja = new ArrayList<>();

    // --- PANEL LATERAL DE TORNEO (DERECHA) ---
    private final JPanel panelLateralTorneo;
    private final JLabel lblNombreTorneo;
    private final JLabel lblCronometroTorneo;
    private final JLabel lblPremioTorneo;
    private final JPanel panelListaMarcador;

    // --- ESTADO INTERNO ---
    private String nombreUsuario = "";
    private boolean modoTorneo = false;
    private int saldoDisponible = 100;
    private int apuestaPendiente = 0;
    private final List<Integer> fichasEnMesa = new ArrayList<>();
    private boolean enMano = false;
    private boolean esMiTurno = false;
    private boolean puedeDoblar = false;
    private int puntosJugadorActuales = 0;

    // Estado de arrastre
    private int valorArrastrando = 0;
    private Point puntoPresionInicial = null;
    private boolean seArrastro = false;

    // Callbacks hacia ClienteBlackjack
    private Runnable onVolverMenu;
    private IntConsumer onApostar;
    private Runnable onPedir;
    private Runnable onPlantarse;
    private Runnable onDoblar;
    private Runnable onCambioModoAuto;

    public PanelMesaJuego() {
        setLayout(new BorderLayout());
        setBackground(EstiloCasino.FONDO_OSCURO);

        // === 1. BARRA SUPERIOR ===
        JPanel barraSuperior = new JPanel(new BorderLayout(12, 0));
        barraSuperior.setBackground(EstiloCasino.MADERA_OSCURA);
        barraSuperior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, EstiloCasino.DORADO),
                new EmptyBorder(8, 14, 8, 14)));

        btnVolverMenu = EstiloCasino.BotonCasino.secundario("← Menú");
        btnVolverMenu.setPreferredSize(new Dimension(110, 34));
        btnVolverMenu.addActionListener(e -> {
            if (onVolverMenu != null) onVolverMenu.run();
        });
        barraSuperior.add(btnVolverMenu, BorderLayout.WEST);

        lblModoTitulo = new JLabel("MODO INDIVIDUAL — BLACKJACK", SwingConstants.CENTER);
        lblModoTitulo.setFont(new Font(Font.SERIF, Font.BOLD, 18));
        lblModoTitulo.setForeground(EstiloCasino.DORADO_CLARO);
        barraSuperior.add(lblModoTitulo, BorderLayout.CENTER);

        lblSaldoTop = new JLabel("Fichas: 100");
        lblSaldoTop.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblSaldoTop.setForeground(EstiloCasino.DORADO_CLARO);
        lblSaldoTop.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 1),
                new EmptyBorder(4, 14, 4, 14)));
        lblSaldoTop.setOpaque(true);
        lblSaldoTop.setBackground(new Color(18, 36, 25));
        barraSuperior.add(lblSaldoTop, BorderLayout.EAST);

        add(barraSuperior, BorderLayout.NORTH);

        // === 2. TAPETE CENTRAL ===
        panelTapete = new EstiloCasino.PanelTapete();
        panelTapete.setLayout(new BorderLayout(8, 4));
        panelTapete.setBorder(new EmptyBorder(10, 22, 8, 22));

        // 2A. ZONA CRUPIER
        JPanel zonaCrupier = new JPanel(new BorderLayout(0, 4));
        zonaCrupier.setOpaque(false);

        lblPuntosCrupier = crearInsigniaPuntos("CRUPIER — 0");
        JPanel wrapCrupierLbl = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapCrupierLbl.setOpaque(false);
        wrapCrupierLbl.add(lblPuntosCrupier);
        zonaCrupier.add(wrapCrupierLbl, BorderLayout.NORTH);

        panelCartasCrupier = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        panelCartasCrupier.setOpaque(false);
        panelCartasCrupier.setPreferredSize(new Dimension(520, GestorCartas.ALTO_CARTA + 6));
        zonaCrupier.add(panelCartasCrupier, BorderLayout.CENTER);

        panelTapete.add(zonaCrupier, BorderLayout.NORTH);

        // 2B. FRANJA INTERMEDIA: BOTONES APUESTA + CÍRCULO + MAZO BRILLANTE
        JPanel zonaMedia = new JPanel(new BorderLayout(10, 4));
        zonaMedia.setOpaque(false);

        lblBannerEstado = new JLabel("Arrastra tus fichas al círculo y pulsa el mazo para repartir", SwingConstants.CENTER);
        lblBannerEstado.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblBannerEstado.setForeground(EstiloCasino.DORADO_CLARO);
        lblBannerEstado.setOpaque(true);
        lblBannerEstado.setBackground(new Color(10, 22, 16, 175));
        lblBannerEstado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 176, 72, 140), 1),
                new EmptyBorder(5, 16, 5, 16)));
        JPanel wrapBanner = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapBanner.setOpaque(false);
        wrapBanner.add(lblBannerEstado);
        zonaMedia.add(wrapBanner, BorderLayout.NORTH);

        JPanel filaCentro = new JPanel(new GridBagLayout());
        filaCentro.setOpaque(false);

        JPanel panelBotonesApuesta = new JPanel();
        panelBotonesApuesta.setOpaque(false);
        panelBotonesApuesta.setLayout(new BoxLayout(panelBotonesApuesta, BoxLayout.Y_AXIS));

        Dimension dimBtnAp = new Dimension(114, 34);

        btnAllIn = EstiloCasino.BotonCasino.primario("ALL-IN");
        btnAllIn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnAllIn.setPreferredSize(dimBtnAp);
        btnAllIn.setMaximumSize(dimBtnAp);
        btnAllIn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnAllIn.addActionListener(e -> hacerAllIn());

        btnLimpiarApuesta = EstiloCasino.BotonCasino.secundario("Retirar");
        btnLimpiarApuesta.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnLimpiarApuesta.setPreferredSize(dimBtnAp);
        btnLimpiarApuesta.setMaximumSize(dimBtnAp);
        btnLimpiarApuesta.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLimpiarApuesta.setEnabled(false);
        btnLimpiarApuesta.addActionListener(e -> limpiarApuestaPendiente());

        panelBotonesApuesta.add(btnAllIn);
        panelBotonesApuesta.add(Box.createVerticalStrut(10));
        panelBotonesApuesta.add(btnLimpiarApuesta);

        zonaApuesta = new ZonaApuesta();
        mazoBrillante = new EstiloCasino.MazoBrillante();
        mazoBrillante.setAccionAlPulsar(this::confirmarApuestaYRepartir);

        JPanel parejaCentro = new JPanel(new FlowLayout(FlowLayout.CENTER, 32, 0));
        parejaCentro.setOpaque(false);
        parejaCentro.add(panelBotonesApuesta);
        parejaCentro.add(zonaApuesta);
        parejaCentro.add(mazoBrillante);
        filaCentro.add(parejaCentro);

        zonaMedia.add(filaCentro, BorderLayout.CENTER);
        panelTapete.add(zonaMedia, BorderLayout.CENTER);

        // 2C. ZONA JUGADOR
        JPanel zonaJugador = new JPanel(new BorderLayout(0, 4));
        zonaJugador.setOpaque(false);

        panelCartasJugador = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        panelCartasJugador.setOpaque(false);
        panelCartasJugador.setPreferredSize(new Dimension(520, GestorCartas.ALTO_CARTA + 6));
        zonaJugador.add(panelCartasJugador, BorderLayout.CENTER);

        lblPuntosJugador = crearInsigniaPuntos("TU MANO — 0");
        JPanel wrapJugadorLbl = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapJugadorLbl.setOpaque(false);
        wrapJugadorLbl.add(lblPuntosJugador);
        zonaJugador.add(wrapJugadorLbl, BorderLayout.SOUTH);

        panelTapete.add(zonaJugador, BorderLayout.SOUTH);

        add(panelTapete, BorderLayout.CENTER);

        // === 3. ZONA INFERIOR: CONTROLES DE JUGADA + BANDEJA DE FICHAS ===
        JPanel panelInferior = new JPanel(new BorderLayout(0, 6));
        panelInferior.setBackground(EstiloCasino.MADERA_OSCURA);
        panelInferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, EstiloCasino.DORADO),
                new EmptyBorder(8, 12, 10, 12)));

        JPanel barraAcciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 2));
        barraAcciones.setOpaque(false);

        btnPedir = EstiloCasino.BotonCasino.primario("Pedir Carta");
        btnPedir.setPreferredSize(new Dimension(138, 36));
        btnPedir.setEnabled(false);
        btnPedir.addActionListener(e -> {
            if (onPedir != null) onPedir.run();
        });

        btnPlantarse = EstiloCasino.BotonCasino.peligro("Plantarse");
        btnPlantarse.setPreferredSize(new Dimension(138, 36));
        btnPlantarse.setEnabled(false);
        btnPlantarse.addActionListener(e -> {
            if (onPlantarse != null) onPlantarse.run();
        });

        btnDoblar = EstiloCasino.BotonCasino.secundario("Doblar (x2)");
        btnDoblar.setPreferredSize(new Dimension(132, 36));
        btnDoblar.setEnabled(false);
        btnDoblar.addActionListener(e -> {
            if (onDoblar != null) onDoblar.run();
        });

        chkModoAuto = new JCheckBox("Modo Automático");
        chkModoAuto.setOpaque(false);
        chkModoAuto.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        chkModoAuto.setFont(new Font("SansSerif", Font.BOLD, 12));
        chkModoAuto.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chkModoAuto.addActionListener(e -> {
            refrescarBotonesJugada();
            if (onCambioModoAuto != null) onCambioModoAuto.run();
        });

        barraAcciones.add(btnPedir);
        barraAcciones.add(btnPlantarse);
        barraAcciones.add(btnDoblar);
        barraAcciones.add(Box.createHorizontalStrut(12));
        barraAcciones.add(chkModoAuto);
        panelInferior.add(barraAcciones, BorderLayout.NORTH);

        JPanel bandejaFichas = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        bandejaFichas.setOpaque(false);

        for (int valor : FichaCasino.VALORES_DISPONIBLES) {
            FichaCasino ficha = new FichaCasino(valor, 54);
            instalarArrastreFicha(ficha);
            fichasBandeja.add(ficha);
            bandejaFichas.add(ficha);
        }
        panelInferior.add(bandejaFichas, BorderLayout.CENTER);

        add(panelInferior, BorderLayout.SOUTH);

        // === 4. PANEL LATERAL DERECHO (MARCADOR DE TORNEO EN VIVO) ===
        panelLateralTorneo = new JPanel(new BorderLayout(0, 10));
        panelLateralTorneo.setPreferredSize(new Dimension(245, 0));
        panelLateralTorneo.setBackground(new Color(14, 24, 19));
        panelLateralTorneo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 2, 0, 0, EstiloCasino.DORADO),
                new EmptyBorder(14, 12, 14, 12)));

        JPanel cabTorneo = new JPanel();
        cabTorneo.setOpaque(false);
        cabTorneo.setLayout(new BoxLayout(cabTorneo, BoxLayout.Y_AXIS));

        lblNombreTorneo = new JLabel("MESA BRONCE", SwingConstants.CENTER);
        lblNombreTorneo.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        lblNombreTorneo.setForeground(EstiloCasino.DORADO_CLARO);
        lblNombreTorneo.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblCronometroTorneo = new JLabel("02:00", SwingConstants.CENTER);
        lblCronometroTorneo.setFont(new Font("Monospaced", Font.BOLD, 34));
        lblCronometroTorneo.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lblCronometroTorneo.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblPremioTorneo = new JLabel("Premio 1º: 500 fichas", SwingConstants.CENTER);
        lblPremioTorneo.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPremioTorneo.setForeground(EstiloCasino.DORADO);
        lblPremioTorneo.setAlignmentX(Component.CENTER_ALIGNMENT);

        cabTorneo.add(lblNombreTorneo);
        cabTorneo.add(Box.createVerticalStrut(6));
        cabTorneo.add(lblCronometroTorneo);
        cabTorneo.add(Box.createVerticalStrut(4));
        cabTorneo.add(lblPremioTorneo);
        panelLateralTorneo.add(cabTorneo, BorderLayout.NORTH);

        JPanel contMarcador = new JPanel(new BorderLayout(0, 6));
        contMarcador.setOpaque(false);
        JLabel lblTitClasif = new JLabel("CLASIFICACIÓN EN VIVO");
        lblTitClasif.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblTitClasif.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        contMarcador.add(lblTitClasif, BorderLayout.NORTH);

        panelListaMarcador = new JPanel();
        panelListaMarcador.setOpaque(false);
        panelListaMarcador.setLayout(new BoxLayout(panelListaMarcador, BoxLayout.Y_AXIS));
        contMarcador.add(panelListaMarcador, BorderLayout.CENTER);

        panelLateralTorneo.add(contMarcador, BorderLayout.CENTER);
        panelLateralTorneo.setVisible(false);

        add(panelLateralTorneo, BorderLayout.EAST);
    }

    // ==================== LÓGICA DE ARRASTRE DE FICHAS ====================

    private void instalarArrastreFicha(FichaCasino ficha) {
        MouseAdapter adaptador = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                if (enMano || !ficha.isHabilitada()) return;
                if (apuestaPendiente + ficha.getValor() > saldoDisponible) return;

                valorArrastrando = ficha.getValor();
                puntoPresionInicial = e.getPoint();
                seArrastro = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (valorArrastrando <= 0 || puntoPresionInicial == null) return;

                if (!seArrastro && puntoPresionInicial.distance(e.getPoint()) > 5.0) {
                    seArrastro = true;
                }
                if (!seArrastro) return;

                CapaArrastre capa = obtenerCapaArrastre();
                if (capa != null) {
                    Point pGlass = SwingUtilities.convertPoint(ficha, e.getPoint(), capa);
                    capa.iniciarOActualizar(valorArrastrando, pGlass);
                }

                Point pZona = SwingUtilities.convertPoint(ficha, e.getPoint(), zonaApuesta);
                zonaApuesta.setResaltadoDrop(zonaApuesta.contienePuntoDrop(pZona));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (valorArrastrando <= 0) return;

                int valor = valorArrastrando;
                boolean fueArrastre = seArrastro;
                valorArrastrando = 0;
                puntoPresionInicial = null;
                seArrastro = false;

                CapaArrastre capa = obtenerCapaArrastre();
                if (capa != null) capa.finalizar();
                zonaApuesta.setResaltadoDrop(false);

                if (enMano) return;

                if (!fueArrastre) {
                    anadirFichaAApuesta(valor);
                } else {
                    Point pZona = SwingUtilities.convertPoint(ficha, e.getPoint(), zonaApuesta);
                    if (zonaApuesta.contienePuntoDrop(pZona)) {
                        anadirFichaAApuesta(valor);
                    }
                }
            }
        };

        ficha.addMouseListener(adaptador);
        ficha.addMouseMotionListener(adaptador);
    }

    private CapaArrastre obtenerCapaArrastre() {
        JRootPane root = SwingUtilities.getRootPane(this);
        if (root != null && root.getGlassPane() instanceof CapaArrastre) {
            return (CapaArrastre) root.getGlassPane();
        }
        return null;
    }

    private void anadirFichaAApuesta(int valor) {
        if (enMano || apuestaPendiente + valor > saldoDisponible) return;
        fichasEnMesa.add(valor);
        apuestaPendiente += valor;
        refrescarEstadoApuestas();
    }

    private void retirarUltimaFicha() {
        if (enMano || fichasEnMesa.isEmpty()) return;
        int ultima = fichasEnMesa.remove(fichasEnMesa.size() - 1);
        apuestaPendiente = Math.max(0, apuestaPendiente - ultima);
        refrescarEstadoApuestas();
    }

    private void limpiarApuestaPendiente() {
        if (enMano) return;
        fichasEnMesa.clear();
        apuestaPendiente = 0;
        refrescarEstadoApuestas();
    }

    private void hacerAllIn() {
        if (enMano) return;
        int restante = saldoDisponible - apuestaPendiente;
        if (restante <= 0) return;

        int[] valores = FichaCasino.VALORES_DISPONIBLES;
        int porAnadir = restante;
        for (int i = valores.length - 1; i >= 0 && porAnadir > 0; i--) {
            int val = valores[i];
            while (porAnadir >= val) {
                fichasEnMesa.add(val);
                porAnadir -= val;
            }
        }
        apuestaPendiente = saldoDisponible;
        refrescarEstadoApuestas();
    }

    private void confirmarApuestaYRepartir() {
        if (enMano || apuestaPendiente <= 0 || onApostar == null) return;

        int cantidad = apuestaPendiente;
        enMano = true;
        mazoBrillante.setBrilloActivo(false);
        limpiarCartasVisuales();
        actualizarEstadoInterno("Repartiendo cartas...", EstiloCasino.DORADO_CLARO);
        refrescarEstadoApuestas();
        onApostar.accept(cantidad);
    }

    private void refrescarEstadoApuestas() {
        int restanteParaApostar = enMano ? saldoDisponible : Math.max(0, saldoDisponible - apuestaPendiente);
        String prefijo = modoTorneo ? "Torneo: " : "Fichas: ";
        lblSaldoTop.setText(prefijo + restanteParaApostar);

        for (FichaCasino ficha : fichasBandeja) {
            boolean puede = !enMano && (ficha.getValor() <= restanteParaApostar);
            ficha.setHabilitada(puede);
        }

        mazoBrillante.setBrilloActivo(!enMano && apuestaPendiente > 0);
        btnAllIn.setEnabled(!enMano && restanteParaApostar > 0);
        btnLimpiarApuesta.setEnabled(!enMano && apuestaPendiente > 0);
        zonaApuesta.setCursor(!enMano && !fichasEnMesa.isEmpty()
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor());
        zonaApuesta.repaint();
    }

    private void refrescarBotonesJugada() {
        boolean manual = esMiTurno && !chkModoAuto.isSelected();
        btnPedir.setEnabled(manual);
        btnPlantarse.setEnabled(manual);
        btnDoblar.setEnabled(manual && puedeDoblar);
    }

    private void limpiarCartasVisuales() {
        panelCartasCrupier.removeAll();
        panelCartasJugador.removeAll();
        lblPuntosCrupier.setText("CRUPIER — 0");
        lblPuntosJugador.setText("TU MANO — 0");
        panelCartasCrupier.revalidate();
        panelCartasCrupier.repaint();
        panelCartasJugador.revalidate();
        panelCartasJugador.repaint();
    }

    // ==================== API PÚBLICA (SEGURA PARA HILOS DE RED) ====================

    public void configurarModoSolo(String usuario, int saldo) {
        SwingUtilities.invokeLater(() -> {
            this.nombreUsuario = usuario;
            this.modoTorneo = false;
            this.saldoDisponible = saldo;
            this.enMano = false;
            this.esMiTurno = false;
            this.puedeDoblar = false;
            this.apuestaPendiente = 0;
            this.fichasEnMesa.clear();

            lblModoTitulo.setText("MODO INDIVIDUAL — BLACKJACK");
            btnVolverMenu.setText("← Menú");
            panelLateralTorneo.setVisible(false);

            limpiarCartasVisuales();
            actualizarEstadoInterno("Arrastra tus fichas al círculo y pulsa el mazo para repartir", EstiloCasino.DORADO_CLARO);
            refrescarBotonesJugada();
            refrescarEstadoApuestas();
        });
    }

    public void configurarModoTorneo(String usuario, String nombreSala, int segundos, int fichasIniciales, int premio) {
        SwingUtilities.invokeLater(() -> {
            this.nombreUsuario = usuario;
            this.modoTorneo = true;
            this.saldoDisponible = fichasIniciales;
            this.enMano = false;
            this.esMiTurno = false;
            this.puedeDoblar = false;
            this.apuestaPendiente = 0;
            this.fichasEnMesa.clear();

            lblModoTitulo.setText("TORNEO CONTRARRELOJ — " + nombreSala.toUpperCase());
            btnVolverMenu.setText("← Abandonar");
            lblNombreTorneo.setText(nombreSala.toUpperCase());
            lblPremioTorneo.setText("Premio 1º: " + premio + " fichas");
            actualizarRelojInterno(segundos);
            panelLateralTorneo.setVisible(true);

            limpiarCartasVisuales();
            actualizarEstadoInterno("¡Torneo en marcha! Arrastra fichas y juega rápido contra el reloj", EstiloCasino.DORADO_CLARO);
            refrescarBotonesJugada();
            refrescarEstadoApuestas();
        });
    }

    public void aplicarTapete(Color centro, Color borde) {
        SwingUtilities.invokeLater(() -> panelTapete.setColores(centro, borde));
    }

    public void refrescarReverso() {
        SwingUtilities.invokeLater(() -> mazoBrillante.repaint());
    }

    public void actualizarSaldo(int nuevoSaldo) {
        SwingUtilities.invokeLater(() -> {
            this.saldoDisponible = nuevoSaldo;
            refrescarEstadoApuestas();
        });
    }

    public void actualizarEstado(String texto) {
        actualizarEstado(texto, EstiloCasino.DORADO_CLARO);
    }

    public void actualizarEstado(String texto, Color color) {
        SwingUtilities.invokeLater(() -> actualizarEstadoInterno(texto, color));
    }

    private void actualizarEstadoInterno(String texto, Color color) {
        lblBannerEstado.setText(texto);
        lblBannerEstado.setForeground(color);
    }

    public void actualizarMesa(String cartasJugador, int ptsJugador, String cartasCrupier, int ptsCrupier) {
        SwingUtilities.invokeLater(() -> {
            this.puntosJugadorActuales = ptsJugador;

            pintarCartas(panelCartasCrupier, cartasCrupier);
            lblPuntosCrupier.setText("CRUPIER — " + ptsCrupier);

            pintarCartas(panelCartasJugador, cartasJugador);
            String textoJugador = formatearPuntosDual(cartasJugador, ptsJugador);
            lblPuntosJugador.setText("TU MANO — " + textoJugador);
        });
    }

    public void setTurnoActivo(boolean activo, boolean permitirDoblar) {
        SwingUtilities.invokeLater(() -> {
            this.esMiTurno = activo;
            this.puedeDoblar = permitirDoblar && (saldoDisponible >= apuestaPendiente);
            if (activo) {
                actualizarEstadoInterno("¡Tu turno! Pide carta, plántate o dobla la apuesta", EstiloCasino.TEXTO_PRINCIPAL);
            }
            refrescarBotonesJugada();
        });
    }

    public void mostrarFinRonda(String mensaje, int nuevoSaldo) {
        SwingUtilities.invokeLater(() -> {
            this.enMano = false;
            this.esMiTurno = false;
            this.puedeDoblar = false;
            this.saldoDisponible = nuevoSaldo;
            this.apuestaPendiente = 0;
            this.fichasEnMesa.clear();

            Color colorBanner = EstiloCasino.DORADO_CLARO;
            String upper = mensaje.toUpperCase();
            if (upper.contains("VICTORIA") || upper.contains("BLACKJACK")) {
                colorBanner = new Color(115, 240, 155);
            } else if (upper.contains("DERROTA")) {
                colorBanner = new Color(255, 130, 125);
            }

            actualizarEstadoInterno(mensaje + "  |  Arrastra fichas para otra mano", colorBanner);
            refrescarBotonesJugada();
            refrescarEstadoApuestas();
        });
    }

    public void cancelarApuestaEnCurso(String motivo) {
        SwingUtilities.invokeLater(() -> {
            this.enMano = false;
            this.esMiTurno = false;
            this.puedeDoblar = false;
            actualizarEstadoInterno(motivo, new Color(255, 145, 135));
            refrescarBotonesJugada();
            refrescarEstadoApuestas();
        });
    }

    public void actualizarTiempoTorneo(int segundosRestantes) {
        SwingUtilities.invokeLater(() -> actualizarRelojInterno(segundosRestantes));
    }

    private void actualizarRelojInterno(int segundos) {
        int min = Math.max(0, segundos) / 60;
        int seg = Math.max(0, segundos) % 60;
        lblCronometroTorneo.setText(String.format("%02d:%02d", min, seg));
        lblCronometroTorneo.setForeground(segundos <= 30
                ? new Color(255, 95, 90)
                : EstiloCasino.TEXTO_PRINCIPAL);
    }

    public void actualizarMarcadorTorneo(String datosMarcador) {
        SwingUtilities.invokeLater(() -> {
            panelListaMarcador.removeAll();
            if (datosMarcador != null && !datosMarcador.trim().isEmpty()) {
                String[] entradas = datosMarcador.split(";");
                int pos = 1;
                for (String entrada : entradas) {
                    String[] campos = entrada.split(":", -1);
                    if (campos.length < 3) continue;
                    String nombre = campos[0];
                    String emblema = campos[1];
                    String fichas = campos[2];
                    panelListaMarcador.add(crearFilaMarcador(pos++, nombre, emblema, fichas));
                    panelListaMarcador.add(Box.createVerticalStrut(6));
                }
            }
            panelListaMarcador.revalidate();
            panelListaMarcador.repaint();
        });
    }

    private JPanel crearFilaMarcador(int pos, String nombre, String emblema, String fichas) {
        boolean soyYo = nombre.equalsIgnoreCase(nombreUsuario);
        JPanel fila = new JPanel(new BorderLayout(6, 0));
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        fila.setBackground(soyYo ? new Color(34, 78, 52) : new Color(20, 36, 28));
        fila.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(pos == 1 ? EstiloCasino.DORADO : new Color(70, 95, 80), pos == 1 ? 2 : 1),
                new EmptyBorder(6, 8, 6, 8)));

        String prefijo = (emblema != null && !emblema.isEmpty()) ? emblema + " " : "";
        JLabel lblNombre = new JLabel("#" + pos + "  " + prefijo + nombre);
        lblNombre.setFont(new Font("SansSerif", soyYo ? Font.BOLD : Font.PLAIN, 13));
        lblNombre.setForeground(pos == 1 ? EstiloCasino.DORADO_CLARO : EstiloCasino.TEXTO_PRINCIPAL);

        JLabel lblFichas = new JLabel(fichas);
        lblFichas.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblFichas.setForeground(EstiloCasino.DORADO_CLARO);

        fila.add(lblNombre, BorderLayout.WEST);
        fila.add(lblFichas, BorderLayout.EAST);
        return fila;
    }

    // ==================== UTILIDADES VISUALES ====================

    private JLabel crearInsigniaPuntos(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        lbl.setOpaque(true);
        lbl.setBackground(new Color(12, 26, 18, 200));
        lbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 176, 72, 160), 1),
                new EmptyBorder(4, 14, 4, 14)));
        return lbl;
    }

    private void pintarCartas(JPanel contenedor, String cartasTexto) {
        contenedor.removeAll();
        if (cartasTexto != null && !cartasTexto.trim().isEmpty() && !"-".equals(cartasTexto.trim())) {
            for (String carta : cartasTexto.split(",")) {
                String limpia = carta.trim();
                if (!limpia.isEmpty()) {
                    JLabel lbl = new JLabel(GestorCartas.obtenerIconoCarta(limpia));
                    lbl.setToolTipText(limpia);
                    contenedor.add(lbl);
                }
            }
        }
        contenedor.revalidate();
        contenedor.repaint();
    }

    /**
     * Calcula la suma mínima real (As = 1) para mostrar el doble valor exacto
     * solo cuando realmente hay un As contando como 11 (p. ej. As + 5 -> "6 / 16").
     */
    private String formatearPuntosDual(String cartasTexto, int puntosOptimos) {
        if (cartasTexto == null || cartasTexto.isEmpty() || puntosOptimos >= 21) {
            return String.valueOf(puntosOptimos);
        }

        int sumaMinima = 0;
        boolean tieneAs = false;
        for (String carta : cartasTexto.split(",")) {
            String t = carta.trim();
            if (t.isEmpty() || "[Oculta]".equalsIgnoreCase(t)) continue;
            String[] partes = t.split(" de ");
            if (partes.length == 0) continue;
            String rango = partes[0].trim().toUpperCase();
            if ("AS".equals(rango)) {
                tieneAs = true;
                sumaMinima += 1;
            } else if ("J".equals(rango) || "Q".equals(rango) || "K".equals(rango)) {
                sumaMinima += 10;
            } else {
                try {
                    sumaMinima += Integer.parseInt(rango);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (tieneAs && sumaMinima + 10 == puntosOptimos) {
            return sumaMinima + " / " + puntosOptimos;
        }
        return String.valueOf(puntosOptimos);
    }

    // --- GETTERS Y SETTERS DE CALLBACKS ---

    public boolean isModoAutoActivo() { return chkModoAuto.isSelected(); }
    public void setModoAutoActivo(boolean activo) {
        SwingUtilities.invokeLater(() -> {
            chkModoAuto.setSelected(activo);
            refrescarBotonesJugada();
        });
    }
    public int getPuntosJugadorActuales() { return puntosJugadorActuales; }
    public boolean isModoTorneo() { return modoTorneo; }

    public void setOnVolverMenu(Runnable r) { this.onVolverMenu = r; }
    public void setOnApostar(IntConsumer c) { this.onApostar = c; }
    public void setOnPedir(Runnable r) { this.onPedir = r; }
    public void setOnPlantarse(Runnable r) { this.onPlantarse = r; }
    public void setOnDoblar(Runnable r) { this.onDoblar = r; }
    public void setOnCambioModoAuto(Runnable r) { this.onCambioModoAuto = r; }
}