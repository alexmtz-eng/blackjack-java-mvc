package modelo;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo centralizado de salas de torneo multijugador y artículos cosméticos de la tienda.
 * Compartido entre servidor (validación de precios y premios) y cliente (interfaz gráfica).
 *
 * @author Alejandro Martínez Torres
 * @version 1.0
 * @since 2026-11-23
 */
public final class CatalogoTienda {

    public enum Categoria {
        TAPETE, REVERSO, EMBLEMA
    }

    public static class ItemTienda {
        private final String id;
        private final String nombre;
        private final Categoria categoria;
        private final int precio;
        private final String descripcion;
        private final Color colorCentro;
        private final Color colorBorde;
        private final String claveRecurso;

        public ItemTienda(String id, String nombre, Categoria categoria, int precio,
                String descripcion, Color colorCentro, Color colorBorde, String claveRecurso) {
            this.id = id;
            this.nombre = nombre;
            this.categoria = categoria;
            this.precio = precio;
            this.descripcion = descripcion;
            this.colorCentro = colorCentro;
            this.colorBorde = colorBorde;
            this.claveRecurso = claveRecurso;
        }

        public String getId() { return id; }
        public String getNombre() { return nombre; }
        public Categoria getCategoria() { return categoria; }
        public int getPrecio() { return precio; }
        public String getDescripcion() { return descripcion; }
        public Color getColorCentro() { return colorCentro; }
        public Color getColorBorde() { return colorBorde; }
        public String getClaveRecurso() { return claveRecurso; }
        public boolean esGratis() { return precio <= 0; }
    }

    public static class SalaTorneo {
        private final String id;
        private final String nombre;
        private final int entrada;
        private final int premioPrimero;
        private final int fichasIniciales;
        private final int duracionSegundos;
        private final int minJugadores;
        private final int maxJugadores;

        public SalaTorneo(String id, String nombre, int entrada, int premioPrimero,
                int fichasIniciales, int duracionSegundos, int minJugadores, int maxJugadores) {
            this.id = id;
            this.nombre = nombre;
            this.entrada = entrada;
            this.premioPrimero = premioPrimero;
            this.fichasIniciales = fichasIniciales;
            this.duracionSegundos = duracionSegundos;
            this.minJugadores = minJugadores;
            this.maxJugadores = maxJugadores;
        }

        public String getId() { return id; }
        public String getNombre() { return nombre; }
        public int getEntrada() { return entrada; }
        public int getPremioPrimero() { return premioPrimero; }
        public int getFichasIniciales() { return fichasIniciales; }
        public int getDuracionSegundos() { return duracionSegundos; }
        public int getMinJugadores() { return minJugadores; }
        public int getMaxJugadores() { return maxJugadores; }
    }

    private static final Map<String, ItemTienda> ITEMS = new LinkedHashMap<>();
    private static final Map<String, SalaTorneo> SALAS = new LinkedHashMap<>();

    static {
        // --- TAPETES DE MESA (6) ---
        registrarItem(new ItemTienda(
                "TAPETE_VERDE", "Verde Esmeralda", Categoria.TAPETE, 0,
                "Tapete clásico de casino.", new Color(25, 118, 66), new Color(10, 56, 31), null));
        registrarItem(new ItemTienda(
                "TAPETE_AZUL", "Azul Montecarlo", Categoria.TAPETE, 750,
                "Tapete azul marino elegante.", new Color(24, 72, 128), new Color(10, 32, 64), null));
        registrarItem(new ItemTienda(
                "TAPETE_ROJO", "Rojo Terciopelo", Categoria.TAPETE, 2000,
                "Mesa carmesí de altas apuestas.", new Color(132, 26, 36), new Color(62, 10, 16), null));
        registrarItem(new ItemTienda(
                "TAPETE_PURPURA", "Púrpura Imperial", Categoria.TAPETE, 4500,
                "Fieltro violeta de salón real.", new Color(82, 34, 118), new Color(36, 14, 58), null));
        registrarItem(new ItemTienda(
                "TAPETE_NEGRO", "Negro VIP Dorado", Categoria.TAPETE, 8000,
                "Mesa exclusiva salón privado.", new Color(34, 36, 40), new Color(14, 15, 18), null));
        registrarItem(new ItemTienda(
                "TAPETE_ORO", "Salón Oro Viejo", Categoria.TAPETE, 15000,
                "Tapete bronce y oro de gran maestro.", new Color(118, 86, 26), new Color(46, 32, 10), null));

        // --- REVERSOS DE CARTAS (6) ---
        registrarItem(new ItemTienda(
                "REVERSO_AZUL", "Azul Clásico", Categoria.REVERSO, 0,
                "Filigrana tradicional azul y oro.", new Color(28, 68, 148), new Color(218, 176, 72), "Azul Clásico"));
        registrarItem(new ItemTienda(
                "REVERSO_ROJO", "Rojo Casino", Categoria.REVERSO, 800,
                "Reverso clásico en rojo intenso.", new Color(178, 32, 36), new Color(218, 176, 72), "Rojo Casino"));
        registrarItem(new ItemTienda(
                "REVERSO_ESMERALDA", "Esmeralda Real", Categoria.REVERSO, 2200,
                "Diseño en verde joya con filigrana dorada.", new Color(18, 112, 68), new Color(218, 176, 72), "Esmeralda Real"));
        registrarItem(new ItemTienda(
                "REVERSO_PURPURA", "Púrpura Real", Categoria.REVERSO, 4500,
                "Edición imperial en púrpura y plata.", new Color(88, 28, 128), new Color(218, 198, 120), "Púrpura Real"));
        registrarItem(new ItemTienda(
                "REVERSO_NEGRO", "Negro y Oro", Categoria.REVERSO, 8500,
                "Edición de lujo negra con ribete dorado.", new Color(24, 24, 28), new Color(235, 195, 82), "Negro y Oro"));
        registrarItem(new ItemTienda(
                "REVERSO_ORO", "Oro Puro VIP", Categoria.REVERSO, 18000,
                "Baraja dorada reservada para campeones.", new Color(172, 130, 32), new Color(255, 232, 145), "Oro Puro VIP"));

        // --- EMBLEMAS / FIGURAS DE PERFIL (6) ---
        registrarItem(new ItemTienda(
                "EMBLEMA_NINGUNO", "Sin Emblema", Categoria.EMBLEMA, 0,
                "Perfil estándar sin insignia.", new Color(140, 150, 145), new Color(90, 96, 92), ""));
        registrarItem(new ItemTienda(
                "EMBLEMA_PICA", "As de Picas", Categoria.EMBLEMA, 600,
                "Insignia clásica de jugador experto.", new Color(235, 235, 235), new Color(40, 40, 45), "♠"));
        registrarItem(new ItemTienda(
                "EMBLEMA_TREBOL", "Trébol de la Suerte", Categoria.EMBLEMA, 1500,
                "Para quienes siempre rozan el 21.", new Color(46, 184, 96), new Color(20, 92, 48), "♣"));
        registrarItem(new ItemTienda(
                "EMBLEMA_CORONA", "Corona Real", Categoria.EMBLEMA, 5000,
                "Símbolo de campeón de torneos.", new Color(245, 200, 68), new Color(165, 122, 24), "♛"));
        registrarItem(new ItemTienda(
                "EMBLEMA_DIAMANTE", "Diamante VIP", Categoria.EMBLEMA, 12000,
                "Máximo prestigio en la mesa.", new Color(92, 206, 245), new Color(30, 112, 165), "♦"));
        registrarItem(new ItemTienda(
                "EMBLEMA_LEYENDA", "Leyenda del Casino", Categoria.EMBLEMA, 25000,
                "El rango definitivo del salón.", new Color(255, 215, 80), new Color(145, 32, 32), "★"));

        // --- SALAS DE TORNEO MULTIJUGADOR (mínimo 2, máximo 4) ---
        registrarSala(new SalaTorneo("BRONCE", "Mesa Bronce", 100, 500, 500, 120, 2, 4));
        registrarSala(new SalaTorneo("PLATA", "Mesa Plata", 300, 2000, 1000, 180, 2, 4));
        registrarSala(new SalaTorneo("ORO", "Mesa VIP Oro", 1000, 6000, 2500, 240, 2, 4));
    }

    private CatalogoTienda() {}

    private static void registrarItem(ItemTienda item) {
        ITEMS.put(item.getId(), item);
    }

    private static void registrarSala(SalaTorneo sala) {
        SALAS.put(sala.getId(), sala);
    }

    public static ItemTienda getItem(String id) {
        return ITEMS.get(id);
    }

    public static List<ItemTienda> getItemsPorCategoria(Categoria categoria) {
        List<ItemTienda> lista = new ArrayList<>();
        for (ItemTienda item : ITEMS.values()) {
            if (item.getCategoria() == categoria) {
                lista.add(item);
            }
        }
        return lista;
    }

    public static List<ItemTienda> getTodosLosItems() {
        return Collections.unmodifiableList(new ArrayList<>(ITEMS.values()));
    }

    public static SalaTorneo getSala(String id) {
        return SALAS.get(id);
    }

    public static List<SalaTorneo> getSalasTorneo() {
        return Collections.unmodifiableList(new ArrayList<>(SALAS.values()));
    }
}