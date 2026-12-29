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
    private static final Ambiente fondoMenu = new Ambiente();
    private static final Ambiente fondoAfk = new Ambiente();
    private static long ultimaActividad = System.currentTimeMillis();
    private static double[] ultimaPose = new double[5];

    private static boolean estaAfk(Minecraft client) {
        return config.activo && config.lluviaAfkActiva && client.player != null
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
                    if (!config.activo || client.gui.screen() != null) return;
                    if (estaAfk(client)) fondoAfk.dibujar(graphics, config.afk, -1, -1);
                    Animacion.dibujar(graphics);
                });

        KeyMapping abrir = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.particulas-inventario.menu", InputConstants.KEY_U, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            revisarActividad(client);
            Hojas.revisarBioma(client);
            while (abrir.consumeClick()) {
                client.gui.setScreen(new PantallaConfig(null));
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, ancho, alto) -> {
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                    if (!config.activo) return;
                    if (s instanceof TitleScreen) {
                        fondoMenu.dibujar(graphics, config.menu, mouseX, mouseY);
                    } else if (estaAfk(client)) {
                        fondoAfk.dibujar(graphics, config.afk, mouseX, mouseY);
                    } else if (config.verEnPausa) {
                        fondoMenu.dibujar(graphics, config.menu, mouseX, mouseY);
                    }
                });
            }
            if (!(screen instanceof AbstractContainerScreen<?> contenedor)) return;
            Animacion.detener();

            ScreenEvents.remove(screen).register(cerrada -> {
                if (client.player == null || !config.activo) return;
                boolean esInventario = contenedor instanceof InventoryScreen;
                // En creativo, la pantalla de supervivencia se reemplaza sola al abrirse
                if (esInventario && client.player.hasInfiniteMaterials()) return;

                List<Animacion.Objeto> objetos = new ArrayList<>();
                for (Slot slot : contenedor.getMenu().slots) {
                    if (slot.isActive() && slot.x >= 0 && slot.y >= 0 && slot.x < 320 && slot.y < 260) {
                        objetos.add(new Animacion.Objeto(slot.getItem().copy(), slot.x, slot.y));
                    }
                }
                Animacion.iniciar(Fondo.de(cerrada, contenedor.getMenu().slots.size()), objetos);
                if (Config.alfa(config.inventario.opacidad, 1) > 0) Hojas.sonar(config.inventario.volumen);
            });
        });
    }
}
