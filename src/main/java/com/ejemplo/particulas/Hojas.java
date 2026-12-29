package com.ejemplo.particulas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Texturas y sonido de hojas, compartidos por todos los efectos. */
public class Hojas {
    static final String[] NOMBRES = {"Cerezo", "Roble pálido", "Álamo amarillo", "Álamo naranja",
            "Álamo rojo", "Hojas verdes", "Hojas de otoño", "Mezcla", "Según el bioma"};
    private static int delBioma = 0; // cerezo en el menú principal
    private static final String[] TEXTURAS =
            {"cherry_", "pale_oak_", "yellow_poplar_", "orange_poplar_", "red_poplar_", "leaf_", "leaf_"};
    private static final int[] CUADROS = {12, 12, 4, 4, 4, 12, 12};
    private static final int[] PRIMERO = {0, 0, 1, 1, 1, 0, 0};
    private static final int[] COLORES = {0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0x59AE30, 0xE0802A};

    static void dibujar(GuiGraphicsExtractor graphics, int tipo, int indice, int cuadro,
                        int x, int y, int tamano, float alfa) {
        int clase = Math.floorMod(tipo, NOMBRES.length);
        if (clase == NOMBRES.length - 1) clase = delBioma;
        if (clase == TEXTURAS.length) clase = indice % TEXTURAS.length; // Mezcla
        String nombre = TEXTURAS[clase] + (PRIMERO[clase] + Math.floorMod(cuadro, CUADROS[clase]));
        Identifier textura = Identifier.withDefaultNamespace("textures/particle/" + nombre + ".png");
        int color = ((int) (255 * alfa) << 24) | COLORES[clase];
        graphics.blit(RenderPipelines.GUI_TEXTURED, textura, x, y, 0, 0, tamano, tamano, tamano, tamano, color);
    }

    static void revisarBioma(Minecraft client) {
        if (client.level == null || client.player == null) {
            delBioma = 0;
            return;
        }
        String bioma = client.level.getBiome(client.player.blockPosition()).getRegisteredName();
        delBioma = switch (bioma) {
            case "minecraft:cherry_grove" -> 0;
            case "minecraft:pale_garden" -> 1;
            case "minecraft:dappled_forest" -> 2 + (int) (System.currentTimeMillis() / 4000 % 3); // álamos
            default -> 5; // hojas verdes
        };
    }

    static void sonar(int volumen) {
        if (volumen <= 0) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvents.CHERRY_LEAVES_BREAK, 0.9f + (float) Math.random() * 0.2f, volumen / 100f));
    }
}
