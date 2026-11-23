package vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Paleta visual y componentes personalizados de estética Casino Clásico.
 * Garantiza aspecto idéntico y nítido en macOS y Windows mediante renderizado propio.
 *
 * @author Alejandro Martínez Torres
 * @version 1.1
 * @since 2026-11-23
 */
public final class EstiloCasino {

    // --- PALETA CASINO CLÁSICO ---
    public static final Color FONDO_OSCURO = new Color(12, 22, 17);
    public static final Color PANEL_TARJETA = new Color(18, 34, 25);
    public static final Color MADERA_OSCURA = new Color(34, 22, 15);
    public static final Color TAPETE_CENTRO = new Color(25, 118, 66);
    public static final Color TAPETE_BORDE = new Color(10, 56, 31);

    public static final Color DORADO = new Color(218, 176, 72);
    public static final Color DORADO_CLARO = new Color(248, 218, 125);
    public static final Color ROJO_CASINO = new Color(178, 38, 38);
    public static final Color VERDE_ACCION = new Color(28, 132, 74);

    public static final Color TEXTO_PRINCIPAL = new Color(248, 246, 238);
    public static final Color TEXTO_SECUNDARIO = new Color(185, 202, 190);

    public static final Font FUENTE_TITULO = new Font(Font.SERIF, Font.BOLD, 30);
    public static final Font FUENTE_SUBTITULO = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FUENTE_NORMAL = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FUENTE_BOTON = new Font("SansSerif", Font.BOLD, 14);

    private EstiloCasino() {}

    /**
     * Panel con fondo de tapete verde casino con iluminación radial y marco dorado sutil.
     */
    public static class PanelTapete extends JPanel {
        private static final long serialVersionUID = 1L;

        private Color colorCentro = TAPETE_CENTRO;
        private Color colorBorde = TAPETE_BORDE;

        public PanelTapete() {
            setOpaque(true);
        }

        public void setColores(Color centro, Color borde) {
            if (centro != null && borde != null) {
                this.colorCentro = centro;
                this.colorBorde = borde;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color colorMedio = new Color(
                    (colorCentro.getRed() + colorBorde.getRed()) / 2,
                    (colorCentro.getGreen() + colorBorde.getGreen()) / 2,
                    (colorCentro.getBlue() + colorBorde.getBlue()) / 2);

            float radio = Math.max(w, h) * 0.72f;
            RadialGradientPaint gradiente = new RadialGradientPaint(
                    new Point2D.Float(w / 2f, h * 0.42f),
                    radio,
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{colorCentro, colorMedio, colorBorde}
            );
            g2.setPaint(gradiente);
            g2.fillRect(0, 0, w, h);

            g2.setColor(new Color(218, 176, 72, 110));
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Float(10, 10, w - 20, h - 20, 22, 22));
            g2.dispose();
        }
    }

    /**
     * Botón redondeado de casino con pintura propia (evita sobrescrituras del Look&Feel de macOS).
     */
    public static class BotonCasino extends JButton {
        private static final long serialVersionUID = 1L;

        private Color colorFondo;
        private Color colorHover;
        private Color colorBorde;
        private boolean hover = false;

        public BotonCasino(String texto, Color fondo, Color borde) {
            super(texto);
            this.colorFondo = fondo;
            this.colorHover = aclarar(fondo, 22);
            this.colorBorde = borde;

            setFont(FUENTE_BOTON);
            setForeground(TEXTO_PRINCIPAL);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        public static BotonCasino primario(String texto) {
            BotonCasino btn = new BotonCasino(texto, new Color(188, 145, 44), DORADO_CLARO);
            btn.setForeground(new Color(18, 22, 18));
            return btn;
        }

        public static BotonCasino secundario(String texto) {
            return new BotonCasino(texto, new Color(24, 52, 36), DORADO);
        }

        public static BotonCasino peligro(String texto) {
            return new BotonCasino(texto, ROJO_CASINO, new Color(235, 120, 120));
        }
        public void setEstiloPrimario(boolean primario) {
            if (primario) {
                this.colorFondo = new Color(188, 145, 44);
                this.colorBorde = DORADO_CLARO;
                setForeground(new Color(18, 22, 18));
            } else {
                this.colorFondo = new Color(24, 52, 36);
                this.colorBorde = DORADO;
                setForeground(TEXTO_PRINCIPAL);
            }
            this.colorHover = aclarar(this.colorFondo, 22);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Color fondoActual;

            if (!isEnabled()) {
                fondoActual = new Color(55, 65, 58, 170);
            } else if (getModel().isPressed()) {
                fondoActual = colorFondo.darker();
            } else if (hover) {
                fondoActual = colorHover;
            } else {
                fondoActual = colorFondo;
            }

            g2.setColor(fondoActual);
            g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 14, 14));

            g2.setColor(isEnabled() ? colorBorde : new Color(110, 120, 112));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 14, 14));

            FontMetrics fm = g2.getFontMetrics(getFont());
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (h + fm.getAscent() - fm.getDescent()) / 2;
            g2.setFont(getFont());
            g2.setColor(isEnabled() ? getForeground() : new Color(165, 172, 168));
            g2.drawString(getText(), tx, ty);

            g2.dispose();
        }

        private static Color aclarar(Color c, int delta) {
            return new Color(
                    Math.min(255, c.getRed() + delta),
                    Math.min(255, c.getGreen() + delta),
                    Math.min(255, c.getBlue() + delta));
        }
    }

    /**
     * Mazo de cartas visual sobre el tapete.
     * Cuando hay fichas apostadas, pulsa con un brillo dorado invitando a hacer clic para repartir.
     */
    public static class MazoBrillante extends JComponent {
    	
        private static final long serialVersionUID = 1L;

        private boolean brilloActivo = false;
        private boolean hover = false;
        private float faseBrillo = 0f;
        private final Timer animacion;
        private Runnable accionAlPulsar;

        public MazoBrillante() {
        	Dimension dim = new Dimension(GestorCartas.ANCHO_CARTA + 30, GestorCartas.ALTO_CARTA + 30);
            setPreferredSize(dim);
            setMinimumSize(dim);
            setMaximumSize(dim);
            setOpaque(false);

            animacion = new Timer(35, e -> {
                faseBrillo += 0.12f;
                if (faseBrillo > Math.PI * 2) {
                    faseBrillo -= (float) (Math.PI * 2);
                }
                repaint();
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (brilloActivo && accionAlPulsar != null) {
                        accionAlPulsar.run();
                    }
                }
            });
        }

        public void setAccionAlPulsar(Runnable accion) {
            this.accionAlPulsar = accion;
        }

        public void setBrilloActivo(boolean activo) {
            this.brilloActivo = activo;
            setCursor(activo
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
            setToolTipText(activo ? "Pulsa el mazo para repartir cartas" : "Arrastra fichas al círculo para apostar");

            if (activo) {
                if (!animacion.isRunning()) animacion.start();
            } else {
                animacion.stop();
                faseBrillo = 0f;
            }
            repaint();
        }

        public boolean isBrilloActivo() {
            return brilloActivo;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cw = GestorCartas.ANCHO_CARTA;
            int ch = GestorCartas.ALTO_CARTA;
            int x = (getWidth() - cw) / 2;
            int y = 6;

            // Brillo dorado pulsante cuando está listo para repartir
            if (brilloActivo) {
                float pulso = (float) (0.5 + 0.5 * Math.sin(faseBrillo));
                int extraHover = hover ? 35 : 0;
                for (int capa = 4; capa >= 1; capa--) {
                    int alpha = Math.min(255, (int) ((35 + pulso * 55 + extraHover) / capa));
                    g2.setColor(new Color(255, 215, 90, alpha));
                    int pad = capa * 3;
                    g2.fill(new RoundRectangle2D.Float(x - pad, y - pad, cw + pad * 2, ch + pad * 2, 14, 14));
                }
            }

            // Pila de 3 cartas para dar efecto de mazo real
            ImageIcon reverso = GestorCartas.obtenerIconoReverso();
            Image img = reverso.getImage();
            g2.drawImage(img, x + 4, y + 4, cw, ch, null);
            g2.drawImage(img, x + 2, y + 2, cw, ch, null);
            g2.drawImage(img, x, y, cw, ch, null);

            // Borde dorado si está activo
            if (brilloActivo) {
                g2.setColor(hover ? DORADO_CLARO : DORADO);
                g2.setStroke(new BasicStroke(hover ? 2.4f : 1.6f));
                g2.draw(new RoundRectangle2D.Float(x, y, cw, ch, 10, 10));

                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                String etiqueta = "REPARTIR";
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(etiqueta)) / 2;
                g2.setColor(DORADO_CLARO);
                g2.drawString(etiqueta, tx, y + ch + 18);;
            }

            g2.dispose();
        }
    }
}