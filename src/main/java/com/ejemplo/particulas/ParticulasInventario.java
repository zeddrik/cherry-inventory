package com.ejemplo.particulas;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.particles.ParticleTypes;

public class ParticulasInventario implements ClientModInitializer {
    private static final int CANTIDAD = 40;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, ancho, alto) -> {
            boolean supervivencia = screen instanceof InventoryScreen;
            boolean creativo = screen instanceof CreativeModeInventoryScreen;
            if (!supervivencia && !creativo) return;

            ScreenEvents.remove(screen).register(cerrada -> {
                // En creativo, la pantalla de supervivencia se reemplaza sola al abrirse
                if (supervivencia && client.player != null && client.player.hasInfiniteMaterials()) return;
                soltarParticulas(client);
            });
        });
    }

    private static void soltarParticulas(Minecraft client) {
        if (client.player == null || client.level == null) return;
        var azar = client.player.getRandom();

        for (int i = 0; i < CANTIDAD; i++) {
            client.level.addParticle(
                    ParticleTypes.CHERRY_LEAVES,
                    client.player.getX() + (azar.nextDouble() - 0.5) * 1.5,
                    client.player.getY() + azar.nextDouble() * 2.0,
                    client.player.getZ() + (azar.nextDouble() - 0.5) * 1.5,
                    (azar.nextDouble() - 0.5) * 0.1,
                    azar.nextDouble() * 0.1,
                    (azar.nextDouble() - 0.5) * 0.1);
        }
    }
}
