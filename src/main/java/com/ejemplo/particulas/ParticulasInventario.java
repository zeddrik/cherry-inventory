package com.ejemplo.particulas;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ParticulasInventario implements ClientModInitializer {
    static Config config;
    private static long ultimaActividad = System.currentTimeMillis();
    private static double[] ultimaPose = new double[5];

    private static boolean estaAfk(Minecraft client) {
        return config.activo && config.climaAfk != 3 && client.player != null
                && System.currentTimeMillis() - ultimaActividad > config.afkSegundos * 1000L;
    }

    private static void revisarActividad(Minecraft client) {
        var p = client.player;
        if (p == null) {
            ultimaActividad = System.currentTimeMillis();
            return;
        }
        double[] pose = {p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()};
        if (!Arrays.equals(pose, ultimaPose)
                || client.options.keyAttack.isDown() || client.options.keyUse.isDown()
                || client.gui.screen() instanceof AbstractContainerScreen<?>) {
            ultimaActividad = System.currentTimeMillis();
        }
        ultimaPose = pose;
    }

    @Override
    public void onInitializeClient() {
        config = Config.cargar();

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("particulas-inventario", "animacion"),
                (graphics, delta) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.gui.screen() == null && estaAfk(client)) {
                        Animacion.ambiente(graphics, config.climaAfk, config.hojasAfk);
                    }
                    if (config.activo) Animacion.dibujar(graphics);
                });

        KeyMapping abrir = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.particulas-inventario.menu", InputConstants.KEY_U, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            revisarActividad(client);
            while (abrir.consumeClick()) {
                client.gui.setScreen(new PantallaConfig());
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, ancho, alto) -> {
            Animacion.detener();
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                    if (!config.activo) return;
                    if (s instanceof TitleScreen) {
                        Animacion.ambiente(graphics, config.climaMenu, config.hojasMenu);
                    } else if (estaAfk(client)) {
                        Animacion.ambiente(graphics, config.climaAfk, config.hojasAfk);
                    }
                });
            }
            if (!(screen instanceof AbstractContainerScreen<?> contenedor)) return;

            ScreenEvents.remove(screen).register(cerrada -> {
                if (client.player == null || !config.activo) return;
                boolean esInventario = contenedor instanceof InventoryScreen;
                // En creativo, la pantalla de supervivencia se reemplaza sola al abrirse
                if (esInventario && client.player.hasInfiniteMaterials()) return;

                List<Animacion.Objeto> objetos = new ArrayList<>();
                for (Slot slot : contenedor.getMenu().slots) {
                    if (slot.isActive()) {
                        objetos.add(new Animacion.Objeto(slot.getItem().copy(), slot.x, slot.y));
                    }
                }
                Animacion.iniciar(esInventario, objetos);
            });
        });
    }
}
