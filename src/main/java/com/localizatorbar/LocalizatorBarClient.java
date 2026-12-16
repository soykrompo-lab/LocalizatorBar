package com.localizatorbar;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.List;

public class LocalizatorBarClient implements ClientModInitializer {

    public static final String MOD_ID = "localizatorbar";

    private static KeyMapping teclaActivar;
    private static KeyMapping teclaAjustes;
    private static KeyMapping teclaEditor;

    public static volatile List<LocalizatorServer.EntradaJugador> jugadoresRemotos = Collections.emptyList();
    public static volatile long ultimaSincronizacion = 0L;

    @Override
    public void onInitializeClient() {
        LocalizatorConfig.cargar();

        ClientPlayNetworking.registerGlobalReceiver(LocalizatorServer.RadarPayload.TYPE, (payload, context) -> {
            jugadoresRemotos = payload.jugadores();
            ultimaSincronizacion = System.currentTimeMillis();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            jugadoresRemotos = Collections.emptyList();
            ultimaSincronizacion = 0L;
        });

        KeyMapping.Category categoria = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        teclaActivar = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, categoria));
        teclaAjustes = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, categoria));
        teclaEditor = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".editor", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, categoria));

        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            while (teclaActivar.consumeClick()) {
                LocalizatorConfig cfg = LocalizatorConfig.get();
                cfg.activo = !cfg.activo;
                LocalizatorConfig.guardar();
            }
            while (teclaAjustes.consumeClick()) {
                abrir(new SettingsScreen(null));
            }
            while (teclaEditor.consumeClick()) {
                abrir(new EditorScreen(null));
            }
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "radar"),
                (graficos) -> {
                    Minecraft mc = Minecraft.getInstance();
                    LocalizatorConfig cfg = LocalizatorConfig.get();
                    if (!cfg.activo || mc.player == null || mc.level == null || EditorScreen.abierto) {
                        return;
                    }
                    HudRenderer.dibujar(graficos, mc, false);
                });
    }

    public static void abrir(Screen pantalla) {
        Minecraft.getInstance().gui.setScreen(pantalla);
    }
}
