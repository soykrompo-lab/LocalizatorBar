package com.localizatorbar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HudRenderer {

    private HudRenderer() {
    }

    public record Objetivo(String nombre, double relGrados, double horizontal, double distancia, PlayerSkin skin) {
    }

    public static List<Objetivo> escanear(Minecraft mc, LocalizatorConfig cfg) {
        List<Objetivo> lista = new ArrayList<>();
        if (mc.player == null || mc.level == null) {
            return lista;
        }
        Player yo = mc.player;
        Map<UUID, Objetivo> detectados = new HashMap<>();

        for (Player otro : mc.level.players()) {
            if (otro == yo) continue;
            double distancia = yo.distanceTo(otro);
            if (distancia > cfg.radio) continue;

            double dx = otro.getX() - yo.getX();
            double dz = otro.getZ() - yo.getZ();
            double yawObjetivo = Math.toDegrees(Math.atan2(-dx, dz));
            double relativo = Mth.wrapDegrees(yawObjetivo - yo.getYRot());

            PlayerSkin skin = (otro instanceof AbstractClientPlayer acp)
                    ? acp.getSkin()
                    : resolverSkinTab(mc, otro.getUUID());

            detectados.put(otro.getUUID(),
                    new Objetivo(otro.getName().getString(), relativo, Math.hypot(dx, dz), distancia, skin));
        }

        if (System.currentTimeMillis() - LocalizatorBarClient.ultimaSincronizacion < 5000L) {
            for (LocalizatorServer.EntradaJugador j : LocalizatorBarClient.jugadoresRemotos) {
                if (j.uuid().equals(yo.getUUID()) || detectados.containsKey(j.uuid())) {
                    continue;
                }
                double dx = j.x() - yo.getX();
                double dy = j.y() - yo.getY();
                double dz = j.z() - yo.getZ();
                double distancia = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distancia > cfg.radio) {
                    continue;
                }
                double yawObjetivo = Math.toDegrees(Math.atan2(-dx, dz));
                double relativo = Mth.wrapDegrees(yawObjetivo - yo.getYRot());
                PlayerSkin skin = resolverSkinTab(mc, j.uuid());

                detectados.put(j.uuid(),
                        new Objetivo(j.nombre(), relativo, Math.hypot(dx, dz), distancia, skin));
            }
        }

        lista.addAll(detectados.values());
        lista.sort(Comparator.comparingDouble(Objetivo::distancia));
        return lista;
    }

    private static PlayerSkin resolverSkinTab(Minecraft mc, UUID uuid) {
        if (mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
            if (info != null) {
                return info.getSkin();
            }
        }
        return DefaultPlayerSkin.get(uuid);
    }

    public static int[] rectangulo(LocalizatorConfig cfg, int anchoPantalla, int altoPantalla) {
        int w, h, x, y;
        if (cfg.modo == LocalizatorConfig.Modo.BARRA) {
            w = cfg.anchoBarra;
            h = cfg.altoBarra;
            x = cfg.xBarra < 0 ? (anchoPantalla - w) / 2 : cfg.xBarra;
            y = cfg.yBarra;
        } else {
            w = cfg.tamanoRadar;
            h = cfg.tamanoRadar;
            x = cfg.xRadar;
            y = cfg.yRadar;
        }
        x = Math.clamp(x, 0, Math.max(0, anchoPantalla - w));
        y = Math.clamp(y, 0, Math.max(0, altoPantalla - h));
        return new int[]{x, y, w, h};
    }

    public static void dibujar(GuiGraphicsExtractor g, Minecraft mc, boolean vistaPrevia) {
        LocalizatorConfig cfg = LocalizatorConfig.get();
        int anchoPantalla = mc.getWindow().getGuiScaledWidth();
        int altoPantalla = mc.getWindow().getGuiScaledHeight();
        int[] r = rectangulo(cfg, anchoPantalla, altoPantalla);

        List<Objetivo> objetivos = escanear(mc, cfg);
        if (vistaPrevia && objetivos.isEmpty()) {
            PlayerSkin skinPropia = (mc.player != null)
                    ? mc.player.getSkin()
                    : DefaultPlayerSkin.get(UUID.randomUUID());
            objetivos = List.of(
                    new Objetivo("Steve", 28, Math.min(20, cfg.radio * 0.9), 24, skinPropia),
                    new Objetivo("Alex", -65, Math.min(45, cfg.radio * 0.9), 52, DefaultPlayerSkin.get(new UUID(0L, 1L))));
        }

        if (cfg.modo == LocalizatorConfig.Modo.BARRA) {
            dibujarBarra(g, mc, cfg, r, objetivos, anchoPantalla, altoPantalla);
        } else {
            dibujarRadar(g, mc, cfg, r, objetivos, anchoPantalla, altoPantalla);
        }
    }

    private static void dibujarRadar(GuiGraphicsExtractor g, Minecraft mc, LocalizatorConfig cfg,
                                     int[] r, List<Objetivo> objetivos, int anchoPantalla, int altoPantalla) {
        int x = r[0], y = r[1], tam = r[2];
        int cx = x + tam / 2;
        int cy = y + tam / 2;
        int radioPx = tam / 2;
        boolean circular = cfg.modo == LocalizatorConfig.Modo.RADAR_CIRCULAR;

        if (circular) {
            rellenarCirculo(g, cx, cy, radioPx, cfg.colorFondo, cfg.colorBorde);
        } else {
            g.fill(x, y, x + tam, y + tam, cfg.colorFondo);
            g.outline(x, y, tam, tam, cfg.colorBorde);
        }

        int tenue = atenuar(cfg.colorBorde);
        g.fill(cx, y + 1, cx + 1, y + tam - 1, tenue);
        g.fill(x + 1, cy, x + tam - 1, cy + 1, tenue);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        g.fill(cx, cy - 4, cx + 1, cy - 1, 0xFFFFFFFF);

        double escala = (double) radioPx / Math.max(1, cfg.radio);
        for (Objetivo o : objetivos) {
            double ang = Math.toRadians(o.relGrados());
            int px = cx + (int) Math.round(o.horizontal() * Math.sin(ang) * escala);
            int py = cy - (int) Math.round(o.horizontal() * Math.cos(ang) * escala);

            g.fill(px - 1, py - 1, px + 2, py + 2, cfg.colorPuntos);

            if (cfg.mostrarNombres) {
                String texto = formatear(o);
                int ancho = mc.font.width(texto);
                int tx = Math.clamp(px - ancho / 2, 0, Math.max(0, anchoPantalla - ancho));
                int ty = py + 5;
                if (ty + 9 > altoPantalla) {
                    ty = py - 13;
                }
                g.text(mc.font, texto, tx, ty, cfg.colorTexto, true);
            }
        }
    }

    private static void dibujarBarra(GuiGraphicsExtractor g, Minecraft mc, LocalizatorConfig cfg,
                                     int[] r, List<Objetivo> objetivos, int anchoPantalla, int altoPantalla) {
        int x = r[0], y = r[1], w = r[2], h = r[3];
        int cx = x + w / 2;

        g.fill(x, y, x + w, y + h, cfg.colorFondo);
        g.outline(x, y, w, h, cfg.colorBorde);
        g.fill(cx, y + 1, cx + 1, y + h - 1, atenuar(cfg.colorBorde));

        int tamCara = Math.max(8, h - 4);
        int indice = 0;

        for (Objetivo o : objetivos) {
            boolean detras = Math.abs(o.relGrados()) > 90;
            double t = Math.clamp(o.relGrados() / 90.0, -1.0, 1.0);
            int px = cx + (int) Math.round(t * (w / 2.0 - tamCara / 2.0 - 2));

            int caraX = px - tamCara / 2;
            int caraY = y + (h - tamCara) / 2;

            dibujarCaraSkin(g, o.skin(), caraX, caraY, tamCara);
            g.outline(caraX - 1, caraY - 1, tamCara + 2, tamCara + 2,
                    detras ? atenuar(cfg.colorBorde) : 0xCC000000);

            if (cfg.mostrarNombres) {
                String texto = formatear(o);
                int ancho = mc.font.width(texto);
                int tx = Math.clamp(px - ancho / 2, 0, Math.max(0, anchoPantalla - ancho));
                int ty = y + h + 3 + (indice % 2) * 10;
                if (ty + 9 > altoPantalla) {
                    ty = y - 12 - (indice % 2) * 10;
                }
                g.text(mc.font, texto, tx, ty, cfg.colorTexto, true);
            }
            indice++;
        }
    }

    private static void dibujarCaraSkin(GuiGraphicsExtractor g, PlayerSkin skin, int x, int y, int tamano) {
        Identifier textura = skin.body().texturePath();
        g.blit(GuiPipeline.TEXTURED, textura, x, y, 8.0F, 8.0F, tamano, tamano, 8, 8, 64, 64);
        g.blit(GuiPipeline.TEXTURED, textura, x, y, 40.0F, 8.0F, tamano, tamano, 8, 8, 64, 64);
    }

    private static String formatear(Objetivo o) {
        return o.nombre() + " (" + Math.round(o.distancia()) + "m)";
    }

    private static int atenuar(int argb) {
        int alfa = (argb >>> 24) / 2;
        return (alfa << 24) | (argb & 0x00FFFFFF);
    }

    private static void rellenarCirculo(GuiGraphicsExtractor g, int cx, int cy, int radio, int relleno, int borde) {
        for (int dy = -radio; dy <= radio; dy++) {
            int y = cy + dy;
            int mitadExterior = (int) Math.round(Math.sqrt((double) radio * radio - (double) dy * dy));
            if (Math.abs(dy) >= radio - 1) {
                g.fill(cx - mitadExterior, y, cx + mitadExterior + 1, y + 1, borde);
            } else {
                int mitadInterior = (int) Math.round(Math.sqrt((double) (radio - 1) * (radio - 1) - (double) dy * dy));
                mitadInterior = Math.min(mitadInterior, mitadExterior);
                g.fill(cx - mitadInterior, y, cx + mitadInterior + 1, y + 1, relleno);g.fill(cx - mitadExterior, y, cx - mitadInterior, y + 1, borde);
g.fill(cx + mitadInterior + 1, y, cx + mitadExterior + 1, y + 1, borde);
}
}
}
}
