package com.localizatorbar;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

    public static final int RADIO_MIN = 10;
    public static final int RADIO_MAX = 10000;

    public static final int TAM_RADAR_MIN = 40;
    public static final int TAM_RADAR_MAX = 200;

    public static final int ANCHO_BARRA_MIN = 80;
    public static final int ANCHO_BARRA_MAX = 400;
    public static final int ALTO_BARRA_MIN = 10;
    public static final int ALTO_BARRA_MAX = 40;

    public boolean activo = true;
    public Modo modo = Modo.BARRA;
    public int radio = 1000;
    public int pasoRadioGrande = 1000;
    public int pasoRadioFino = 100;

    public int tamanoRadar = 80;
    public int anchoBarra = 220;
    public int altoBarra = 18;

    public int xRadar = 12;
    public int yRadar = 12;
    public int xBarra = -1;
    public int yBarra = 10;

    public boolean mostrarNombres = true;

    public int colorFondo = 0xAA0D1117;
    public int colorBorde = 0xFF34D399;
    public int colorPuntos = 0xFFFF5555;
    public int colorTexto = 0xFFFFFFFF;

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
                System.err.println("[LocalizatorBar] Error leyendo config: " + e);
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
            System.err.println("[LocalizatorBar] Error guardando config: " + e);
        }
    }

    public void sanear() {
        if (modo == null) modo = Modo.BARRA;
        radio = Math.clamp(radio, RADIO_MIN, RADIO_MAX);
        if (pasoRadioGrande <= 0) pasoRadioGrande = 1000;
        if (pasoRadioFino <= 0) pasoRadioFino = 100;
        tamanoRadar = Math.clamp(tamanoRadar, TAM_RADAR_MIN, TAM_RADAR_MAX);
        anchoBarra = Math.clamp(anchoBarra, ANCHO_BARRA_MIN, ANCHO_BARRA_MAX);
        altoBarra = Math.clamp(altoBarra, ALTO_BARRA_MIN, ALTO_BARRA_MAX);
    }

    public void restablecerDiseno() {
        tamanoRadar = 80;
        anchoBarra = 220;
        altoBarra = 18;
        xRadar = 12;
        yRadar = 12;
        xBarra = -1;
        yBarra = 10;
    }
}
