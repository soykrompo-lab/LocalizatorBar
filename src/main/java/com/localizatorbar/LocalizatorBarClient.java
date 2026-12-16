package com.localizatorbar;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * Punto de entrada del mod (solo cliente).
 * Registra las teclas y el elemento del HUD.
 */
public class LocalizatorBarClient implements ClientModInitializer {

    public static final String MOD_ID = "localizatorbar";

    // Teclas (aparecen en Opciones > Controles > LocalizatorBar y se pueden cambiar ahí).
    private static KeyMapping teclaActivar;   // por defecto R
    private static KeyMapping teclaAjustes;   // por defecto K
    private static KeyMapping teclaEditor;    // por defecto J

    @Override
    public void onInitializeClient() {
        LocalizatorConfig.cargar();

        // Categoría propia en el menú de controles.
        KeyMapping.Category categoria = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        // ---- TECLAS: cambia aquí las teclas por defecto ----
        teclaActivar = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".toggle", InputConstants.Type.KEYSYM, InputConstants.KEY_R, categoria));
        teclaAjustes = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".settings", InputConstants.Type.KEYSYM, InputConstants.KEY_K, categoria));
        teclaEditor = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".editor", InputConstants.Type.KEYSYM, InputConstants.KEY_J, categoria));

        // Se comprueban las teclas una vez por tick del cliente.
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

        // HUD: se dibuja justo antes del chat.
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "radar"),
                (graficos, tick) -> {
                    Minecraft mc = Minecraft.getInstance();
                    LocalizatorConfig cfg = LocalizatorConfig.get();
                    if (!cfg.activo || mc.player == null || mc.level == null) {
                        return;
                    }
                    if (mc.options.hideGui) {
                        return; // respeta F1 (ocultar interfaz)
                    }
                    if (EditorScreen.abierto) {
                        return; // el editor ya dibuja su propia vista previa
                    }
                    HudRenderer.dibujar(graficos, mc, false);
                });
    }

    /**
     * Abre una pantalla. Está aislado en un único método por si Mojang vuelve a
     * mover setScreen: en 26.2+ vive en Minecraft#gui; si en tu versión da error,
     * cambia esta línea por  Minecraft.getInstance().setScreen(pantalla);
     */
    public static void abrir(Screen pantalla) {
        Minecraft.getInstance().gui.setScreen(pantalla);
    }
}
