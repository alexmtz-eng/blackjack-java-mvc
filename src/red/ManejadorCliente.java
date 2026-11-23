package red;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import modelo.Baraja;
import modelo.Carta;
import modelo.Jugador;

/**
 * Hilo dedicado a gestionar la comunicación TCP y el estado de partida de un cliente concreto.
 *
 * @author Alejandro Martínez Torres
 * @version 3.0
 * @since 2026-11-23
 */
public class ManejadorCliente implements Runnable {

    public static final String MODO_MENU = "MENU";
    public static final String MODO_SOLO = "SOLO";
    public static final String MODO_TORNEO_ESPERA = "TORNEO_ESPERA";
    public static final String MODO_TORNEO_JUGANDO = "TORNEO_JUGANDO";

    private final Socket socket;
    private final ServidorBlackjack servidor;

    private BufferedReader entrada;
    private PrintWriter salida;

    private Jugador jugador;
    private final Jugador crupierPropio = new Jugador("Crupier");
    private Baraja barajaPropia = new Baraja();

    private boolean autenticado = false;
    private volatile boolean activo = true;

    // Estado de juego y modo actual
    private String modoActual = MODO_MENU;
    private boolean enMano = false;
    private int apuestaActual = 0;

    // Estado de torneo y cosmético visible en marcador
    private String salaTorneoId = null;
    private int fichasTorneo = 0;
    private String emblemaSimbolo = "";

    public ManejadorCliente(Socket socket, ServidorBlackjack servidor) {
        this.socket = socket;
        this.servidor = servidor;
        this.barajaPropia.barajar();
    }

    @Override
    public void run() {
        try {
            entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            salida = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            String linea;
            while (activo && (linea = entrada.readLine()) != null) {
                servidor.procesarMensajeCliente(this, linea);
            }
        } catch (IOException e) {
            if (activo) {
                servidor.registrarEventoRed("Conexión interrumpida con " + getNombreSeguro() + ".");
            }
        } finally {
            activo = false;
            servidor.desconectarCliente(this);
            cerrar();
        }
    }

    public Carta sacarCartaPropia() {
        Carta carta = barajaPropia.repartirCarta();
        if (carta == null) {
            barajaPropia = new Baraja();
            barajaPropia.barajar();
            carta = barajaPropia.repartirCarta();
        }
        return carta;
    }

    public void reiniciarBarajaPropia() {
        barajaPropia = new Baraja();
        barajaPropia.barajar();
    }

    public synchronized void enviar(String mensaje) {
        if (salida != null && activo) {
            salida.println(mensaje);
        }
    }

    public void cerrar() {
        activo = false;
        try {
            if (entrada != null) entrada.close();
        } catch (IOException ignored) {}
        if (salida != null) {
            salida.close();
        }
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }

    public String getNombreSeguro() {
        return (jugador != null) ? jugador.getNombre() : socket.getRemoteSocketAddress().toString();
    }

    public Jugador getJugador() { return jugador; }
    public void setJugador(Jugador jugador) { this.jugador = jugador; }

    public Jugador getCrupierPropio() { return crupierPropio; }

    public boolean isAutenticado() { return autenticado; }
    public void setAutenticado(boolean autenticado) { this.autenticado = autenticado; }

    public boolean isActivo() { return activo; }

    public String getModoActual() { return modoActual; }
    public void setModoActual(String modoActual) { this.modoActual = modoActual; }

    public boolean isEnMano() { return enMano; }
    public void setEnMano(boolean enMano) { this.enMano = enMano; }

    public int getApuestaActual() { return apuestaActual; }
    public void setApuestaActual(int apuestaActual) { this.apuestaActual = apuestaActual; }

    public String getSalaTorneoId() { return salaTorneoId; }
    public void setSalaTorneoId(String salaTorneoId) { this.salaTorneoId = salaTorneoId; }

    public int getFichasTorneo() { return fichasTorneo; }
    public void setFichasTorneo(int fichasTorneo) { this.fichasTorneo = fichasTorneo; }

    public String getEmblemaSimbolo() { return emblemaSimbolo; }
    public void setEmblemaSimbolo(String emblemaSimbolo) {
        this.emblemaSimbolo = (emblemaSimbolo == null) ? "" : emblemaSimbolo;
    }
}