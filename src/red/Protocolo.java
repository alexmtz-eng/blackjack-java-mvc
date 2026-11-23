package red;

/**
 * Definición del protocolo de mensajes TCP entre el cliente y el servidor de Blackjack.
 *
 * @author Alejandro Martínez Torres
 * @version 3.0
 * @since 2026-11-23
 */
public final class Protocolo {

    public static final int PUERTO = 5555;
    public static final String SEP = "|";
    public static final String SEP_REGEX = "\\|";

    // --- Comandos Cliente -> Servidor ---
    public static final String LOGIN = "LOGIN";
    public static final String REGISTRO = "REGISTRO";
    public static final String ENTRAR_SOLO = "ENTRAR_SOLO";
    public static final String APOSTAR = "APOSTAR";
    public static final String LISTO = "LISTO"; // Compatibilidad apuesta rápida
    public static final String PEDIR = "PEDIR";
    public static final String PLANTARSE = "PLANTARSE";
    public static final String DOBLAR = "DOBLAR";
    public static final String SALIR_MODO = "SALIR_MODO";

    // Torneos multijugador
    public static final String VER_SALAS = "VER_SALAS";
    public static final String UNIRSE_TORNEO = "UNIRSE_TORNEO";

    // Perfil, tienda y bono diario
    public static final String VER_PERFIL = "VER_PERFIL";
    public static final String COMPRAR = "COMPRAR";
    public static final String EQUIPAR = "EQUIPAR";
    public static final String BONO_DIARIO = "BONO_DIARIO";

    // Consultas y desconexión
    public static final String STATS = "STATS";
    public static final String RANKING = "RANKING";
    public static final String DESCONECTAR = "DESCONECTAR";

    // --- Comandos Servidor -> Cliente ---
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String LOGIN_ERROR = "LOGIN_ERROR";
    public static final String REGISTRO_OK = "REGISTRO_OK";
    public static final String REGISTRO_ERROR = "REGISTRO_ERROR";

    public static final String PERFIL = "PERFIL";
    public static final String SALDO = "SALDO";
    public static final String COMPRA_OK = "COMPRA_OK";
    public static final String EQUIPAR_OK = "EQUIPAR_OK";
    public static final String BONO_OK = "BONO_OK";
    public static final String ERROR_ACCION = "ERROR_ACCION";

    public static final String ESTADO = "ESTADO";
    public static final String MESA = "MESA";
    public static final String TURNO = "TURNO";
    public static final String FIN_RONDA = "FIN_RONDA";
    public static final String INFO = "INFO";

    // Eventos de torneo en tiempo real
    public static final String SALAS_ESTADO = "SALAS_ESTADO";
    public static final String TORNEO_ESPERA = "TORNEO_ESPERA";
    public static final String TORNEO_INICIO = "TORNEO_INICIO";
    public static final String TORNEO_TIEMPO = "TORNEO_TIEMPO";
    public static final String TORNEO_MARCADOR = "TORNEO_MARCADOR";
    public static final String TORNEO_FIN = "TORNEO_FIN";

    public static final String TURNO_TUYO = "TUYO";
    public static final String TURNO_ESPERA = "ESPERA";

    private Protocolo() {}

    public static String codificarTexto(String texto) {
        if (texto == null) return "";
        return texto.replace("\r", "").replace("\n", "\\n");
    }

    public static String decodificarTexto(String texto) {
        if (texto == null) return "";
        return texto.replace("\\n", "\n");
    }
}