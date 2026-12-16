package com.localizatorbar;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Editor visual: arrastra el radar/barra con el ratón para moverlo y
 * redimensiónalo con la esquina inferior derecha (o con la rueda del ratón).
 * Se abre con la tecla J (configurable en Controles).
 */
public class EditorScreen extends Screen {

    /** Lo lee el HUD para no dibujarse dos veces mientras el editor está abierto. */
    public static boolean abierto = false;

    /** Tamaño en píxeles del cuadradito de la esquina para redimensionar. */
    private static final int ASA = 8;

    /** Cuántos píxeles cambia el tamaño por cada "clic" de la rueda del ratón. */
    private static final int PASO_RUEDA = 4;

    private enum Accion {NINGUNA, ARRASTRAR, REDIMENSIONAR}

    private final Screen padre;
    private Accion accion = Accion.NINGUNA;
    private int desfaseX, desfaseY; // dónde agarraste el elemento respecto a su esquina

    public EditorScreen(Screen padre) {
        super(Component.literal("LocalizatorBar - Editor"));
        this.padre = padre;
    }

    @Override
    protected void init() {
        abierto = true;
        int y = this.height - 28;
        addRenderableWidget(Button.builder(Component.literal("Restablecer"), b ->
                        LocalizatorConfig.get().restablecerDiseno())
                .bounds(this.width / 2 - 105, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Guardar y salir"), b -> onClose())
                .bounds(this.width / 2 + 5, y, 100, 20).build());
    }

    @Override
    public void removed() {
        abierto = false;
        LocalizatorConfig.guardar();
    }

    @Override
    public void onClose() {
        LocalizatorConfig.guardar();
        LocalizatorBarClient.abrir(padre);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graficos, int ratonX, int ratonY, float delta) {
        super.extractRenderState(graficos, ratonX, ratonY, delta);

        // Vista previa del elemento (con jugadores de ejemplo si no hay nadie cerca).
        HudRenderer.dibujar(graficos, this.minecraft, true);

        // Marco amarillo y asa de redimensionado.
        int[] r = rectangulo();
        graficos.outline(r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 0xFFFFFF00);
        graficos.fill(r[0] + r[2] - ASA, r[1] + r[3] - ASA, r[0] + r[2], r[1] + r[3], 0xFFFFFF00);

        // Instrucciones.
        String ayuda = "Arrastra para mover  |  Esquina inferior derecha o rueda: cambiar tamaño";
        graficos.text(this.font, ayuda,
                this.width / 2 - this.font.width(ayuda) / 2, this.height - 44, 0xFFFFFFFF, true);
    }

    // ------------------------------------------------------------------
    // RATÓN
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent evento, boolean dobleClic) {
        if (super.mouseClicked(evento, dobleClic)) {
            return true; // se pulsó un botón
        }
        if (evento.button() != 0) {
            return false; // solo botón izquierdo
        }
        int mx = (int) evento.x();
        int my = (int) evento.y();
        int[] r = rectangulo();

        boolean enAsa = mx >= r[0] + r[2] - ASA && mx <= r[0] + r[2] && my >= r[1] + r[3] - ASA && my <= r[1] + r[3];
        boolean dentro = mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];

        if (enAsa) {
            accion = Accion.REDIMENSIONAR;
            return true;
        }
        if (dentro) {
            accion = Accion.ARRASTRAR;
            desfaseX = mx - r[0];
            desfaseY = my - r[1];
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent evento, double arrastreX, double arrastreY) {
        if (accion == Accion.NINGUNA) {
            return super.mouseDragged(evento, arrastreX, arrastreY);
        }
        LocalizatorConfig cfg = LocalizatorConfig.get();
        int mx = (int) evento.x();
        int my = (int) evento.y();
        int[] r = rectangulo();
        boolean barra = cfg.modo == LocalizatorConfig.Modo.BARRA;

        if (accion == Accion.ARRASTRAR) {
            // Mover: la nueva esquina es el ratón menos el desfase, sin salirse de la pantalla.
            int nx = Mth.clamp(mx - desfaseX, 0, Math.max(0, this.width - r[2]));
            int ny = Mth.clamp(my - desfaseY, 0, Math.max(0, this.height - r[3]));
            if (barra) {
                cfg.xBarra = nx;
                cfg.yBarra = ny;
            } else {
                cfg.xRadar = nx;
                cfg.yRadar = ny;
            }
        } else {
            // Redimensionar: la esquina inferior derecha sigue al ratón.
            if (barra) {
                cfg.anchoBarra = Mth.clamp(mx - r[0], LocalizatorConfig.ANCHO_BARRA_MIN, LocalizatorConfig.ANCHO_BARRA_MAX);
                cfg.altoBarra = Mth.clamp(my - r[1], LocalizatorConfig.ALTO_BARRA_MIN, LocalizatorConfig.ALTO_BARRA_MAX);
                if (cfg.xBarra < 0) {
                    cfg.xBarra = r[0]; // deja de estar "centrada" para que no salte al cambiar el ancho
                }
            } else {
                int lado = Math.max(mx - r[0], my - r[1]);
                cfg.tamanoRadar = Mth.clamp(lado, LocalizatorConfig.TAM_RADAR_MIN, LocalizatorConfig.TAM_RADAR_MAX);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent evento) {
        accion = Accion.NINGUNA;
        return super.mouseReleased(evento);
    }

    /** La rueda del ratón sobre el elemento lo agranda o lo encoge. */
    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        int[] r = rectangulo();
        if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
            LocalizatorConfig cfg = LocalizatorConfig.get();
            int cambio = scrollY > 0 ? PASO_RUEDA : -PASO_RUEDA;
            if (cfg.modo == LocalizatorConfig.Modo.BARRA) {
                cfg.anchoBarra = Mth.clamp(cfg.anchoBarra + cambio * 2,
                        LocalizatorConfig.ANCHO_BARRA_MIN, LocalizatorConfig.ANCHO_BARRA_MAX);
            } else {
                cfg.tamanoRadar = Mth.clamp(cfg.tamanoRadar + cambio,
                        LocalizatorConfig.TAM_RADAR_MIN, LocalizatorConfig.TAM_RADAR_MAX);
            }
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    /** Rectángulo actual {x, y, ancho, alto} del elemento en pantalla. */
    private int[] rectangulo() {
        return HudRenderer.rectangulo(LocalizatorConfig.get(), this.width, this.height);
    }
}
