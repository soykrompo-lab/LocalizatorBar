package com.localizatorbar;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración persistente del mod.
 * Se guarda como JSON en  .minecraft/config/localizatorbar.json
 *
 * Todos los valores que quieras ajustar "a mano" (radio, tamaños, posiciones,
 * colores) están aquí, en un solo sitio, y con sus límites mínimo y máximo.
 */
public final class LocalizatorConfig {

    /** Tipos de visualizador disponibles. */
    public enum Modo {
        RADAR_CIRCULAR("Radar circular"),
        RADAR_CUADRADO("Radar cuadrado"),
        BARRA("Barra direccional");

        /** Texto que se muestra en el menú de ajustes. */
        public final String etiqueta;

        Modo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        /** Devuelve el siguiente modo (cíclico), usado por el botón del menú. */
        public Modo siguiente() {
            Modo[] todos = values();
            return todos[(ordinal() + 1) % todos.length];
        }
    }

    // ------------------------------------------------------------------
    // LÍMITES (cámbialos aquí si quieres permitir valores mayores/menores)
    // ------------------------------------------------------------------
    /** Radio de detección en bloques. */
    public static final int RADIO_MIN = 10;
    public static final int RADIO_MAX = 500;

    /** Tamaño del radar (lado / diámetro) en píxeles de GUI. */
    public static final int TAM_RADAR_MIN = 40;
    public static final int TAM_RADAR_MAX = 200;

    /** Dimensiones de la barra direccional en píxeles de GUI. */
    public static final int ANCHO_BARRA_MIN = 80;
    public static final int ANCHO_BARRA_MAX = 400;
    public static final int ALTO_BARRA_MIN = 8;
    public static final int ALTO_BARRA_MAX = 40;

    // ------------------------------------------------------------------
    // VALORES GUARDADOS (con sus valores por defecto)
    // ------------------------------------------------------------------
    /** HUD encendido o apagado (lo alterna la tecla R por defecto). */
    public boolean activo = true;

    /** Visualizador actual. */
    public Modo modo = Modo.RADAR_CIRCULAR;

    /** RADIO DE DETECCIÓN en bloques: solo se muestran jugadores a menos de esta distancia. */
    public int radio = 100;

    /** TAMAÑO DEL RADAR en píxeles (diámetro del círculo o lado del cuadrado). */
    public int tamanoRadar = 80;

    /** TAMAÑO DE LA BARRA en píxeles. */
    public int anchoBarra = 200;
    public int altoBarra = 14;

    /** Posición (esquina superior izquierda) del radar en la pantalla. */
    public int xRadar = 10;
    public int yRadar = 10;

    /** Posición de la barra. xBarra = -1 significa "centrada horizontalmente". */
    public int xBarra = -1;
    public int yBarra = 8;

    /** Mostrar "Nombre (24m)" junto a cada jugador. */
    public boolean mostrarNombres = true;

    // Colores en formato ARGB (0xAARRGGBB). Alfa 0xFF = opaco.
    public int colorFondo = 0x90000000;
    public int colorBorde = 0xFFFFFFFF;
    public int colorPuntos = 0xFFFF5555;
    public int colorTexto = 0xFFFFFFFF;

    // ------------------------------------------------------------------
    // CARGA / GUARDADO
    // ------------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LocalizatorConfig instancia = new LocalizatorConfig();

    /** Acceso global a la configuración actual. */
    public static LocalizatorConfig get() {
        return instancia;
    }

    private static Path archivo() {
        return FabricLoader.getInstance().getConfigDir().resolve("localizatorbar.json");
    }

    /** Lee el JSON del disco. Si no existe o está roto, usa los valores por defecto. */
    public static void cargar() {
        Path ruta = archivo();
        if (Files.exists(ruta)) {
            try {
                LocalizatorConfig leida = GSON.fromJson(Files.readString(ruta), LocalizatorConfig.class);
                if (leida != null) {
                    instancia = leida;
                }
            } catch (Exception e) {
                System.err.println("[LocalizatorBar] No se pudo leer la configuración, usando valores por defecto: " + e);
            }
        }
        instancia.sanear();
        guardar(); // reescribe el archivo para añadir campos nuevos si faltaban
    }

    /** Escribe la configuración actual en disco. */
    public static void guardar() {
        instancia.sanear();
        try {
            Files.writeString(archivo(), GSON.toJson(instancia));
        } catch (IOException e) {
            System.err.println("[LocalizatorBar] No se pudo guardar la configuración: " + e);
        }
    }

    /** Fuerza todos los valores a sus rangos válidos. */
    public void sanear() {
        if (modo == null) modo = Modo.RADAR_CIRCULAR;
        radio = limitar(radio, RADIO_MIN, RADIO_MAX);
        tamanoRadar = limitar(tamanoRadar, TAM_RADAR_MIN, TAM_RADAR_MAX);
        anchoBarra = limitar(anchoBarra, ANCHO_BARRA_MIN, ANCHO_BARRA_MAX);
        altoBarra = limitar(altoBarra, ALTO_BARRA_MIN, ALTO_BARRA_MAX);
    }

    /** Restablece las posiciones y tamaños a los valores por defecto. */
    public void restablecerDiseno() {
        tamanoRadar = 80;
        anchoBarra = 200;
        altoBarra = 14;
        xRadar = 10;
        yRadar = 10;
        xBarra = -1;
        yBarra = 8;
    }

    private static int limitar(int valor, int min, int max) {
        return Math.max(min, Math.min(max, valor));
    }
}
