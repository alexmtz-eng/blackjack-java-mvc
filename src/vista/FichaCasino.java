package vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Componente gráfico vectorial de ficha de casino.
 * Renderiza con Graphics2D las 9 denominaciones clásicas con franjas blancas,
 * palos vectoriales en el borde y sombra suave, garantizando nitidez en Mac y Windows.
 *
 * @author Alejandro Martínez Torres
 * @version 1.0
 * @since 2026-11-23
 */
public class FichaCasino extends JComponent {

    private static final long serialVersionUID = 1L;

    public static final int[] VALORES_DISPONIBLES = {1, 5, 10, 20, 50, 100, 500, 1000, 5000};

    private final int valor;
    private final int diametro;
    private boolean habilitada = true;
    private boolean hover = false;

    public FichaCasino(int valor, int diametro) {
        this.valor = valor;
        this.diametro = diametro;

        int margen = 8;
        Dimension dim = new Dimension(diametro + margen, diametro + margen);
        setPreferredSize(dim);
        setMinimumSize(dim);
        setMaximumSize(dim);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Ficha de " + valor + " (arrastra a la mesa o haz clic)");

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

    public int getValor() {
        return valor;
    }

    public int getDiametro() {
        return diametro;
    }

    public boolean isHabilitada() {
        return habilitada;
    }

    public void setHabilitada(boolean habilitada) {
        this.habilitada = habilitada;
        setCursor(habilitada
                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        int x = (getWidth() - diametro) / 2;
        int y = (getHeight() - diametro) / 2;
        dibujarFicha(g2, x, y, diametro, valor, habilitada, hover);
        g2.dispose();
    }

    /**
     * Dibuja una ficha vectorial en cualquier contexto Graphics2D
     * (bandeja de jugador, capa de arrastre o pila sobre el tapete).
     */
    public static void dibujarFicha(Graphics2D g2, int x, int y, int diametro,
            int valor, boolean habilitada, boolean hover) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double cx = x + diametro / 2.0;
        double cy = y + diametro / 2.0;
        double r = diametro / 2.0;
        Color colorBase = obtenerColor(valor);

        // 1. Sombra suave proyectada sobre el tapete
        g.setColor(new Color(0, 0, 0, 105));
        g.fill(new Ellipse2D.Double(x + 2.0, y + 3.0, diametro, diametro));

        // 2. Halo dorado cuando el ratón pasa por encima
        if (hover && habilitada) {
            g.setColor(new Color(245, 208, 92, 190));
            g.setStroke(new BasicStroke(2.6f));
            g.draw(new Ellipse2D.Double(x - 1.5, y - 1.5, diametro + 3.0, diametro + 3.0));
        }

        // 3. Cuerpo exterior recortado al círculo
        Shape circuloExterior = new Ellipse2D.Double(x, y, diametro, diametro);
        g.setClip(circuloExterior);

        g.setColor(colorBase);
        g.fill(circuloExterior);

        // 4. Cuatro pares de franjas blancas (Norte, Sur, Este, Oeste)
        double anchoFranja = diametro * 0.088;
        double separacion = diametro * 0.055;
        double altoFranja = r * 0.36;

        g.setColor(Color.WHITE);
        for (int i = 0; i < 4; i++) {
            AffineTransform previo = g.getTransform();
            g.rotate(i * Math.PI / 2.0, cx, cy);
            g.fill(new Rectangle2D.Double(cx - separacion / 2.0 - anchoFranja, y - 1, anchoFranja, altoFranja));
            g.fill(new Rectangle2D.Double(cx + separacion / 2.0, y - 1, anchoFranja, altoFranja));
            g.setTransform(previo);
        }

        // 5. Los cuatro palos en blanco en las diagonales (45°, 135°, 225°, 315°)
        double radioPalo = r * 0.835;
        double tamPalo = diametro * 0.105;
        for (int i = 0; i < 4; i++) {
            double angulo = Math.toRadians(45 + i * 90);
            double px = cx + Math.cos(angulo) * radioPalo;
            double py = cy + Math.sin(angulo) * radioPalo;
            AffineTransform previo = g.getTransform();
            g.translate(px, py);
            g.rotate(angulo + Math.PI / 2.0);
            dibujarPaloVectorial(g, i, tamPalo);
            g.setTransform(previo);
        }

        g.setClip(null);

        // 6. Borde exterior sutil para definir el contorno
        g.setColor(colorBase.darker());
        g.setStroke(new BasicStroke(1.2f));
        g.draw(circuloExterior);

        // 7. Círculo interior blanco
        double diamInterior = diametro * 0.67;
        double ix = cx - diamInterior / 2.0;
        double iy = cy - diamInterior / 2.0;
        Ellipse2D circuloInterior = new Ellipse2D.Double(ix, iy, diamInterior, diamInterior);

        g.setColor(new Color(252, 252, 250));
        g.fill(circuloInterior);

        g.setColor(new Color(215, 215, 210));
        g.setStroke(new BasicStroke(1.0f));
        g.draw(circuloInterior);

        // 8. Número central con tipografía clásica
        String texto = String.valueOf(valor);
        float tamFuente;
        if (texto.length() <= 2) {
            tamFuente = (float) (diametro * 0.36);
        } else if (texto.length() == 3) {
            tamFuente = (float) (diametro * 0.27);
        } else {
            tamFuente = (float) (diametro * 0.215);
        }

        g.setFont(new Font(Font.SERIF, Font.BOLD, Math.max(10, Math.round(tamFuente))));
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) Math.round(cx - fm.stringWidth(texto) / 2.0);
        int ty = (int) Math.round(cy + (fm.getAscent() - fm.getDescent()) / 2.0);
        g.setColor(new Color(20, 20, 20));
        g.drawString(texto, tx, ty);

        // 9. Oscurecido si supera el saldo disponible
        if (!habilitada) {
            g.setColor(new Color(15, 18, 16, 155));
            g.fill(circuloExterior);
        }

        g.dispose();
    }

    public static Color obtenerColor(int valor) {
        switch (valor) {
            case 1:    return new Color(46, 48, 52);     // Negro / grafito
            case 5:    return new Color(224, 34, 38);    // Rojo
            case 10:   return new Color(242, 178, 18);   // Amarillo dorado
            case 20:   return new Color(10, 128, 42);    // Verde
            case 50:   return new Color(28, 42, 134);    // Azul marino
            case 100:  return new Color(76, 28, 66);     // Burdeos oscuro
            case 500:  return new Color(242, 54, 28);    // Rojo coral
            case 1000: return new Color(142, 32, 198);   // Morado
            case 5000: return new Color(242, 118, 164);  // Rosa
            default:   return new Color(46, 48, 52);
        }
    }

    private static void dibujarPaloVectorial(Graphics2D g, int tipo, double s) {
        g.setColor(Color.WHITE);
        switch (tipo % 4) {
            case 0: // Diamante
                Path2D diamante = new Path2D.Double();
                diamante.moveTo(0, -s * 0.55);
                diamante.lineTo(s * 0.42, 0);
                diamante.lineTo(0, s * 0.55);
                diamante.lineTo(-s * 0.42, 0);
                diamante.closePath();
                g.fill(diamante);
                break;

            case 1: // Corazón
                double rc = s * 0.24;
                g.fill(new Ellipse2D.Double(-s * 0.44, -s * 0.42, rc * 2, rc * 2));
                g.fill(new Ellipse2D.Double(-s * 0.04, -s * 0.42, rc * 2, rc * 2));
                Path2D corazon = new Path2D.Double();
                corazon.moveTo(-s * 0.43, -s * 0.14);
                corazon.lineTo(s * 0.43, -s * 0.14);
                corazon.lineTo(0, s * 0.50);
                corazon.closePath();
                g.fill(corazon);
                break;

            case 2: // Pica
                double rp = s * 0.22;
                Path2D pica = new Path2D.Double();
                pica.moveTo(0, -s * 0.52);
                pica.lineTo(s * 0.42, s * 0.08);
                pica.lineTo(-s * 0.42, s * 0.08);
                pica.closePath();
                g.fill(pica);
                g.fill(new Ellipse2D.Double(-s * 0.42, -s * 0.06, rp * 2, rp * 2));
                g.fill(new Ellipse2D.Double(-s * 0.02, -s * 0.06, rp * 2, rp * 2));
                Path2D talloP = new Path2D.Double();
                talloP.moveTo(0, s * 0.08);
                talloP.lineTo(s * 0.18, s * 0.52);
                talloP.lineTo(-s * 0.18, s * 0.52);
                talloP.closePath();
                g.fill(talloP);
                break;

            default: // Trébol
                double rt = s * 0.22;
                g.fill(new Ellipse2D.Double(-rt, -s * 0.48, rt * 2, rt * 2));
                g.fill(new Ellipse2D.Double(-s * 0.44, -s * 0.12, rt * 2, rt * 2));
                g.fill(new Ellipse2D.Double(0, -s * 0.12, rt * 2, rt * 2));
                Path2D talloT = new Path2D.Double();
                talloT.moveTo(0, s * 0.05);
                talloT.lineTo(s * 0.18, s * 0.50);
                talloT.lineTo(-s * 0.18, s * 0.50);
                talloT.closePath();
                g.fill(talloT);
                break;
        }
    }

    /**
     * Prueba rápida independiente para ver el aspecto real de las 9 fichas sobre el tapete.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Vista previa - Fichas Casino");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JPanel panel = new EstiloCasino.PanelTapete();
            panel.setLayout(new FlowLayout(FlowLayout.CENTER, 16, 26));
            for (int valor : VALORES_DISPONIBLES) {
                panel.add(new FichaCasino(valor, 70));
            }
            f.setContentPane(panel);
            f.setSize(820, 220);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}