package com.localizatorbar;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Menú de ajustes: visualizador, radio de detección y colores.
 * Se abre con la tecla K (configurable en Controles).
 */
public class SettingsScreen extends Screen {

    // Paletas de colores (ARGB). Añade o quita valores para cambiar las opciones del botón.
    private static final int[] PALETA_FONDO = {0x90000000, 0x90202020, 0x90002040, 0x90204020, 0x90400000, 0x00000000};
    private static final int[] PALETA_BORDE = {0xFFFFFFFF, 0xFFAAAAAA, 0xFFFF5555, 0xFF55FF55, 0xFF5555FF, 0xFFFFFF55, 0x00000000};
    private static final int[] PALETA_PUNTOS = {0xFFFF5555, 0xFF55FF55, 0xFF5555FF, 0xFFFFFF55, 0xFF55FFFF, 0xFFFF55FF, 0xFFFFAA00, 0xFFFFFFFF};
    private static final int[] PALETA_TEXTO = {0xFFFFFFFF, 0xFFFFFF55, 0xFF55FFFF, 0xFF55FF55, 0xFFFFAA00, 0xFFAAAAAA};

    /** Pantalla a la que volver al cerrar (null = volver al juego). */
    private final Screen padre;

    private Button botonActivo;
    private Button botonModo;
    private Button botonRadio;
    private Button botonNombres;

    public SettingsScreen(Screen padre) {
        super(Component.literal("LocalizatorBar - Ajustes"));
        this.padre = padre;
    }

    @Override
    protected void init() {
        final int ancho = 200;
        final int x = this.width / 2 - ancho / 2;
        final int paso = 22;
        int y = Math.max(22, (this.height - 10 * paso) / 2);

        // --- HUD activado / desactivado ---
        botonActivo = Button.builder(textoActivo(), b -> {
            LocalizatorConfig cfg = LocalizatorConfig.get();
            cfg.activo = !cfg.activo;
            b.setMessage(textoActivo());
        }).bounds(x, y, ancho, 20).build();
        addRenderableWidget(botonActivo);
        y += paso;

        // --- Visualizador (radar circular / radar cuadrado / barra) ---
        botonModo = Button.builder(textoModo(), b -> {
            LocalizatorConfig cfg = LocalizatorConfig.get();
            cfg.modo = cfg.modo.siguiente();
            b.setMessage(textoModo());
        }).bounds(x, y, ancho, 20).build();
        addRenderableWidget(botonModo);
        y += paso;

        // --- Radio de detección: -50  -10  [valor]  +10  +50 ---
        addRenderableWidget(botonRadioCambio("-50", -50, x, y));
        addRenderableWidget(botonRadioCambio("-10", -10, x + 32, y));
        botonRadio = Button.builder(textoRadio(), b -> {
        }).bounds(x + 64, y, 72, 20).build();
        botonRadio.active = false; // solo sirve de etiqueta
        addRenderableWidget(botonRadio);
        addRenderableWidget(botonRadioCambio("+10", 10, x + 138, y));
        addRenderableWidget(botonRadioCambio("+50", 50, x + 170, y));
        y += paso;

        // --- Colores: cada pulsación pasa al siguiente de la paleta ---
        addRenderableWidget(botonColor("Color de fondo", x, y, ancho,
                () -> LocalizatorConfig.get().colorFondo, v -> LocalizatorConfig.get().colorFondo = v, PALETA_FONDO));
        y += paso;
        addRenderableWidget(botonColor("Color del borde", x, y, ancho,
                () -> LocalizatorConfig.get().colorBorde, v -> LocalizatorConfig.get().colorBorde = v, PALETA_BORDE));
        y += paso;
        addRenderableWidget(botonColor("Color de jugadores", x, y, ancho,
                () -> LocalizatorConfig.get().colorPuntos, v -> LocalizatorConfig.get().colorPuntos = v, PALETA_PUNTOS));
        y += paso;
        addRenderableWidget(botonColor("Color del texto", x, y, ancho,
                () -> LocalizatorConfig.get().colorTexto, v -> LocalizatorConfig.get().colorTexto = v, PALETA_TEXTO));
        y += paso;

        // --- Mostrar nombres ---
        botonNombres = Button.builder(textoNombres(), b -> {
            LocalizatorConfig cfg = LocalizatorConfig.get();
            cfg.mostrarNombres = !cfg.mostrarNombres;
            b.setMessage(textoNombres());
        }).bounds(x, y, ancho, 20).build();
        addRenderableWidget(botonNombres);
        y += paso;

        // --- Abrir el editor visual ---
        addRenderableWidget(Button.builder(Component.literal("Editar posición y tamaño..."), b -> {
            LocalizatorConfig.guardar();
            LocalizatorBarClient.abrir(new EditorScreen(this));
        }).bounds(x, y, ancho, 20).build());
        y += paso;

        // --- Listo ---
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(x, y, ancho, 20).build());
    }

    /** Botón que suma/resta bloques al radio de detección. */
    private Button botonRadioCambio(String texto, int delta, int x, int y) {
        return Button.builder(Component.literal(texto), b -> {
            LocalizatorConfig cfg = LocalizatorConfig.get();
            cfg.radio = Math.max(LocalizatorConfig.RADIO_MIN,
                    Math.min(LocalizatorConfig.RADIO_MAX, cfg.radio + delta));
            botonRadio.setMessage(textoRadio());
        }).bounds(x, y, 30, 20).build();
    }

    /** Botón que recorre una paleta de colores. */
    private Button botonColor(String nombre, int x, int y, int ancho,
                              IntSupplier leer, IntConsumer escribir, int[] paleta) {
        return Button.builder(textoColor(nombre, leer.getAsInt()), b -> {
            int actual = leer.getAsInt();
            int indice = -1;
            for (int i = 0; i < paleta.length; i++) {
                if (paleta[i] == actual) {
                    indice = i;
                    break;
                }
            }
            int nuevo = paleta[(indice + 1) % paleta.length];
            escribir.accept(nuevo);
            b.setMessage(textoColor(nombre, nuevo));
        }).bounds(x, y, ancho, 20).build();
    }

    // ---- Textos de los botones ----

    private Component textoActivo() {
        return Component.literal("HUD: " + (LocalizatorConfig.get().activo ? "ACTIVADO" : "DESACTIVADO"));
    }

    private Component textoModo() {
        return Component.literal("Visualizador: " + LocalizatorConfig.get().modo.etiqueta);
    }

    private Component textoRadio() {
        return Component.literal("Radio: " + LocalizatorConfig.get().radio + "m");
    }

    private Component textoNombres() {
        return Component.literal("Mostrar nombres: " + (LocalizatorConfig.get().mostrarNombres ? "Sí" : "No"));
    }

    private Component textoColor(String nombre, int argb) {
        // Muestra una muestra de color (■■■) junto al nombre.
        return Component.literal(nombre + ": ")
                .append(Component.literal("■■■").withStyle(s -> s.withColor(argb & 0xFFFFFF)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graficos, int ratonX, int ratonY, float delta) {
        super.extractRenderState(graficos, ratonX, ratonY, delta); // fondo y botones
        graficos.text(this.font, this.title,
                this.width / 2 - this.font.width(this.title) / 2, 8, 0xFFFFFFFF, true);
    }

    @Override
    public void onClose() {
        LocalizatorConfig.guardar();
        LocalizatorBarClient.abrir(padre);
    }
}
