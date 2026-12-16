package com.localizatorbar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Se encarga de ESCANEAR a los jugadores cercanos y DIBUJARLOS
 * (radar circular, radar cuadrado o barra direccional).
 *
 * Lo usan tanto el HUD normal como el editor visual, para que lo que ves
 * al editar sea exactamente lo que verás jugando.
 */
public final class HudRenderer {

    private HudRenderer() {
    }

    /**
     * Un jugador detectado.
     *
     * @param nombre      nombre del jugador
     * @param relGrados   ángulo respecto a hacia donde miras: 0 = justo delante,
     *                    positivo = a tu derecha, negativo = a tu izquierda, ±180 = detrás
     * @param horizontal  distancia horizontal (en bloques) sobre el plano XZ
     * @param distancia   distancia 3D real en bloques (es la que se muestra en el texto)
     */
    public record Objetivo(String nombre, double relGrados, double horizontal, double distancia) {
    }

    // ------------------------------------------------------------------
    // ESCANEO
    // ------------------------------------------------------------------

    /** Busca los jugadores CARGADOS en el cliente, excluyendo al jugador local, dentro del radio. */
    public static List<Objetivo> escanear(Minecraft mc, LocalizatorConfig cfg) {
        List<Objetivo> lista = new ArrayList<>();
        if (mc.player == null || mc.level == null) {
            return lista;
        }
        Player yo = mc.player;

        for (Player otro : mc.level.players()) {
            if (otro == yo) {
                continue; // nunca mostramos al jugador local
            }
            double distancia = yo.distanceTo(otro);
            if (distancia > cfg.radio) {
                continue; // fuera del RADIO DE DETECCIÓN
            }
            double dx = otro.getX() - yo.getX();
            double dz = otro.getZ() - yo.getZ();

            // Ángulo "yaw" que tendría que tener tu cabeza para mirar al objetivo.
            // En Minecraft: yaw 0 = sur (+Z), 90 = oeste (-X), así que usamos atan2(-dx, dz).
            double yawObjetivo = Math.toDegrees(Math.atan2(-dx, dz));
            // Ángulo relativo a tu mirada, normalizado a [-180, 180].
            double relativo = Mth.wrapDegrees(yawObjetivo - yo.getYRot());

            lista.add(new Objetivo(otro.getName().getString(), relativo, Math.hypot(dx, dz), distancia));
        }
        // Los más cercanos primero (sus etiquetas se dibujan arriba del resto).
        lista.sort(Comparator.comparingDouble(Objetivo::distancia));
        return lista;
    }

    // ------------------------------------------------------------------
    // GEOMETRÍA
    // ------------------------------------------------------------------

    /**
     * Rectángulo que ocupa el elemento actual en pantalla: {x, y, ancho, alto}.
     * Se ajusta para que nunca se salga de la pantalla.
     */
    public static int[] rectangulo(LocalizatorConfig cfg, int anchoPantalla, int altoPantalla) {
        int w, h, x, y;
        if (cfg.modo == LocalizatorConfig.Modo.BARRA) {
            w = cfg.anchoBarra;
            h = cfg.altoBarra;
            x = cfg.xBarra < 0 ? (anchoPantalla - w) / 2 : cfg.xBarra; // -1 = centrada
            y = cfg.yBarra;
        } else {
            w = cfg.tamanoRadar;
            h = cfg.tamanoRadar;
            x = cfg.xRadar;
            y = cfg.yRadar;
        }
        x = Mth.clamp(x, 0, Math.max(0, anchoPantalla - w));
        y = Mth.clamp(y, 0, Math.max(0, altoPantalla - h));
        return new int[]{x, y, w, h};
    }

    // ------------------------------------------------------------------
    // DIBUJO
    // ------------------------------------------------------------------

    /**
     * Dibuja el visualizador activo.
     *
     * @param vistaPrevia true en el editor: si no hay jugadores cerca se dibujan
     *                    dos jugadores de ejemplo para poder ver cómo queda.
     */
    public static void dibujar(GuiGraphicsExtractor g, Minecraft mc, boolean vistaPrevia) {
        LocalizatorConfig cfg = LocalizatorConfig.get();
        int anchoPantalla = mc.getWindow().getGuiScaledWidth();
        int altoPantalla = mc.getWindow().getGuiScaledHeight();
        int[] r = rectangulo(cfg, anchoPantalla, altoPantalla);

        List<Objetivo> objetivos = escanear(mc, cfg);
        if (vistaPrevia && objetivos.isEmpty()) {
            // Jugadores de ejemplo (solo en el editor).
            objetivos = List.of(
                    new Objetivo("Steve", 30, Math.min(20, cfg.radio * 0.9), 24),
                    new Objetivo("Alex", -120, Math.min(45, cfg.radio * 0.9), 52));
        }

        if (cfg.modo == LocalizatorConfig.Modo.BARRA) {
            dibujarBarra(g, mc, cfg, r, objetivos, anchoPantalla, altoPantalla);
        } else {
            dibujarRadar(g, mc, cfg, r, objetivos, anchoPantalla, altoPantalla);
        }
    }

    /** Radar visto desde arriba: arriba = lo que tienes delante. Gira con tu mirada. */
    private static void dibujarRadar(GuiGraphicsExtractor g, Minecraft mc, LocalizatorConfig cfg,
                                     int[] r, List<Objetivo> objetivos, int anchoPantalla, int altoPantalla) {
        int x = r[0], y = r[1], tam = r[2];
        int cx = x + tam / 2;
        int cy = y + tam / 2;
        int radioPx = tam / 2;
        boolean circular = cfg.modo == LocalizatorConfig.Modo.RADAR_CIRCULAR;

        // --- Fondo y borde ---
        if (circular) {
            rellenarCirculo(g, cx, cy, radioPx, cfg.colorFondo, cfg.colorBorde);
        } else {
            g.fill(x, y, x + tam, y + tam, cfg.colorFondo);
            g.outline(x, y, tam, tam, cfg.colorBorde);
        }

        // --- Cruz central tenue (ejes delante/detrás e izquierda/derecha) ---
        int tenue = atenuar(cfg.colorBorde);
        g.fill(cx, y + 1, cx + 1, y + tam - 1, tenue);
        g.fill(x + 1, cy, x + tam - 1, cy + 1, tenue);

        // --- Tú, en el centro (cuadrito blanco + marca hacia delante) ---
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        g.fill(cx, cy - 4, cx + 1, cy - 1, 0xFFFFFFFF);

        // --- Jugadores ---
        // Escala: cuántos píxeles equivale un bloque. radio (bloques) -> radioPx (píxeles).
        double escala = (double) radioPx / Math.max(1, cfg.radio);
        for (Objetivo o : objetivos) {
            double ang = Math.toRadians(o.relGrados());
            // adelante = coseno, derecha = seno. En pantalla "adelante" es hacia ARRIBA (y negativa).
            int px = cx + (int) Math.round(o.horizontal() * Math.sin(ang) * escala);
            int py = cy - (int) Math.round(o.horizontal() * Math.cos(ang) * escala);

            g.fill(px - 1, py - 1, px + 2, py + 2, cfg.colorPuntos);

            if (cfg.mostrarNombres) {
                String texto = formatear(o);
                int ancho = mc.font.width(texto);
                int tx = Mth.clamp(px - ancho / 2, 0, Math.max(0, anchoPantalla - ancho));
                int ty = py + 5;
                if (ty + 9 > altoPantalla) {
                    ty = py - 13; // si no cabe debajo, va encima
                }
                g.text(mc.font, texto, tx, ty, cfg.colorTexto, true);
            }
        }
    }

    /**
     * Barra direccional: muestra un campo de visión de 180° (90° a cada lado).
     * El centro de la barra es hacia donde miras. Si el jugador está detrás de ti,
     * su marca queda pegada al borde (más tenue) del lado más cercano.
     */
    private static void dibujarBarra(GuiGraphicsExtractor g, Minecraft mc, LocalizatorConfig cfg,
                                     int[] r, List<Objetivo> objetivos, int anchoPantalla, int altoPantalla) {
        int x = r[0], y = r[1], w = r[2], h = r[3];
        int cx = x + w / 2;

        g.fill(x, y, x + w, y + h, cfg.colorFondo);
        g.outline(x, y, w, h, cfg.colorBorde);
        g.fill(cx, y, cx + 1, y + h, atenuar(cfg.colorBorde)); // marca central = "delante"

        int indice = 0;
        for (Objetivo o : objetivos) {
            boolean detras = Math.abs(o.relGrados()) > 90;
            // t va de -1 (izquierda) a +1 (derecha) dentro de ±90°
            double t = Mth.clamp(o.relGrados() / 90.0, -1.0, 1.0);
            int px = cx + (int) Math.round(t * (w / 2.0 - 2));
            int color = detras ? atenuar(cfg.colorPuntos) : cfg.colorPuntos;

            g.fill(px - 1, y + 1, px + 2, y + h - 1, color);

            if (cfg.mostrarNombres) {
                String texto = formatear(o);
                int ancho = mc.font.width(texto);
                int tx = Mth.clamp(px - ancho / 2, 0, Math.max(0, anchoPantalla - ancho));
                // Alternamos la altura de las etiquetas para que no se solapen tanto.
                int ty = y + h + 2 + (indice % 2) * 10;
                if (ty + 9 > altoPantalla) {
                    ty = y - 11 - (indice % 2) * 10;
                }
                g.text(mc.font, texto, tx, ty, cfg.colorTexto, true);
            }
            indice++;
        }
    }

    // ------------------------------------------------------------------
    // UTILIDADES
    // ------------------------------------------------------------------

    /** Formato de la etiqueta: "Steve (24m)". */
    private static String formatear(Objetivo o) {
        return o.nombre() + " (" + Math.round(o.distancia()) + "m)";
    }

    /** Reduce a la mitad la opacidad de un color ARGB. */
    private static int atenuar(int argb) {
        int alfa = (argb >>> 24) / 2;
        return (alfa << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Dibuja un círculo relleno con borde de 1 píxel, fila por fila.
     * (No hay una primitiva de círculo, así que se calcula el ancho de cada fila.)
     */
    private static void rellenarCirculo(GuiGraphicsExtractor g, int cx, int cy, int radio, int relleno, int borde) {
        for (int dy = -radio; dy <= radio; dy++) {
            int y = cy + dy;
            int mitadExterior = (int) Math.round(Math.sqrt((double) radio * radio - (double) dy * dy));
            if (Math.abs(dy) >= radio - 1) {
                // Filas de arriba y abajo: todo borde.
                g.fill(cx - mitadExterior, y, cx + mitadExterior + 1, y + 1, borde);
            } else {
                int mitadInterior = (int) Math.round(
                        Math.sqrt((double) (radio - 1) * (radio - 1) - (double) dy * dy));
                mitadInterior = Math.min(mitadInterior, mitadExterior);
                g.fill(cx - mitadInterior, y, cx + mitadInterior + 1, y + 1, relleno);
                g.fill(cx - mitadExterior, y, cx - mitadInterior, y + 1, borde);
                g.fill(cx + mitadInterior + 1, y, cx + mitadExterior + 1, y + 1, borde);
            }
        }
    }
}
