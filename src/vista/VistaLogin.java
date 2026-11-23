package vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Pantalla independiente de inicio de sesión y registro con estética Casino Clásico.
 *
 * @author Alejandro Martínez Torres
 * @version 2.0
 * @since 2026-11-23
 */
public class VistaLogin extends JFrame {

    private static final long serialVersionUID = 1L;

    private JTextField txtHost;
    private JTextField txtUsuario;
    private JPasswordField txtPassword;
    private EstiloCasino.BotonCasino btnIniciarSesion;
    private EstiloCasino.BotonCasino btnRegistrarse;

    public VistaLogin() {
        setTitle("Casino Blackjack — Acceso");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(440, 380);
        setLocationRelativeTo(null);
        setResizable(false);

        EstiloCasino.PanelTapete fondo = new EstiloCasino.PanelTapete();
        fondo.setLayout(new BorderLayout(0, 14));
        fondo.setBorder(new EmptyBorder(24, 30, 24, 30));
        setContentPane(fondo);

        // --- CABECERA ---
        JPanel panelTitulo = new JPanel(new BorderLayout(0, 4));
        panelTitulo.setOpaque(false);

        JLabel lblTitulo = new JLabel("♠ CASINO BLACKJACK ♠", SwingConstants.CENTER);
        lblTitulo.setFont(new Font(Font.SERIF, Font.BOLD, 25));
        lblTitulo.setForeground(EstiloCasino.DORADO_CLARO);
        panelTitulo.add(lblTitulo, BorderLayout.CENTER);

        JLabel lblSubtitulo = new JLabel("Inicia sesión o crea tu cuenta con 100 fichas iniciales", SwingConstants.CENTER);
        lblSubtitulo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSubtitulo.setForeground(EstiloCasino.TEXTO_SECUNDARIO);
        panelTitulo.add(lblSubtitulo, BorderLayout.SOUTH);

        fondo.add(panelTitulo, BorderLayout.NORTH);

        // --- TARJETA DE FORMULARIO ---
        JPanel tarjeta = new JPanel(new GridBagLayout());
        tarjeta.setBackground(new Color(14, 28, 20, 225));
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(EstiloCasino.DORADO, 1),
                new EmptyBorder(16, 20, 16, 20)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 6, 7, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtHost = crearCampoTexto("127.0.0.1");
        txtUsuario = crearCampoTexto("");
        txtPassword = crearCampoPassword();

        agregarFila(tarjeta, gbc, 0, "Servidor IP:", txtHost);
        agregarFila(tarjeta, gbc, 1, "Usuario:", txtUsuario);
        agregarFila(tarjeta, gbc, 2, "Contraseña:", txtPassword);

        fondo.add(tarjeta, BorderLayout.CENTER);

        // --- BOTONES ---
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        panelBotones.setOpaque(false);

        btnIniciarSesion = EstiloCasino.BotonCasino.primario("Iniciar Sesión");
        btnIniciarSesion.setPreferredSize(new Dimension(160, 40));

        btnRegistrarse = EstiloCasino.BotonCasino.secundario("Crear Cuenta");
        btnRegistrarse.setPreferredSize(new Dimension(160, 40));

        panelBotones.add(btnIniciarSesion);
        panelBotones.add(btnRegistrarse);
        fondo.add(panelBotones, BorderLayout.SOUTH);

        // Pulsar Enter en contraseña dispara Iniciar Sesión
        getRootPane().setDefaultButton(btnIniciarSesion);
    }

    private void agregarFila(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, JTextField campo) {
        gbc.gridy = fila;
        gbc.gridx = 0;
        gbc.weightx = 0.35;
        JLabel lbl = new JLabel(etiqueta);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        panel.add(campo, gbc);
    }

    private JTextField crearCampoTexto(String valorInicial) {
        JTextField campo = new JTextField(valorInicial);
        estilizarCampo(campo);
        return campo;
    }

    private JPasswordField crearCampoPassword() {
        JPasswordField campo = new JPasswordField();
        estilizarCampo(campo);
        return campo;
    }

    private void estilizarCampo(JTextField campo) {
        campo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        campo.setForeground(EstiloCasino.TEXTO_PRINCIPAL);
        campo.setCaretColor(EstiloCasino.DORADO_CLARO);
        campo.setBackground(new Color(22, 42, 31));
        campo.setPreferredSize(new Dimension(180, 32));
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(140, 118, 56), 1),
                new EmptyBorder(4, 8, 4, 8)));
    }

    public boolean validarCampos() {
        if (getHost().isEmpty() || getUsuario().isEmpty() || getPassword().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Todos los campos son obligatorios.",
                    "Aviso", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    public void setBotonesHabilitados(boolean habilitado) {
        SwingUtilities.invokeLater(() -> {
            btnIniciarSesion.setEnabled(habilitado);
            btnRegistrarse.setEnabled(habilitado);
        });
    }

    public String getHost() { return txtHost.getText().trim(); }
    public String getUsuario() { return txtUsuario.getText().trim(); }
    public String getPassword() { return new String(txtPassword.getPassword()).trim(); }
    public JButton getBtnIniciarSesion() { return btnIniciarSesion; }
    public JButton getBtnRegistrarse() { return btnRegistrarse; }
}