package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Textura real de la pantalla que se cerró. filas > 0 indica un cofre. */
record Fondo(String textura, int alto, int filas) {
    static final Fondo INVENTARIO = new Fondo("inventory", 166, 0);

    /** Devuelve null para las pantallas sin textura conocida (se usa un panel gris). */
    static Fondo de(Screen pantalla, int casillas) {
        if (pantalla instanceof InventoryScreen) return INVENTARIO;
        if (pantalla instanceof CraftingScreen) return new Fondo("crafting_table", 166, 0);
        if (pantalla instanceof FurnaceScreen) return new Fondo("furnace", 166, 0);
        if (pantalla instanceof BlastFurnaceScreen) return new Fondo("blast_furnace", 166, 0);
        if (pantalla instanceof SmokerScreen) return new Fondo("smoker", 166, 0);
        if (pantalla instanceof ShulkerBoxScreen) return new Fondo("shulker_box", 166, 0);
        if (pantalla instanceof ContainerScreen) {
            int filas = (casillas - 36) / 9;
            return new Fondo("generic_54", 114 + filas * 18, filas);
        }
        return null;
    }

    void dibujar(GuiGraphicsExtractor graphics) {
        Identifier id = Identifier.withDefaultNamespace("textures/gui/container/" + textura + ".png");
        if (filas == 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, 176, alto, 256, 256);
            return;
        }
        int arriba = filas * 18 + 17;
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, 176, arriba, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, 0, arriba, 0, 126, 176, 96, 256, 256);
    }
}
