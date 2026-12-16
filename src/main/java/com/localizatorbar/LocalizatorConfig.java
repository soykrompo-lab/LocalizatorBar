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
 */
public final class LocalizatorConfig {

    public enum Modo {
        RADAR_CIRCULAR("Radar circular"),
        RADAR_CUADRADO("Radar cuadrado"),
        BARRA("Barra direccional");

        public final String etiqueta;

        Modo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public Modo siguiente() {
            Modo[] todos = values();
            return todos[(ordinal() + 1) % todos.length];
        }
    }

    // ------------------------------------------------------------------
    // LÍMITES
    // ------------------------------------------------------------------
    public static final int RADIO_MIN = 10;
    public static final int RADIO_MAX = 10000;

    public static final int TAM_RADAR_MIN = 40;
    public static final int TAM_RADAR_MAX = 200;

    public static final int ANCHO_BARRA_MIN = 80;
    public static final int ANCHO_BARRA_MAX = 400;
    public static final int ALTO_BARRA_MIN = 8;
    public static final int ALTO_BARRA_MAX = 40;

    // ------------------------------------------------------------------
    // VALORES GUARDADOS
    // ------------------------------------------------------------------
    public boolean activo = true;
    public Modo modo = Modo.BARRA;

    /** RADIO DE DETECCIÓN en bloques (hasta 10.000). */
    public int radio = 1000;

    /** Saltos de los botones del menú (editable también en el JSON). */
    public int pasoRadioGrande = 1000;
    public int pasoRadioFino = 100;

    /** TAMAÑO DEL RADAR en píxeles. */
    public int tamanoRadar = 80;

    /** TAMAÑO DE LA BARRA en píxeles. */
    public int anchoBarra = 200;
    public int altoBarra = 16;

    /** Posición del radar. */
    public int xRadar = 10;
    public int yRadar = 10;

    /** Posición de la barra (-1 = centrada horizontalmente). */
    public int xBarra = -1;
    public int yBarra = 8;

    /** Mostrar "Nombre (24m)" junto a cada jugador. */
    public boolean mostrarNombres = true;

    // Colores ARGB
    public int colorFondo = 0x90000000;
    public int colorBorde = 0xFFFFFFFF;
    public int colorPuntos = 0xFFFF5555;
    public int colorTexto = 0xFFFFFFFF;

    // ------------------------------------------------------------------
    // CARGA / GUARDADO
    // ------------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LocalizatorConfig instancia = new LocalizatorConfig();

    public static LocalizatorConfig get() {
        return instancia;
    }

    private static Path archivo() {
        return FabricLoader.getInstance().getConfigDir().resolve("localizatorbar.json");
    }

    public static void cargar() {
        Path ruta = archivo();
        if (Files.exists(ruta)) {
            try {
                LocalizatorConfig leida = GSON.fromJson(Files.readString(ruta), LocalizatorConfig.class);
                if (leida != null) {
                    instancia = leida;
                }
            } catch (Exception e) {
                System.err.println("[LocalizatorBar] No se pudo leer la configuración: " + e);
            }
        }
        instancia.sanear();
        guardar();
    }

    public static void guardar() {
        instancia.sanear();
        try {
            Files.writeString(archivo(), GSON.toJson(instancia));
        } catch (IOException e) {
            System.err.println("[LocalizatorBar] No se pudo guardar la configuración: " + e);
        }
    }

    public void sanear() {
        if (modo == null) modo = Modo.BARRA;
        radio = limitar(radio, RADIO_MIN, RADIO_MAX);
        if (pasoRadioGrande <= 0) pasoRadioGrande = 1000;
        if (pasoRadioFino <= 0) pasoRadioFino = 100;
        tamanoRadar = limitar(tamanoRadar, TAM_RADAR_MIN, TAM_RADAR_MAX);
        anchoBarra = limitar(anchoBarra, ANCHO_BARRA_MIN, ANCHO_BARRA_MAX);
        altoBarra = limitar(altoBarra, ALTO_BARRA_MIN, ALTO_BARRA_MAX);
    }

    public void restablecerDiseno() {
        tamanoRadar = 80;
        anchoBarra = 200;
        altoBarra = 16;
        xRadar = 10;
        yRadar = 10;
        xBarra = -1;
        yBarra = 8;
    }

    private static int limitar(int valor, int min, int max) {
        return Math.max(min, Math.min(max, valor));
    }
}
