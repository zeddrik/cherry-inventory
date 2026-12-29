package com.ejemplo.particulas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Animacion {
    static final String[] NOMBRES = {"Cerezo", "Roble pálido", "Álamo amarillo", "Álamo naranja",
            "Álamo rojo", "Hojas verdes", "Hojas de otoño", "Mezcla"};
    private static final String[] TEXTURAS =
            {"cherry_", "pale_oak_", "yellow_poplar_", "orange_poplar_", "red_poplar_", "leaf_", "leaf_"};
    private static final int[] CUADROS = {12, 12, 4, 4, 4, 12, 12};
    private static final int[] PRIMERO = {0, 0, 1, 1, 1, 0, 0};
    private static final int[] COLORES = {0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0x59AE30, 0xE0802A};
    static final String[] CLIMAS = {"Hojas", "Nieve", "Lluvia", "Nada"};
    private static final Identifier INVENTARIO =
            Identifier.withDefaultNamespace("textures/gui/container/inventory.png");

    static final String[] FORMAS = {"Explosión", "Círculo", "Remolino", "Lluvia", "Corazón", "Estrella"};

    static final String[] DESVANECIDOS = {"Rápido", "Medio", "Lento"};
    private static final int[] DURACIONES = {500, 800, 1500};
    private static final float[] INICIO_DESVANECIDO = {0.1f, 0.33f, 0.5f};

    record Objeto(ItemStack stack, int x, int y) {}
    private record Hoja(float angulo, float fuerza, int cuadro) {}

    private static final List<Objeto> objetos = new ArrayList<>();
    private static final List<Hoja> hojas = new ArrayList<>();
    private static long inicio = -1;
    private static boolean supervivencia;

    static void iniciar(boolean esSupervivencia, List<Objeto> contenido) {
        Random azar = new Random();
        supervivencia = esSupervivencia;
        objetos.clear();
        objetos.addAll(contenido);
        hojas.clear();
        for (int i = 0; i < ParticulasInventario.config.cantidad * 3; i++) {
            hojas.add(new Hoja(azar.nextFloat() * 6.283f, 0.2f + azar.nextFloat() * 0.8f, azar.nextInt(12)));
        }
        inicio = System.nanoTime();
        if (ParticulasInventario.config.sonido) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.CHERRY_LEAVES_BREAK, 0.9f + azar.nextFloat() * 0.2f, 1.0f));
        }
    }

    static void detener() {
        inicio = -1;
    }

    static void dibujar(GuiGraphicsExtractor graphics) {
        if (inicio < 0) return;
        Config c = ParticulasInventario.config;
        float ms = (System.nanoTime() - inicio) / 1_000_000f;
        int cx = graphics.guiWidth() / 2;
        int cy = graphics.guiHeight() / 2;

        if (ms < c.encogerMs) {
            float t = ms / c.encogerMs;
            float escala = 1f - t * t;
            // Tamaño del panel según las casillas de la pantalla que se cerró
            int minX = 0, minY = 0, maxX = 160, maxY = 140;
            if (!objetos.isEmpty()) {
                minX = objetos.stream().mapToInt(Objeto::x).min().getAsInt();
                minY = objetos.stream().mapToInt(Objeto::y).min().getAsInt();
                maxX = objetos.stream().mapToInt(Objeto::x).max().getAsInt() + 16;
                maxY = objetos.stream().mapToInt(Objeto::y).max().getAsInt() + 16;
            }

            graphics.pose().pushMatrix();
            graphics.pose().translate(cx, cy);
            graphics.pose().scale(escala, escala);
            if (supervivencia) {
                graphics.pose().translate(-88, -83);
                graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTARIO, 0, 0, 0, 0, 176, 166, 256, 256);
            } else {
                graphics.pose().translate(-(minX + maxX) / 2, -(minY + maxY) / 2);
                graphics.fill(minX - 8, minY - 18, maxX + 8, maxY + 8, 0xFFC6C6C6);
                for (Objeto o : objetos) {
                    graphics.fill(o.x() - 1, o.y() - 1, o.x() + 17, o.y() + 17, 0xFF8B8B8B);
                }
            }
            for (Objeto o : objetos) {
                if (!o.stack().isEmpty()) graphics.item(o.stack(), o.x(), o.y());
            }
            graphics.pose().popMatrix();
            return;
        }

        boolean lluvia = Math.floorMod(c.forma, FORMAS.length) == 3;
        // La lluvia cruza toda la pantalla, así que dura el doble
        int nivel = Math.floorMod(c.desvanecido, DESVANECIDOS.length);
        float t = (ms - c.encogerMs) / (DURACIONES[nivel] * (lluvia ? 2f : 1f));
        if (t >= 1f) {
            detener();
            return;
        }

        int tipo = Math.floorMod(c.tipo, NOMBRES.length);
        float avance = 1f - (1f - t) * (1f - t) * (1f - t);
        float visible = Math.min(1f, (1f - t) / (1f - INICIO_DESVANECIDO[nivel]));
        // La lluvia es un velo: siempre semitransparente
        int alfa = (int) (255 * visible * c.opacidad / 100f * (lluvia ? 0.6f : 1f));

        int forma = Math.floorMod(c.forma, FORMAS.length);
        int total = lluvia ? hojas.size() : Math.min(c.cantidad, hojas.size());
        for (int i = 0; i < total; i++) {
            Hoja h = hojas.get(i);
            double u = (double) i / total; // posición de la hoja sobre el contorno
            double radio = h.fuerza() * c.dispersion * avance;
            double angulo = h.angulo();
            double px, py;
            switch (forma) {
                case 1 -> { // Círculo
                    px = Math.cos(u * Math.PI * 2) * c.dispersion * avance;
                    py = Math.sin(u * Math.PI * 2) * c.dispersion * avance;
                }
                case 2 -> { // Remolino
                    px = Math.cos(angulo + t * 6) * radio;
                    py = Math.sin(angulo + t * 6) * radio;
                }
                case 3 -> { // Lluvia en toda la pantalla
                    double caida = t * 1.8 - (h.fuerza() - 0.2);
                    if (caida < 0 || caida > 1) continue;
                    px = h.angulo() / 6.283 * graphics.guiWidth() - cx
                            + (i % 2 == 0 ? 1 : -1) * caida * (30 + 60 * h.fuerza())
                            + Math.sin(t * 8 + i) * 14;
                    // Llega solo hasta la mitad de la pantalla
                    py = caida * (graphics.guiHeight() / 2.0 + c.tamano) - c.tamano - cy;
                }
                case 4 -> { // Corazón
                    double a = u * Math.PI * 2;
                    double k = c.dispersion * avance / 17.0;
                    px = 16 * Math.pow(Math.sin(a), 3) * k;
                    py = -(13 * Math.cos(a) - 5 * Math.cos(2 * a)
                            - 2 * Math.cos(3 * a) - Math.cos(4 * a)) * k;
                }
                case 5 -> { // Estrella de cinco puntas
                    double tramo = u * 10;
                    int v = (int) tramo;
                    double f = tramo - v;
                    double r0 = v % 2 == 0 ? 1.0 : 0.45;
                    double r1 = v % 2 == 0 ? 0.45 : 1.0;
                    double a0 = -Math.PI / 2 + v * Math.PI / 5;
                    double a1 = a0 + Math.PI / 5;
                    double k = c.dispersion * avance;
                    px = (Math.cos(a0) * r0 * (1 - f) + Math.cos(a1) * r1 * f) * k;
                    py = (Math.sin(a0) * r0 * (1 - f) + Math.sin(a1) * r1 * f) * k;
                }
                default -> { // Explosión
                    px = Math.cos(angulo) * radio;
                    py = Math.sin(angulo) * radio + 40 * t * t;
                }
            }
            int x = (int) (cx + px) - c.tamano / 2;
            int y = (int) (cy + py) - c.tamano / 2;
            int clase = tipo == TEXTURAS.length ? i % TEXTURAS.length : tipo; // Mezcla
            Identifier textura = textura(clase, h.cuadro() + (int) (t * 8));
            int tinte = (alfa << 24) | COLORES[clase];
            if (lluvia) {
                // Cada hoja se apaga al acercarse a la mitad
                double caida = t * 1.8 - (h.fuerza() - 0.2);
                int a = (int) (alfa * Math.min(1.0, (1 - caida) * 2.5));
                tinte = (a << 24) | COLORES[clase];
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, textura, x, y, 0, 0,
                    c.tamano, c.tamano, c.tamano, c.tamano, tinte);
        }
    }

    private static Identifier textura(int clase, int cuadro) {
        String nombre = TEXTURAS[clase] + (PRIMERO[clase] + cuadro % CUADROS[clase]);
        return Identifier.withDefaultNamespace("textures/particle/" + nombre + ".png");
    }

    /** Clima a pantalla completa, para el menú principal y el modo AFK. */
    static void ambiente(GuiGraphicsExtractor graphics, int clima, int hojasElegidas) {
        Config c = ParticulasInventario.config;
        double segundos = System.nanoTime() / 1e9;
        int ancho = graphics.guiWidth();
        int alto = graphics.guiHeight();

        switch (Math.floorMod(clima, CLIMAS.length)) {
            case 0 -> hojasCayendo(graphics, hojasElegidas, segundos);
            case 1 -> franjas(graphics, "snow", segundos * 30, Math.sin(segundos * 0.7) * 12, 0.9f);
            case 2 -> franjas(graphics, "rain", segundos * 300, 0, 0.6f);
            default -> { }
        }
    }

    private static void hojasCayendo(GuiGraphicsExtractor graphics, int elegidas, double segundos) {
        Config c = ParticulasInventario.config;
        int tipo = Math.floorMod(elegidas, NOMBRES.length);
        int alfa = (int) (255 * 0.75f * c.opacidad / 100f);
        int ancho = graphics.guiWidth();
        int alto = graphics.guiHeight();

        for (int i = 0; i < 70; i++) {
            int clase = tipo == TEXTURAS.length ? i % TEXTURAS.length : tipo;
            double velocidad = 0.07 + (i * 0.3819) % 1.0 * 0.11;
            double caida = (segundos * velocidad + i * 0.7548776662) % 1.0;
            // La mitad deriva a la derecha y la otra a la izquierda, para que se crucen
            double deriva = (i % 2 == 0 ? 1 : -1) * segundos * (8 + i % 11 * 3);
            double vaiven = Math.sin(segundos * (0.8 + i % 5 * 0.3) + i) * (8 + i % 7 * 4);
            double px = (i * 0.6180339887) % 1.0 * ancho + deriva + vaiven;
            px = ((px % ancho) + ancho) % ancho;
            int y = (int) (caida * (alto + c.tamano * 2)) - c.tamano;
            graphics.blit(RenderPipelines.GUI_TEXTURED, textura(clase, i + (int) (segundos * (4 + i % 4))),
                    (int) px, y, 0, 0, c.tamano, c.tamano, c.tamano, c.tamano, (alfa << 24) | COLORES[clase]);
        }
    }

    /** Nieve y lluvia usando las texturas del juego, repetidas en mosaico. */
    private static void franjas(GuiGraphicsExtractor graphics, String nombre, double caida,
                                double costado, float fuerza) {
        Identifier textura = Identifier.withDefaultNamespace("textures/environment/" + nombre + ".png");
        int color = ((int) (255 * fuerza * ParticulasInventario.config.opacidad / 100f) << 24) | 0xFFFFFF;

        for (int x = -64, columna = 0; x < graphics.guiWidth() + 64; x += 64, columna++) {
            int desfase = (int) ((caida + columna * 97) % 256);
            for (int y = desfase - 256; y < graphics.guiHeight(); y += 256) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, textura, x + (int) costado, y, 0, 0,
                        64, 256, 64, 256, color);
            }
        }
    }
}
