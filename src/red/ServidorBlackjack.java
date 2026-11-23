package red;

import java.awt.EventQueue;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import bbdd.JugadorDAO;
import modelo.Carta;
import modelo.CatalogoTienda;
import modelo.CatalogoTienda.ItemTienda;
import modelo.CatalogoTienda.SalaTorneo;
import modelo.Jugador;
import vista.VistaServidor;

/**
 * Servidor TCP multihilo para Casino Blackjack.
 * Coordina sesiones autenticadas contra MySQL, partidas individuales con apuestas
 * personalizables, salas de torneo multijugador contrarreloj con marcador en vivo,
 * tienda de cosméticos y bono diario.
 *
 * @author Alejandro Martínez Torres
 * @version 3.0
 * @since 2026-11-23
 */
public class ServidorBlackjack {

    private static final int CUENTA_ATRAS_SALA_SEG = 5;

    private final VistaServidor vista;

    private ServerSocket serverSocket;
    private volatile boolean servidorActivo = false;

    private final List<ManejadorCliente> clientesConectados = new ArrayList<>();
    private final Map<String, SalaActiva> salasTorneo = new LinkedHashMap<>();
    private ScheduledExecutorService planificador;

    private static class SalaActiva {
        final SalaTorneo config;
        final List<ManejadorCliente> jugadores = new ArrayList<>();
        boolean enCurso = false;
        int cuentaAtrasInicio = -1;
        int segundosRestantes = 0;
        ScheduledFuture<?> tareaReloj = null;

        SalaActiva(SalaTorneo config) {
            this.config = config;
        }
    }

    public ServidorBlackjack(VistaServidor vista) {
        this.vista = vista;
        inicializarSalas();
        configurarEventos();
    }

    private void inicializarSalas() {
        salasTorneo.clear();
        for (SalaTorneo sala : CatalogoTienda.getSalasTorneo()) {
            salasTorneo.put(sala.getId(), new SalaActiva(sala));
        }
    }

    private void configurarEventos() {
        vista.getBtnIniciarServidor().addActionListener(e -> {
            if (!servidorActivo) {
                iniciarServidor();
            } else {
                detenerServidor();
            }
        });

        vista.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                detenerServidor();
            }
        });
    }

    public void iniciarServidor() {
        try {
            serverSocket = new ServerSocket(Protocolo.PUERTO);
            servidorActivo = true;
            planificador = Executors.newSingleThreadScheduledExecutor();
            inicializarSalas();

            vista.actualizarEstado("Activo (" + Protocolo.PUERTO + ")");
            vista.actualizarTurno("Salas listas");
            vista.getBtnIniciarServidor().setText("Detener Servidor");
            vista.agregarLog("Servidor iniciado en el puerto " + Protocolo.PUERTO + ". Esperando jugadores...");

            Thread hiloAceptador = new Thread(() -> {
                while (servidorActivo) {
                    try {
                        Socket socketCliente = serverSocket.accept();
                        vista.agregarLog("Nueva conexión entrante desde " + socketCliente.getRemoteSocketAddress());

                        ManejadorCliente manejador = new ManejadorCliente(socketCliente, this);
                        Thread hiloCliente = new Thread(manejador, "Cliente-" + socketCliente.getPort());
                        hiloCliente.start();
                    } catch (IOException e) {
                        if (servidorActivo) {
                            vista.agregarLog("Error aceptando conexión: " + e.getMessage());
                        }
                    }
                }
            }, "Hilo-Aceptador-Servidor");

            hiloAceptador.start();

        } catch (IOException e) {
            vista.agregarLog("No se pudo abrir el puerto " + Protocolo.PUERTO + ": " + e.getMessage());
        }
    }

    public synchronized void detenerServidor() {
        if (!servidorActivo) return;
        servidorActivo = false;

        if (planificador != null) {
            planificador.shutdownNow();
            planificador = null;
        }

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}

        for (ManejadorCliente cliente : new ArrayList<>(clientesConectados)) {
            cliente.enviar(Protocolo.INFO + Protocolo.SEP + "El servidor se ha detenido.");
            cliente.cerrar();
        }

        clientesConectados.clear();
        for (SalaActiva sala : salasTorneo.values()) {
            sala.jugadores.clear();
            sala.enCurso = false;
            sala.cuentaAtrasInicio = -1;
            sala.segundosRestantes = 0;
        }

        vista.actualizarEstado("Detenido");
        vista.actualizarConectados(0, "");
        vista.actualizarTurno("Ninguno");
        vista.getBtnIniciarServidor().setText("Iniciar Servidor");
        vista.agregarLog("Servidor detenido.");
    }

    public synchronized void procesarMensajeCliente(ManejadorCliente cliente, String linea) {
        if (linea == null || linea.trim().isEmpty()) return;

        String[] partes = linea.split(Protocolo.SEP_REGEX, -1);
        String comando = partes[0];

        if (!cliente.isAutenticado()) {
            if (Protocolo.LOGIN.equals(comando) && partes.length >= 3) {
                gestionarLogin(cliente, partes[1].trim(), partes[2].trim());
            } else if (Protocolo.REGISTRO.equals(comando) && partes.length >= 3) {
                gestionarRegistro(cliente, partes[1].trim(), partes[2].trim());
            } else {
                cliente.enviar(Protocolo.LOGIN_ERROR + Protocolo.SEP + "Debes iniciar sesión o registrarte.");
                cliente.cerrar();
            }
            return;
        }

        switch (comando) {
            case Protocolo.ENTRAR_SOLO:
                gestionarEntrarSolo(cliente);
                break;

            case Protocolo.APOSTAR:
                int cantidad = (partes.length >= 2) ? parseEnteroSeguro(partes[1]) : 10;
                gestionarApostar(cliente, cantidad);
                break;

            case Protocolo.LISTO:
                // Compatibilidad directa con la vista anterior (apuesta 10 en modo individual)
                if (ManejadorCliente.MODO_MENU.equals(cliente.getModoActual())) {
                    cliente.setModoActual(ManejadorCliente.MODO_SOLO);
                }
                gestionarApostar(cliente, 10);
                break;

            case Protocolo.PEDIR:
                gestionarPedirCarta(cliente);
                break;

            case Protocolo.PLANTARSE:
                gestionarPlantarse(cliente);
                break;

            case Protocolo.DOBLAR:
                gestionarDoblar(cliente);
                break;

            case Protocolo.SALIR_MODO:
                gestionarSalirModo(cliente);
                break;

            case Protocolo.VER_SALAS:
                enviarEstadoSalas(cliente);
                break;

            case Protocolo.UNIRSE_TORNEO:
                if (partes.length >= 2) {
                    gestionarUnirseTorneo(cliente, partes[1].trim().toUpperCase());
                }
                break;

            case Protocolo.VER_PERFIL:
                enviarPerfilCompleto(cliente);
                break;

            case Protocolo.COMPRAR:
                if (partes.length >= 2) {
                    gestionarComprarItem(cliente, partes[1].trim());
                }
                break;

            case Protocolo.EQUIPAR:
                if (partes.length >= 2) {
                    gestionarEquiparItem(cliente, partes[1].trim());
                }
                break;

            case Protocolo.BONO_DIARIO:
                gestionarBonoDiario(cliente);
                break;

            case Protocolo.STATS:
                String datos = JugadorDAO.obtenerDatosJugador(cliente.getJugador().getNombre());
                cliente.enviar(Protocolo.INFO + Protocolo.SEP + Protocolo.codificarTexto(datos));
                break;

            case Protocolo.RANKING:
                String ranking = JugadorDAO.obtenerRanking();
                cliente.enviar(Protocolo.INFO + Protocolo.SEP + Protocolo.codificarTexto(ranking));
                break;

            case Protocolo.DESCONECTAR:
                cliente.cerrar();
                break;

            default:
                break;
        }
    }

    // ==================== AUTENTICACIÓN Y PERFIL ====================

    private void gestionarLogin(ManejadorCliente cliente, String nombre, String password) {
        for (ManejadorCliente conectado : clientesConectados) {
            if (conectado.getJugador() != null && conectado.getJugador().getNombre().equalsIgnoreCase(nombre)) {
                cliente.enviar(Protocolo.LOGIN_ERROR + Protocolo.SEP + "Ese usuario ya tiene una sesión activa.");
                cliente.cerrar();
                return;
            }
        }

        String resultado = JugadorDAO.iniciarSesion(nombre, password);
        if ("LOGIN_OK".equals(resultado)) {
            completarAcceso(cliente, nombre, false);
        } else if ("PASSWORD_INCORRECTA".equals(resultado)) {
            cliente.enviar(Protocolo.LOGIN_ERROR + Protocolo.SEP + "Contraseña incorrecta.");
            cliente.cerrar();
        } else {
            cliente.enviar(Protocolo.LOGIN_ERROR + Protocolo.SEP + "El usuario no existe. Regístrate primero.");
            cliente.cerrar();
        }
    }

    private void gestionarRegistro(ManejadorCliente cliente, String nombre, String password) {
        if (nombre.isEmpty() || password.isEmpty()) {
            cliente.enviar(Protocolo.REGISTRO_ERROR + Protocolo.SEP + "Rellena todos los campos.");
            cliente.cerrar();
            return;
        }

        String resultado = JugadorDAO.registrarJugador(nombre, password);
        if ("REGISTRO_OK".equals(resultado)) {
            vista.cargarJugadores();
            completarAcceso(cliente, nombre, true);
        } else {
            cliente.enviar(Protocolo.REGISTRO_ERROR + Protocolo.SEP + "El nombre de usuario ya está en uso.");
            cliente.cerrar();
        }
    }

    private void completarAcceso(ManejadorCliente cliente, String nombre, boolean esRegistro) {
        cliente.setJugador(new Jugador(nombre));
        cliente.setAutenticado(true);
        cliente.setModoActual(ManejadorCliente.MODO_MENU);
        clientesConectados.add(cliente);

        int saldo = JugadorDAO.obtenerSaldo(nombre);
        actualizarEmblemaEnMemoria(cliente);

        String cmdOk = esRegistro ? Protocolo.REGISTRO_OK : Protocolo.LOGIN_OK;
        cliente.enviar(cmdOk + Protocolo.SEP + nombre + Protocolo.SEP + saldo);
        enviarPerfilCompleto(cliente);
        enviarEstadoSalas(cliente);

        vista.agregarLog((esRegistro ? "Nuevo usuario registrado: " : "Login exitoso: ")
                + nombre + " (Fichas: " + saldo + ")");
        actualizarResumenConectados();
    }

    private void enviarPerfilCompleto(ManejadorCliente cliente) {
        String nombre = cliente.getJugador().getNombre();
        int saldo = JugadorDAO.obtenerSaldo(nombre);
        String[] equipados = JugadorDAO.obtenerEquipados(nombre);
        List<String> inventario = JugadorDAO.obtenerInventario(nombre);

        actualizarEmblemaEnMemoria(cliente);

        String invTexto = String.join(",", inventario);
        cliente.enviar(Protocolo.PERFIL
                + Protocolo.SEP + saldo
                + Protocolo.SEP + equipados[0]
                + Protocolo.SEP + equipados[1]
                + Protocolo.SEP + equipados[2]
                + Protocolo.SEP + invTexto);
    }

    private void actualizarEmblemaEnMemoria(ManejadorCliente cliente) {
        String[] equipados = JugadorDAO.obtenerEquipados(cliente.getJugador().getNombre());
        ItemTienda item = CatalogoTienda.getItem(equipados[2]);
        cliente.setEmblemaSimbolo(item != null ? item.getClaveRecurso() : "");
    }

    // ==================== TIENDA Y BONO DIARIO ====================

    private void gestionarComprarItem(ManejadorCliente cliente, String itemId) {
        ItemTienda item = CatalogoTienda.getItem(itemId);
        if (item == null || item.esGratis()) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Artículo no válido.");
            return;
        }

        String nombre = cliente.getJugador().getNombre();
        String res = JugadorDAO.comprarItem(nombre, itemId, item.getPrecio());

        if (res.startsWith("OK|")) {
            String nuevoSaldo = res.substring(3);
            vista.agregarLog(nombre + " compró " + item.getNombre() + " (" + item.getPrecio() + " fichas).");
            vista.cargarJugadores();
            cliente.enviar(Protocolo.COMPRA_OK + Protocolo.SEP + itemId + Protocolo.SEP + nuevoSaldo);
            enviarPerfilCompleto(cliente);
        } else if ("SIN_SALDO".equals(res)) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No tienes suficientes fichas para comprar " + item.getNombre() + ".");
        } else if ("YA_COMPRADO".equals(res)) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Ya tienes este artículo en tu inventario.");
        } else {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Error al procesar la compra.");
        }
    }

    private void gestionarEquiparItem(ManejadorCliente cliente, String itemId) {
        ItemTienda item = CatalogoTienda.getItem(itemId);
        if (item == null) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Artículo no encontrado.");
            return;
        }

        String nombre = cliente.getJugador().getNombre();
        boolean ok = JugadorDAO.equiparItem(nombre, item.getCategoria(), itemId, item.esGratis());
        if (ok) {
            actualizarEmblemaEnMemoria(cliente);
            cliente.enviar(Protocolo.EQUIPAR_OK + Protocolo.SEP + itemId);
            enviarPerfilCompleto(cliente);
            vista.agregarLog(nombre + " equipó: " + item.getNombre());
        } else {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Primero debes comprar este artículo en la tienda.");
        }
    }

    private void gestionarBonoDiario(ManejadorCliente cliente) {
        String nombre = cliente.getJugador().getNombre();
        String res = JugadorDAO.reclamarBonoDiario(nombre);
        if (res.startsWith("OK|")) {
            String nuevoSaldo = res.substring(3);
            vista.agregarLog(nombre + " reclamó el bono diario (+100 fichas). Saldo: " + nuevoSaldo);
            vista.cargarJugadores();
            cliente.enviar(Protocolo.BONO_OK + Protocolo.SEP + nuevoSaldo);
            enviarPerfilCompleto(cliente);
        } else if ("YA_RECLAMADO".equals(res)) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Ya has cobrado tu bono diario hoy. ¡Vuelve mañana!");
        } else {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No se pudo procesar el bono diario.");
        }
    }

    // ==================== MODO INDIVIDUAL Y MANOS ====================

    private void gestionarEntrarSolo(ManejadorCliente cliente) {
        abandonarTorneoSiProcede(cliente, false);
        cliente.setModoActual(ManejadorCliente.MODO_SOLO);
        cliente.setEnMano(false);
        cliente.setApuestaActual(0);
        cliente.getJugador().vaciarMano();
        cliente.getCrupierPropio().vaciarMano();

        int saldo = JugadorDAO.obtenerSaldo(cliente.getJugador().getNombre());
        cliente.enviar(Protocolo.SALDO + Protocolo.SEP + saldo);
        cliente.enviar(Protocolo.ESTADO + Protocolo.SEP + "Arrastra tus fichas al círculo y pulsa el mazo para repartir.");
    }

    private void gestionarSalirModo(ManejadorCliente cliente) {
        abandonarTorneoSiProcede(cliente, false);
        cliente.setModoActual(ManejadorCliente.MODO_MENU);
        cliente.setEnMano(false);
        cliente.setApuestaActual(0);
        cliente.getJugador().vaciarMano();
        cliente.getCrupierPropio().vaciarMano();
        enviarPerfilCompleto(cliente);
        enviarEstadoSalasATodos();
    }

    private void gestionarApostar(ManejadorCliente cliente, int cantidad) {
        if (cliente.isEnMano()) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Termina tu mano actual antes de volver a apostar.");
            return;
        }
        if (cantidad <= 0) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "La apuesta debe ser mayor que 0.");
            return;
        }

        String modo = cliente.getModoActual();
        String nombre = cliente.getJugador().getNombre();

        if (ManejadorCliente.MODO_SOLO.equals(modo)) {
            int nuevoSaldo = JugadorDAO.modificarSaldo(nombre, -cantidad);
            if (nuevoSaldo < 0) {
                cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Saldo insuficiente para apostar " + cantidad + " fichas.");
                return;
            }
            cliente.enviar(Protocolo.SALDO + Protocolo.SEP + nuevoSaldo);
        } else if (ManejadorCliente.MODO_TORNEO_JUGANDO.equals(modo)) {
            if (cliente.getFichasTorneo() < cantidad) {
                cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No tienes " + cantidad + " fichas de torneo disponibles.");
                return;
            }
            cliente.setFichasTorneo(cliente.getFichasTorneo() - cantidad);
            cliente.enviar(Protocolo.SALDO + Protocolo.SEP + cliente.getFichasTorneo());
            difundirMarcadorSala(salasTorneo.get(cliente.getSalaTorneoId()));
        } else {
            return;
        }

        cliente.setApuestaActual(cantidad);
        cliente.setEnMano(true);
        cliente.getJugador().vaciarMano();
        cliente.getCrupierPropio().vaciarMano();

        // Reparto inicial: 2 cartas jugador, 2 cartas crupier
        cliente.getJugador().recibirCarta(cliente.sacarCartaPropia());
        cliente.getCrupierPropio().recibirCarta(cliente.sacarCartaPropia());
        cliente.getJugador().recibirCarta(cliente.sacarCartaPropia());
        cliente.getCrupierPropio().recibirCarta(cliente.sacarCartaPropia());

        vista.agregarLog("[" + modo + "] " + nombre + " apuesta " + cantidad + " fichas.");
        enviarEstadoMesa(cliente, true);

        int puntosIniciales = cliente.getJugador().calcularPuntos();
        if (puntosIniciales == 21) {
            resolverManoJugador(cliente, true);
        } else {
            cliente.enviar(Protocolo.TURNO + Protocolo.SEP + Protocolo.TURNO_TUYO);
        }
    }

    private void gestionarPedirCarta(ManejadorCliente cliente) {
        if (!cliente.isEnMano()) return;

        Carta nueva = cliente.sacarCartaPropia();
        cliente.getJugador().recibirCarta(nueva);
        int puntos = cliente.getJugador().calcularPuntos();

        enviarEstadoMesa(cliente, true);

        if (puntos >= 21) {
            resolverManoJugador(cliente, false);
        } else {
            cliente.enviar(Protocolo.TURNO + Protocolo.SEP + Protocolo.TURNO_TUYO);
        }
    }

    private void gestionarPlantarse(ManejadorCliente cliente) {
        if (!cliente.isEnMano()) return;
        resolverManoJugador(cliente, false);
    }

    private void gestionarDoblar(ManejadorCliente cliente) {
        if (!cliente.isEnMano() || cliente.getJugador().getMano().size() != 2) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Solo puedes doblar con tus 2 cartas iniciales.");
            return;
        }

        int extra = cliente.getApuestaActual();
        String modo = cliente.getModoActual();
        String nombre = cliente.getJugador().getNombre();

        if (ManejadorCliente.MODO_SOLO.equals(modo)) {
            int nuevoSaldo = JugadorDAO.modificarSaldo(nombre, -extra);
            if (nuevoSaldo < 0) {
                cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No tienes fichas suficientes para doblar.");
                return;
            }
            cliente.enviar(Protocolo.SALDO + Protocolo.SEP + nuevoSaldo);
        } else if (ManejadorCliente.MODO_TORNEO_JUGANDO.equals(modo)) {
            if (cliente.getFichasTorneo() < extra) {
                cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No tienes fichas de torneo suficientes para doblar.");
                return;
            }
            cliente.setFichasTorneo(cliente.getFichasTorneo() - extra);
            cliente.enviar(Protocolo.SALDO + Protocolo.SEP + cliente.getFichasTorneo());
            difundirMarcadorSala(salasTorneo.get(cliente.getSalaTorneoId()));
        } else {
            return;
        }

        cliente.setApuestaActual(extra * 2);
        cliente.getJugador().recibirCarta(cliente.sacarCartaPropia());
        enviarEstadoMesa(cliente, true);
        resolverManoJugador(cliente, false);
    }

    private void resolverManoJugador(ManejadorCliente cliente, boolean esBlackjackNatural) {
        int puntosJugador = cliente.getJugador().calcularPuntos();
        Jugador crupier = cliente.getCrupierPropio();

        // El crupier roba hasta 17 si el jugador no se ha pasado
        if (puntosJugador <= 21) {
            while (crupier.calcularPuntos() < 17) {
                crupier.recibirCarta(cliente.sacarCartaPropia());
            }
        }

        int puntosCrupier = crupier.calcularPuntos();
        int apuesta = cliente.getApuestaActual();
        boolean crupierBlackjack = (crupier.getMano().size() == 2 && puntosCrupier == 21);

        String resultadoBD;
        int devolucionTotal;
        String mensaje;

        if (puntosJugador > 21) {
            resultadoBD = "PERDIDA";
            devolucionTotal = 0;
            mensaje = "DERROTA (-" + apuesta + "): Te pasaste con " + puntosJugador + ".";
        } else if (esBlackjackNatural && !crupierBlackjack) {
            resultadoBD = "GANADA";
            devolucionTotal = apuesta * 2 + (apuesta + 1) / 2; // Pago 3:2
            int gananciaNeta = devolucionTotal - apuesta;
            mensaje = "¡BLACKJACK NATURAL! (+" + gananciaNeta + "): 21 contra " + puntosCrupier + ".";
        } else if (puntosCrupier > 21 || puntosJugador > puntosCrupier) {
            resultadoBD = "GANADA";
            devolucionTotal = apuesta * 2;
            mensaje = "¡VICTORIA! (+" + apuesta + "): " + puntosJugador + " vs " + puntosCrupier + " del crupier.";
        } else if (puntosJugador == puntosCrupier) {
            resultadoBD = "EMPATADA";
            devolucionTotal = apuesta;
            mensaje = "EMPATE (recuperas " + apuesta + "): " + puntosJugador + " puntos ambos.";
        } else {
            resultadoBD = "PERDIDA";
            devolucionTotal = 0;
            mensaje = "DERROTA (-" + apuesta + "): " + puntosJugador + " vs " + puntosCrupier + " del crupier.";
        }

        cliente.setEnMano(false);
        cliente.setApuestaActual(0);

        String nombre = cliente.getJugador().getNombre();
        int saldoVisibleTrasMano;

        if (ManejadorCliente.MODO_SOLO.equals(cliente.getModoActual())) {
            JugadorDAO.registrarResultadoYSaldo(nombre, resultadoBD, devolucionTotal);
            saldoVisibleTrasMano = JugadorDAO.obtenerSaldo(nombre);
            vista.cargarJugadores();
        } else {
            // En torneo registramos estadísticas de manos pero las fichas son temporales del torneo
            JugadorDAO.registrarResultadoYSaldo(nombre, resultadoBD, 0);
            cliente.setFichasTorneo(cliente.getFichasTorneo() + devolucionTotal);
            saldoVisibleTrasMano = cliente.getFichasTorneo();
            difundirMarcadorSala(salasTorneo.get(cliente.getSalaTorneoId()));
        }

        vista.agregarLog("  -> " + nombre + " (" + cliente.getModoActual() + "): " + resultadoBD
                + " [" + puntosJugador + " vs " + puntosCrupier + "] | Fichas: " + saldoVisibleTrasMano);

        if (cliente.isActivo()) {
            enviarEstadoMesa(cliente, false);
            cliente.enviar(Protocolo.FIN_RONDA
                    + Protocolo.SEP + Protocolo.codificarTexto(mensaje)
                    + Protocolo.SEP + saldoVisibleTrasMano);
        }
    }

    // ==================== TORNEOS MULTIJUGADOR CONTRARRELOJ ====================

    private void gestionarUnirseTorneo(ManejadorCliente cliente, String salaId) {
        SalaActiva sala = salasTorneo.get(salaId);
        if (sala == null) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Sala de torneo no encontrada.");
            return;
        }
        if (sala.enCurso) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + sala.config.getNombre()
                    + " está en plena partida (" + sala.segundosRestantes + "s restantes). Espera o elige otra.");
            return;
        }
        if (sala.jugadores.size() >= sala.config.getMaxJugadores()) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "La sala está llena.");
            return;
        }

        int saldoActual = JugadorDAO.obtenerSaldo(cliente.getJugador().getNombre());
        if (saldoActual < sala.config.getEntrada()) {
            cliente.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "Necesitas al menos "
                    + sala.config.getEntrada() + " fichas para entrar en " + sala.config.getNombre() + ".");
            return;
        }

        abandonarTorneoSiProcede(cliente, false);

        sala.jugadores.add(cliente);
        cliente.setSalaTorneoId(salaId);
        cliente.setModoActual(ManejadorCliente.MODO_TORNEO_ESPERA);

        vista.agregarLog(cliente.getJugador().getNombre() + " entra en espera en "
                + sala.config.getNombre() + " (" + sala.jugadores.size() + "/" + sala.config.getMaxJugadores() + ")");

        notificarEsperaSala(sala);
        enviarEstadoSalasATodos();

        if (sala.jugadores.size() >= sala.config.getMinJugadores() && sala.cuentaAtrasInicio < 0) {
            iniciarCuentaAtrasSala(sala);
        }
    }

    private void iniciarCuentaAtrasSala(SalaActiva sala) {
        sala.cuentaAtrasInicio = CUENTA_ATRAS_SALA_SEG;
        notificarEsperaSala(sala);

        sala.tareaReloj = planificador.scheduleAtFixedRate(() -> tickCuentaAtrasSala(sala),
                1, 1, TimeUnit.SECONDS);
    }

    private synchronized void tickCuentaAtrasSala(SalaActiva sala) {
        if (!servidorActivo || sala.enCurso) return;

        if (sala.jugadores.size() < sala.config.getMinJugadores()) {
            cancelarRelojSala(sala);
            sala.cuentaAtrasInicio = -1;
            notificarEsperaSala(sala);
            return;
        }

        sala.cuentaAtrasInicio--;
        if (sala.cuentaAtrasInicio <= 0) {
            cancelarRelojSala(sala);
            arrancarTorneo(sala);
        } else {
            notificarEsperaSala(sala);
        }
    }

    private void arrancarTorneo(SalaActiva sala) {
        // Verificar y cobrar entrada real en MySQL a todos los jugadores de la sala
        List<ManejadorCliente> listos = new ArrayList<>();
        for (ManejadorCliente c : new ArrayList<>(sala.jugadores)) {
            int nuevoSaldo = JugadorDAO.modificarSaldo(c.getJugador().getNombre(), -sala.config.getEntrada());
            if (nuevoSaldo >= 0) {
                listos.add(c);
            } else {
                sala.jugadores.remove(c);
                c.setSalaTorneoId(null);
                c.setModoActual(ManejadorCliente.MODO_MENU);
                c.enviar(Protocolo.ERROR_ACCION + Protocolo.SEP + "No tenías saldo suficiente al iniciarse el torneo.");
            }
        }

        if (listos.size() < sala.config.getMinJugadores()) {
            // Reembolsar si alguien quedó solo tras la verificación
            for (ManejadorCliente c : listos) {
                JugadorDAO.modificarSaldo(c.getJugador().getNombre(), sala.config.getEntrada());
                c.setModoActual(ManejadorCliente.MODO_TORNEO_ESPERA);
            }
            sala.cuentaAtrasInicio = -1;
            notificarEsperaSala(sala);
            enviarEstadoSalasATodos();
            return;
        }

        sala.enCurso = true;
        sala.cuentaAtrasInicio = -1;
        sala.segundosRestantes = sala.config.getDuracionSegundos();
        vista.cargarJugadores();

        vista.agregarLog("=== TORNEO INICIADO: " + sala.config.getNombre() + " (" + listos.size()
                + " jugadores | Premio: " + sala.config.getPremioPrimero() + ") ===");
        vista.actualizarTurno("Torneo " + sala.config.getNombre());

        for (ManejadorCliente c : listos) {
            c.setModoActual(ManejadorCliente.MODO_TORNEO_JUGANDO);
            c.setFichasTorneo(sala.config.getFichasIniciales());
            c.setEnMano(false);
            c.setApuestaActual(0);
            c.reiniciarBarajaPropia();
            c.getJugador().vaciarMano();
            c.getCrupierPropio().vaciarMano();

            c.enviar(Protocolo.TORNEO_INICIO
                    + Protocolo.SEP + sala.config.getId()
                    + Protocolo.SEP + sala.config.getNombre()
                    + Protocolo.SEP + sala.segundosRestantes
                    + Protocolo.SEP + sala.config.getFichasIniciales()
                    + Protocolo.SEP + sala.config.getPremioPrimero());
        }

        difundirMarcadorSala(sala);
        enviarEstadoSalasATodos();

        sala.tareaReloj = planificador.scheduleAtFixedRate(() -> tickTorneoEnCurso(sala),
                1, 1, TimeUnit.SECONDS);
    }

    private synchronized void tickTorneoEnCurso(SalaActiva sala) {
        if (!servidorActivo || !sala.enCurso) return;

        sala.segundosRestantes--;
        for (ManejadorCliente c : sala.jugadores) {
            c.enviar(Protocolo.TORNEO_TIEMPO + Protocolo.SEP + Math.max(0, sala.segundosRestantes));
        }

        if (sala.segundosRestantes <= 0 || sala.jugadores.size() <= 1) {
            finalizarTorneo(sala);
        }
    }

    private void finalizarTorneo(SalaActiva sala) {
        cancelarRelojSala(sala);
        sala.enCurso = false;

        // Si alguien estaba a mitad de una mano al agotarse el tiempo, le devolvemos su apuesta en juego
        for (ManejadorCliente c : sala.jugadores) {
            if (c.isEnMano()) {
                c.setFichasTorneo(c.getFichasTorneo() + c.getApuestaActual());
                c.setEnMano(false);
                c.setApuestaActual(0);
            }
        }

        List<ManejadorCliente> clasificacion = new ArrayList<>(sala.jugadores);
        clasificacion.sort(Comparator.comparingInt(ManejadorCliente::getFichasTorneo).reversed());

        if (!clasificacion.isEmpty()) {
            int maxFichas = clasificacion.get(0).getFichasTorneo();
            List<ManejadorCliente> ganadores = new ArrayList<>();
            for (ManejadorCliente c : clasificacion) {
                if (c.getFichasTorneo() == maxFichas) {
                    ganadores.add(c);
                }
            }

            int premioPorGanador = sala.config.getPremioPrimero() / ganadores.size();
            StringBuilder nombresGanadores = new StringBuilder();
            for (int i = 0; i < ganadores.size(); i++) {
                ManejadorCliente g = ganadores.get(i);
                JugadorDAO.modificarSaldo(g.getJugador().getNombre(), premioPorGanador);
                if (i > 0) nombresGanadores.append(", ");
                nombresGanadores.append(g.getJugador().getNombre());
            }

            StringBuilder resumen = new StringBuilder();
            resumen.append("TORNEO FINALIZADO — ").append(sala.config.getNombre()).append("\n");
            resumen.append("Ganador/es: ").append(nombresGanadores)
                    .append(" (+").append(premioPorGanador).append(" fichas a MySQL)\n\n");

            int pos = 1;
            for (ManejadorCliente c : clasificacion) {
                resumen.append(pos++).append(". ")
                        .append(c.getJugador().getNombre())
                        .append(" — ").append(c.getFichasTorneo()).append(" fichas\n");
            }

            vista.agregarLog("Torneo " + sala.config.getNombre() + " ganado por " + nombresGanadores
                    + " (+" + premioPorGanador + " fichas).");
            vista.cargarJugadores();

            String resumenCodificado = Protocolo.codificarTexto(resumen.toString());
            for (ManejadorCliente c : clasificacion) {
                int saldoReal = JugadorDAO.obtenerSaldo(c.getJugador().getNombre());
                c.setModoActual(ManejadorCliente.MODO_MENU);
                c.setSalaTorneoId(null);
                c.setFichasTorneo(0);
                c.enviar(Protocolo.TORNEO_FIN + Protocolo.SEP + resumenCodificado + Protocolo.SEP + saldoReal);
                enviarPerfilCompleto(c);
            }
        }

        sala.jugadores.clear();
        sala.segundosRestantes = 0;
        vista.actualizarTurno("Salas listas");
        enviarEstadoSalasATodos();
    }

    private void abandonarTorneoSiProcede(ManejadorCliente cliente, boolean porDesconexion) {
        String salaId = cliente.getSalaTorneoId();
        if (salaId == null) return;

        SalaActiva sala = salasTorneo.get(salaId);
        cliente.setSalaTorneoId(null);
        cliente.setFichasTorneo(0);
        cliente.setEnMano(false);
        cliente.setApuestaActual(0);

        if (sala == null) return;
        sala.jugadores.remove(cliente);

        if (!sala.enCurso) {
            if (sala.jugadores.size() < sala.config.getMinJugadores()) {
                cancelarRelojSala(sala);
                sala.cuentaAtrasInicio = -1;
            }
            notificarEsperaSala(sala);
        } else {
            difundirMarcadorSala(sala);
            if (sala.jugadores.size() <= 1) {
                finalizarTorneo(sala);
            }
        }

        if (!porDesconexion) {
            enviarEstadoSalasATodos();
        }
    }

    private void notificarEsperaSala(SalaActiva sala) {
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < sala.jugadores.size(); i++) {
            if (i > 0) nombres.append(", ");
            nombres.append(sala.jugadores.get(i).getJugador().getNombre());
        }
        String payload = Protocolo.TORNEO_ESPERA
                + Protocolo.SEP + sala.config.getId()
                + Protocolo.SEP + sala.config.getNombre()
                + Protocolo.SEP + sala.jugadores.size()
                + Protocolo.SEP + sala.config.getMaxJugadores()
                + Protocolo.SEP + sala.cuentaAtrasInicio
                + Protocolo.SEP + nombres;

        for (ManejadorCliente c : sala.jugadores) {
            c.enviar(payload);
        }
    }

    private void difundirMarcadorSala(SalaActiva sala) {
        if (sala == null || !sala.enCurso) return;

        List<ManejadorCliente> ordenados = new ArrayList<>(sala.jugadores);
        ordenados.sort(Comparator.comparingInt(ManejadorCliente::getFichasTorneo).reversed());

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordenados.size(); i++) {
            ManejadorCliente c = ordenados.get(i);
            if (i > 0) sb.append(";");
            sb.append(c.getJugador().getNombre())
              .append(":")
              .append(c.getEmblemaSimbolo())
              .append(":")
              .append(c.getFichasTorneo());
        }

        String payload = Protocolo.TORNEO_MARCADOR + Protocolo.SEP + sb;
        for (ManejadorCliente c : sala.jugadores) {
            c.enviar(payload);
        }
    }

    private void enviarEstadoSalas(ManejadorCliente cliente) {
        cliente.enviar(construirPayloadSalas());
    }

    private void enviarEstadoSalasATodos() {
        String payload = construirPayloadSalas();
        for (ManejadorCliente c : clientesConectados) {
            c.enviar(payload);
        }
    }

    private String construirPayloadSalas() {
        StringBuilder sb = new StringBuilder();
        boolean primero = true;
        for (SalaActiva sala : salasTorneo.values()) {
            if (!primero) sb.append(";");
            primero = false;
            sb.append(sala.config.getId()).append(":")
              .append(sala.jugadores.size()).append(":")
              .append(sala.config.getMaxJugadores()).append(":")
              .append(sala.enCurso ? "1" : "0").append(":")
              .append(sala.segundosRestantes);
        }
        return Protocolo.SALAS_ESTADO + Protocolo.SEP + sb;
    }

    private void cancelarRelojSala(SalaActiva sala) {
        if (sala.tareaReloj != null) {
            sala.tareaReloj.cancel(false);
            sala.tareaReloj = null;
        }
    }

    // ==================== DESCONEXIÓN Y UTILIDADES ====================

    public synchronized void desconectarCliente(ManejadorCliente cliente) {
        boolean estaba = clientesConectados.remove(cliente);
        if (!estaba) return;

        abandonarTorneoSiProcede(cliente, true);
        vista.agregarLog("Jugador desconectado: " + cliente.getNombreSeguro());
        actualizarResumenConectados();
        enviarEstadoSalasATodos();
    }

    public void registrarEventoRed(String mensaje) {
        vista.agregarLog(mensaje);
    }

    private void enviarEstadoMesa(ManejadorCliente cliente, boolean ocultarSegundaCrupier) {
        String cartasJugador = formatearMano(cliente.getJugador().getMano(), false);
        int ptsJugador = cliente.getJugador().calcularPuntos();

        Jugador crupier = cliente.getCrupierPropio();
        String cartasCrupier = formatearMano(crupier.getMano(), ocultarSegundaCrupier);
        int ptsCrupier = ocultarSegundaCrupier
                ? (crupier.getMano().isEmpty() ? 0 : crupier.getMano().get(0).getValor())
                : crupier.calcularPuntos();

        cliente.enviar(Protocolo.MESA
                + Protocolo.SEP + cartasJugador
                + Protocolo.SEP + ptsJugador
                + Protocolo.SEP + cartasCrupier
                + Protocolo.SEP + ptsCrupier);
    }

    private String formatearMano(List<Carta> mano, boolean ocultarSegunda) {
        if (mano.isEmpty()) return "-";
        if (ocultarSegunda && mano.size() >= 2) {
            return mano.get(0).toString() + ", [Oculta]";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mano.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(mano.get(i).toString());
        }
        return sb.toString();
    }

    private void actualizarResumenConectados() {
        StringBuilder nombres = new StringBuilder();
        for (int i = 0; i < clientesConectados.size(); i++) {
            if (i > 0) nombres.append(", ");
            nombres.append(clientesConectados.get(i).getJugador().getNombre());
        }
        vista.actualizarConectados(clientesConectados.size(), nombres.toString());
    }

    private int parseEnteroSeguro(String valor) {
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            VistaServidor vista = new VistaServidor();
            vista.setLocationRelativeTo(null);
            new ServidorBlackjack(vista);
            vista.setVisible(true);
        });
    }
}