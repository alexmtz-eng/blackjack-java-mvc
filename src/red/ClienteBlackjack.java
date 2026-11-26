package red;

import java.awt.Color;
import java.awt.EventQueue;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import vista.PanelMesaJuego;
import vista.VistaCliente;
import vista.VistaLogin;

/**
 * Controlador de red del cliente para Casino Blackjack.
 * Enlaza VistaLogin, VistaCliente (CardLayout) y PanelMesaJuego con el servidor TCP,
 * e incorpora un Modo Automático basado en Estrategia Básica de Blackjack.
 *
 * @author Alejandro Martínez Torres
 * @version 4.1
 * @since 2026-11-23
 */
public class ClienteBlackjack {

    private final VistaLogin vistaLogin;
    private final VistaCliente vista;
    private final PanelMesaJuego mesa;

    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter salida;

    private volatile boolean conectado = false;
    private volatile boolean esMiTurno = false;
    private volatile boolean esperandoReparto = false;
    private volatile boolean puedeDoblarMano = false;
    private volatile int puntosActuales = 0;
    private volatile int cartaVisibleCrupier = 0;
    private volatile boolean manoBlandaActual = false;
    private volatile int saldoMesaActual = 0;
    private volatile int apuestaActualMano = 0;
    private volatile boolean accionAutoPendiente = false;
    private String usuarioActual = "";

    private static class DecisionIA {
        final String comando;
        final String motivo;

        DecisionIA(String comando, String motivo) {
            this.comando = comando;
            this.motivo = motivo;
        }
    }

    public ClienteBlackjack(VistaLogin vistaLogin, VistaCliente vista) {
        this.vistaLogin = vistaLogin;
        this.vista = vista;
        this.mesa = vista.getPanelMesa();
        configurarEventos();
    }

    private void configurarEventos() {
        // --- MENÚ PRINCIPAL Y NAVEGACIÓN ---
        vista.setOnEntrarSolo(() -> {
            if (!conectado) return;
            esMiTurno = false;
            esperandoReparto = false;
            saldoMesaActual = vista.getSaldoReal();
            apuestaActualMano = 0;
            mesa.setModoAutoActivo(vista.isAutoDefectoActivo());
            mesa.configurarModoSolo(usuarioActual, saldoMesaActual);
            vista.mostrarPantalla(VistaCliente.CARD_MESA);
            enviar(Protocolo.ENTRAR_SOLO);
        });

        vista.setOnAbrirTorneos(() -> {
            if (!conectado) return;
            vista.mostrarPantalla(VistaCliente.CARD_TORNEOS);
            enviar(Protocolo.VER_SALAS);
        });

        vista.setOnUnirseTorneo(salaId -> {
            if (!conectado) return;
            enviar(Protocolo.UNIRSE_TORNEO + Protocolo.SEP + salaId);
        });

        vista.setOnCancelarEsperaTorneo(() -> {
            if (!conectado) return;
            enviar(Protocolo.SALIR_MODO);
            vista.mostrarPantalla(VistaCliente.CARD_TORNEOS);
        });

        vista.setOnAbrirTienda(() -> {
            if (!conectado) return;
            vista.mostrarPantalla(VistaCliente.CARD_TIENDA);
            enviar(Protocolo.VER_PERFIL);
        });

        vista.setOnComprarItem(itemId -> {
            if (conectado) enviar(Protocolo.COMPRAR + Protocolo.SEP + itemId);
        });

        vista.setOnEquiparItem(itemId -> {
            if (conectado) enviar(Protocolo.EQUIPAR + Protocolo.SEP + itemId);
        });

        vista.setOnReclamarBono(() -> {
            if (conectado) enviar(Protocolo.BONO_DIARIO);
        });

        vista.setOnAbrirEstadisticas(() -> {
            if (!conectado) return;
            vista.mostrarPantalla(VistaCliente.CARD_ESTADISTICAS);
            enviar(Protocolo.STATS);
            enviar(Protocolo.RANKING);
        });

        vista.setOnCerrarSesion(this::desconectar);

        // --- MESA DE JUEGO ---
        mesa.setOnVolverMenu(() -> {
            if (mesa.isModoTorneo()) {
                int opcion = JOptionPane.showConfirmDialog(vista,
                        "¿Seguro que quieres abandonar el torneo en curso? Perderás la entrada.",
                        "Abandonar Torneo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (opcion != JOptionPane.YES_OPTION) return;
            }
            esMiTurno = false;
            esperandoReparto = false;
            apuestaActualMano = 0;
            enviar(Protocolo.SALIR_MODO);
            vista.mostrarPantalla(VistaCliente.CARD_MENU);
        });

        mesa.setOnApostar(cantidad -> {
            if (conectado) {
                esperandoReparto = true;
                apuestaActualMano = cantidad;
                enviar(Protocolo.APOSTAR + Protocolo.SEP + cantidad);
            }
        });

        mesa.setOnPedir(() -> {
            if (conectado && esMiTurno) {
                esMiTurno = false;
                mesa.setTurnoActivo(false, false);
                enviar(Protocolo.PEDIR);
            }
        });

        mesa.setOnPlantarse(() -> {
            if (conectado && esMiTurno) {
                esMiTurno = false;
                mesa.setTurnoActivo(false, false);
                enviar(Protocolo.PLANTARSE);
            }
        });

        mesa.setOnDoblar(() -> {
            if (conectado && esMiTurno && puedeDoblarMano) {
                esMiTurno = false;
                puedeDoblarMano = false;
                mesa.setTurnoActivo(false, false);
                enviar(Protocolo.DOBLAR);
            }
        });

        mesa.setOnCambioModoAuto(() -> {
            if (mesa.isModoAutoActivo() && esMiTurno) {
                programarJugadaAutomatica();
            }
        });

        vista.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                desconectar();
            }
        });
    }

    public void conectar(String host, String usuario, String password, String tipoAccion) {
        if (usuario.contains(Protocolo.SEP) || password.contains(Protocolo.SEP)) {
            JOptionPane.showMessageDialog(vistaLogin,
                    "El usuario y la contraseña no pueden contener el carácter '" + Protocolo.SEP + "'.",
                    "Carácter no permitido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        vistaLogin.setBotonesHabilitados(false);

        Thread hiloConexion = new Thread(() -> {
            try {
                socket = new Socket(host, Protocolo.PUERTO);
                entrada = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                salida = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                conectado = true;
                String comando = "LOGIN".equals(tipoAccion) ? Protocolo.LOGIN : Protocolo.REGISTRO;
                enviar(comando + Protocolo.SEP + usuario + Protocolo.SEP + password);

                escucharServidor();

            } catch (IOException ex) {
                boolean estabaConectado = conectado;
                conectado = false;
                cerrarRecursosRed();

                SwingUtilities.invokeLater(() -> {
                    vistaLogin.setBotonesHabilitados(true);
                    if (!estabaConectado) {
                        JOptionPane.showMessageDialog(vistaLogin,
                                "No se pudo conectar con el servidor en " + host + ":" + Protocolo.PUERTO,
                                "Error de conexión", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(vista,
                                "Se perdió la conexión con el servidor.",
                                "Desconectado", JOptionPane.WARNING_MESSAGE);
                        vista.setVisible(false);
                    }
                    vistaLogin.setVisible(true);
                });
            }
        }, "Hilo-Escucha-Cliente");

        hiloConexion.start();
    }

    private void escucharServidor() throws IOException {
        String linea;
        while (conectado && (linea = entrada.readLine()) != null) {
            procesarMensaje(linea);
        }

        if (conectado) {
            conectado = false;
            cerrarRecursosRed();
            SwingUtilities.invokeLater(() -> {
                vista.setVisible(false);
                vistaLogin.setBotonesHabilitados(true);
                vistaLogin.setVisible(true);
            });
        }
    }

    private void procesarMensaje(String linea) {
        String[] partes = linea.split(Protocolo.SEP_REGEX, -1);
        String comando = partes[0];

        switch (comando) {
            case Protocolo.LOGIN_OK:
            case Protocolo.REGISTRO_OK: {
                usuarioActual = partes.length > 1 ? partes[1] : "Jugador";
                int saldo = partes.length > 2 ? parseEnteroSeguro(partes[2]) : 100;
                saldoMesaActual = saldo;

                SwingUtilities.invokeLater(() -> {
                    vistaLogin.setVisible(false);
                    vistaLogin.setBotonesHabilitados(true);
                    vista.configurarSesion(usuarioActual, saldo);
                    vista.setVisible(true);
                });
                break;
            }

            case Protocolo.LOGIN_ERROR:
            case Protocolo.REGISTRO_ERROR: {
                String motivo = partes.length > 1 ? partes[1] : "Error de autenticación.";
                conectado = false;
                cerrarRecursosRed();
                SwingUtilities.invokeLater(() -> {
                    vistaLogin.setBotonesHabilitados(true);
                    JOptionPane.showMessageDialog(vistaLogin, motivo, "Acceso Denegado", JOptionPane.WARNING_MESSAGE);
                });
                break;
            }

            case Protocolo.PERFIL: {
                if (partes.length >= 6) {
                    int saldo = parseEnteroSeguro(partes[1]);
                    vista.actualizarPerfilCompleto(saldo, partes[2], partes[3], partes[4], partes[5]);
                }
                break;
            }

            case Protocolo.SALDO: {
                if (partes.length >= 2) {
                    int nuevoSaldo = parseEnteroSeguro(partes[1]);
                    saldoMesaActual = nuevoSaldo;
                    mesa.actualizarSaldo(nuevoSaldo);
                    if (!mesa.isModoTorneo()) {
                        vista.actualizarSaldoReal(nuevoSaldo);
                    }
                }
                break;
            }

            case Protocolo.COMPRA_OK: {
                if (partes.length >= 3) {
                    int nuevoSaldo = parseEnteroSeguro(partes[2]);
                    vista.actualizarSaldoReal(nuevoSaldo);
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(vista,
                            "¡Compra realizada con éxito! Ya puedes equiparlo.",
                            "Tienda Casino", JOptionPane.INFORMATION_MESSAGE));
                }
                break;
            }

            case Protocolo.EQUIPAR_OK:
                break;

            case Protocolo.BONO_OK: {
                if (partes.length >= 2) {
                    int nuevoSaldo = parseEnteroSeguro(partes[1]);
                    vista.actualizarSaldoReal(nuevoSaldo);
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(vista,
                            "¡Has recibido +100 fichas del Bono Diario!\nNuevo saldo: " + nuevoSaldo + " fichas.",
                            "Bono Diario", JOptionPane.INFORMATION_MESSAGE));
                }
                break;
            }

            case Protocolo.ERROR_ACCION: {
                String motivo = partes.length > 1 ? partes[1] : "No se pudo completar la acción.";
                if (esperandoReparto) {
                    esperandoReparto = false;
                    apuestaActualMano = 0;
                    mesa.cancelarApuestaEnCurso(motivo);
                } else {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(vista,
                            motivo, "Aviso", JOptionPane.WARNING_MESSAGE));
                }
                break;
            }

            case Protocolo.ESTADO: {
                if (partes.length > 1) {
                    mesa.actualizarEstado(partes[1]);
                }
                break;
            }

            case Protocolo.MESA: {
                if (partes.length >= 5) {
                    esperandoReparto = false;
                    String cartasJugador = partes[1];
                    int ptsJugador = parseEnteroSeguro(partes[2]);
                    String cartasCrupier = partes[3];
                    int ptsCrupier = parseEnteroSeguro(partes[4]);

                    this.puntosActuales = ptsJugador;
                    this.cartaVisibleCrupier = obtenerValorCartaVisible(cartasCrupier, ptsCrupier);
                    this.manoBlandaActual = detectarManoBlanda(cartasJugador, ptsJugador);

                    int numCartas = (cartasJugador == null || "-".equals(cartasJugador.trim()) || cartasJugador.trim().isEmpty())
                            ? 0 : cartasJugador.split(",").length;
                    this.puedeDoblarMano = (numCartas == 2);

                    mesa.actualizarMesa(cartasJugador, ptsJugador, cartasCrupier, ptsCrupier);
                }
                break;
            }

            case Protocolo.TURNO: {
                if (partes.length >= 2 && Protocolo.TURNO_TUYO.equals(partes[1])) {
                    esMiTurno = true;
                    mesa.setTurnoActivo(true, puedeDoblarMano);
                    if (mesa.isModoAutoActivo()) {
                        programarJugadaAutomatica();
                    }
                } else {
                    esMiTurno = false;
                    mesa.setTurnoActivo(false, false);
                }
                break;
            }

            case Protocolo.FIN_RONDA: {
                esMiTurno = false;
                esperandoReparto = false;
                puedeDoblarMano = false;
                apuestaActualMano = 0;

                String mensaje = partes.length > 1 ? Protocolo.decodificarTexto(partes[1]) : "Ronda finalizada.";
                int nuevoSaldo = partes.length > 2 ? parseEnteroSeguro(partes[2]) : vista.getSaldoReal();
                saldoMesaActual = nuevoSaldo;

                mesa.mostrarFinRonda(mensaje, nuevoSaldo);
                if (!mesa.isModoTorneo()) {
                    vista.actualizarSaldoReal(nuevoSaldo);
                }
                break;
            }

            case Protocolo.SALAS_ESTADO: {
                if (partes.length > 1) {
                    vista.actualizarEstadoSalas(partes[1]);
                }
                break;
            }

            case Protocolo.TORNEO_ESPERA: {
                if (partes.length >= 7) {
                    String nombreSala = partes[2];
                    int numJug = parseEnteroSeguro(partes[3]);
                    int maxJug = parseEnteroSeguro(partes[4]);
                    int cuentaAtras = parseEnteroSeguro(partes[5]);
                    String nombres = partes[6];
                    vista.mostrarEsperaTorneo(nombreSala, numJug, maxJug, cuentaAtras, nombres);
                }
                break;
            }

            case Protocolo.TORNEO_INICIO: {
                if (partes.length >= 6) {
                    String nombreSala = partes[2];
                    int segundos = parseEnteroSeguro(partes[3]);
                    int fichasIniciales = parseEnteroSeguro(partes[4]);
                    int premio = parseEnteroSeguro(partes[5]);

                    esMiTurno = false;
                    esperandoReparto = false;
                    saldoMesaActual = fichasIniciales;
                    apuestaActualMano = 0;
                    mesa.setModoAutoActivo(vista.isAutoDefectoActivo());
                    mesa.configurarModoTorneo(usuarioActual, nombreSala, segundos, fichasIniciales, premio);
                    vista.mostrarPantalla(VistaCliente.CARD_MESA);
                }
                break;
            }

            case Protocolo.TORNEO_TIEMPO: {
                if (partes.length >= 2) {
                    mesa.actualizarTiempoTorneo(parseEnteroSeguro(partes[1]));
                }
                break;
            }

            case Protocolo.TORNEO_MARCADOR: {
                if (partes.length >= 2) {
                    mesa.actualizarMarcadorTorneo(partes[1]);
                }
                break;
            }

            case Protocolo.TORNEO_FIN: {
                esMiTurno = false;
                esperandoReparto = false;
                apuestaActualMano = 0;
                String resumen = partes.length > 1 ? Protocolo.decodificarTexto(partes[1]) : "Torneo finalizado.";
                int saldoReal = partes.length > 2 ? parseEnteroSeguro(partes[2]) : vista.getSaldoReal();
                saldoMesaActual = saldoReal;

                vista.actualizarSaldoReal(saldoReal);
                SwingUtilities.invokeLater(() -> {
                    vista.mostrarPantalla(VistaCliente.CARD_MENU);
                    JOptionPane.showMessageDialog(vista,
                            resumen + "\nTu saldo actual en cuenta: " + saldoReal + " fichas.",
                            "Resultado del Torneo", JOptionPane.INFORMATION_MESSAGE);
                });
                break;
            }

            case Protocolo.INFO: {
                int idxSep = linea.indexOf(Protocolo.SEP);
                if (idxSep >= 0) {
                    String contenido = Protocolo.decodificarTexto(linea.substring(idxSep + 1));
                    if (contenido.startsWith("Jugador:")) {
                        vista.mostrarEstadisticasPersonales(contenido);
                    } else if (contenido.startsWith("=== RANKING")) {
                        vista.mostrarRankingGlobal(contenido);
                    }
                }
                break;
            }

            default:
                break;
        }
    }

    // ==================== IA: ESTRATEGIA BÁSICA DE BLACKJACK ====================

    private void programarJugadaAutomatica() {
        if (accionAutoPendiente) return;
        accionAutoPendiente = true;

        Timer t = new Timer(850, e -> {
            accionAutoPendiente = false;
            if (!conectado || !esMiTurno || !mesa.isModoAutoActivo()) return;

            DecisionIA decision = decidirJugadaIA();
            esMiTurno = false;
            if (Protocolo.DOBLAR.equals(decision.comando)) {
                puedeDoblarMano = false;
            }
            mesa.setTurnoActivo(false, false);
            mesa.actualizarEstado("[IA] " + decision.motivo, new Color(140, 226, 255));
            enviar(decision.comando);
        });
        t.setRepeats(false);
        t.start();
    }

    /**
     * Decide la jugada óptima según Estrategia Básica de Blackjack:
     * distingue mano blanda (As = 11) y mano dura, analiza la carta visible
     * del crupier y dobla (x2) cuando es ventajoso y hay saldo suficiente.
     */
    private DecisionIA decidirJugadaIA() {
        int pts = puntosActuales;
        int crupier = cartaVisibleCrupier;
        int umbral = vista.getUmbralModoAuto();
        boolean puedePagarDoblar = puedeDoblarMano && apuestaActualMano > 0 && saldoMesaActual >= apuestaActualMano;
        String textoCrupier = (crupier == 11) ? "As" : String.valueOf(crupier);

        // --- 1. MANO BLANDA (contiene As contando como 11) ---
        if (manoBlandaActual) {
            if (pts >= Math.max(19, umbral)) {
                return new DecisionIA(Protocolo.PLANTARSE,
                        "Mano blanda " + pts + " -> Se planta (puntuación fuerte).");
            }
            if (pts == 18) {
                if (puedePagarDoblar && crupier >= 3 && crupier <= 6) {
                    return new DecisionIA(Protocolo.DOBLAR,
                            "18 blando vs Crupier " + textoCrupier + " -> ¡Dobla (x2)!");
                }
                if (crupier >= 9) {
                    return new DecisionIA(Protocolo.PEDIR,
                            "18 blando vs Crupier " + textoCrupier + " -> Pide carta (sin riesgo).");
                }
                return new DecisionIA(Protocolo.PLANTARSE,
                        "18 blando vs Crupier " + textoCrupier + " -> Se planta.");
            }
            if (puedePagarDoblar && ((pts == 17 && crupier >= 3 && crupier <= 6)
                    || ((pts == 15 || pts == 16) && crupier >= 4 && crupier <= 6)
                    || ((pts == 13 || pts == 14) && crupier >= 5 && crupier <= 6))) {
                return new DecisionIA(Protocolo.DOBLAR,
                        pts + " blando vs Crupier " + textoCrupier + " -> ¡Dobla (x2)!");
            }
            return new DecisionIA(Protocolo.PEDIR,
                    pts + " blando vs Crupier " + textoCrupier + " -> Pide carta.");
        }

        // --- 2. MANO DURA ---
        if (pts >= umbral) {
            return new DecisionIA(Protocolo.PLANTARSE,
                    pts + " puntos (>= " + umbral + ") -> Se planta.");
        }
        if (pts >= 13 && pts <= 16) {
            if (crupier >= 2 && crupier <= 6) {
                return new DecisionIA(Protocolo.PLANTARSE,
                        pts + " vs Crupier débil (" + textoCrupier + ") -> Se planta.");
            }
            return new DecisionIA(Protocolo.PEDIR,
                    pts + " vs Crupier fuerte (" + textoCrupier + ") -> Pide carta.");
        }
        if (pts == 12) {
            if (crupier >= 4 && crupier <= 6) {
                return new DecisionIA(Protocolo.PLANTARSE,
                        "12 vs Crupier débil (" + textoCrupier + ") -> Se planta.");
            }
            return new DecisionIA(Protocolo.PEDIR,
                    "12 vs Crupier " + textoCrupier + " -> Pide carta.");
        }
        if (pts == 11) {
            if (puedePagarDoblar && crupier <= 10) {
                return new DecisionIA(Protocolo.DOBLAR,
                        "11 vs Crupier " + textoCrupier + " -> ¡Dobla apuesta (x2)!");
            }
            return new DecisionIA(Protocolo.PEDIR, "11 puntos -> Pide carta.");
        }
        if (pts == 10) {
            if (puedePagarDoblar && crupier >= 2 && crupier <= 9) {
                return new DecisionIA(Protocolo.DOBLAR,
                        "10 vs Crupier " + textoCrupier + " -> ¡Dobla apuesta (x2)!");
            }
            return new DecisionIA(Protocolo.PEDIR, "10 vs Crupier " + textoCrupier + " -> Pide carta.");
        }
        if (pts == 9 && puedePagarDoblar && crupier >= 3 && crupier <= 6) {
            return new DecisionIA(Protocolo.DOBLAR,
                    "9 vs Crupier débil (" + textoCrupier + ") -> ¡Dobla apuesta (x2)!");
        }

        return new DecisionIA(Protocolo.PEDIR, pts + " puntos -> Pide carta.");
    }

    private boolean detectarManoBlanda(String cartasTexto, int puntosOptimos) {
        if (cartasTexto == null || cartasTexto.isEmpty()) return false;
        int sumaMinima = 0;
        boolean tieneAs = false;
        for (String carta : cartasTexto.split(",")) {
            String t = carta.trim();
            if (t.isEmpty() || "[Oculta]".equalsIgnoreCase(t)) continue;
            String rango = t.split(" de ")[0].trim().toUpperCase();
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
        return tieneAs && (sumaMinima + 10 == puntosOptimos);
    }

    private int obtenerValorCartaVisible(String cartasCrupier, int fallback) {
        if (cartasCrupier == null || cartasCrupier.trim().isEmpty()) return fallback;
        String primera = cartasCrupier.split(",")[0].trim();
        if (primera.isEmpty() || "[Oculta]".equalsIgnoreCase(primera)) return fallback;
        String rango = primera.split(" de ")[0].trim().toUpperCase();
        if ("AS".equals(rango)) return 11;
        if ("J".equals(rango) || "Q".equals(rango) || "K".equals(rango)) return 10;
        try {
            return Integer.parseInt(rango);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // ==================== RED Y CIERRE ====================

    private synchronized void enviar(String mensaje) {
        if (salida != null) {
            salida.println(mensaje);
        }
    }

    private void desconectar() {
        boolean estaba = conectado;
        conectado = false;
        esMiTurno = false;
        esperandoReparto = false;
        apuestaActualMano = 0;

        if (estaba) {
            enviar(Protocolo.DESCONECTAR);
        }
        cerrarRecursosRed();

        SwingUtilities.invokeLater(() -> {
            vista.setVisible(false);
            vistaLogin.setBotonesHabilitados(true);
            vistaLogin.setVisible(true);
        });
    }

    private void cerrarRecursosRed() {
        try { if (entrada != null) entrada.close(); } catch (IOException ignored) {}
        if (salida != null) salida.close();
        try { if (socket != null && !socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }

    private int parseEnteroSeguro(String v) {
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return 0; }
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            VistaLogin vistaLogin = new VistaLogin();
            VistaCliente vistaCliente = new VistaCliente();
            ClienteBlackjack controlador = new ClienteBlackjack(vistaLogin, vistaCliente);

            vistaLogin.getBtnIniciarSesion().addActionListener(e -> {
                if (vistaLogin.validarCampos()) {
                    controlador.conectar(
                            vistaLogin.getHost(),
                            vistaLogin.getUsuario(),
                            vistaLogin.getPassword(),
                            "LOGIN");
                }
            });

            vistaLogin.getBtnRegistrarse().addActionListener(e -> {
                if (vistaLogin.validarCampos()) {
                    controlador.conectar(
                            vistaLogin.getHost(),
                            vistaLogin.getUsuario(),
                            vistaLogin.getPassword(),
                            "REGISTRO");
                }
            });

            vistaLogin.setVisible(true);
        });
    }
}