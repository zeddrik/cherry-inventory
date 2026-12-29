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
    static final String[] NOMBRES = {"Cerezo", "Roble pálido", "Hojas verdes", "Hojas de otoño", "Corazones"};
    private static final String[] TEXTURAS = {"cherry_", "pale_oak_", "leaf_", "leaf_", "heart"};
    private static final int[] COLORES = {0xFFFFFF, 0xFFFFFF, 0x59AE30, 0xE0802A, 0xFFFFFF};
    private static final Identifier INVENTARIO =
            Identifier.withDefaultNamespace("textures/gui/container/inventory.png");

    static final String[] FORMAS = {"Explosión", "Círculo", "Remolino", "Lluvia", "Corazón", "Estrella", "Cuadrado"};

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
        int color = (alfa << 24) | COLORES[tipo];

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
                    px = h.angulo() / 6.283 * graphics.guiWidth() - cx + Math.sin(t * 10 + i) * 8;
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
                case 6 -> { // Cuadrado
                    double lado = u * 4;
                    int n = (int) lado;
                    double f = (lado - n) * 2 - 1;
                    double k = c.dispersion * avance * 0.8;
                    px = (n == 0 ? f : n == 1 ? 1 : n == 2 ? -f : -1) * k;
                    py = (n == 0 ? -1 : n == 1 ? f : n == 2 ? 1 : -f) * k;
                }
                default -> { // Explosión
                    px = Math.cos(angulo) * radio;
                    py = Math.sin(angulo) * radio + 40 * t * t;
                }
            }
            int x = (int) (cx + px) - c.tamano / 2;
            int y = (int) (cy + py) - c.tamano / 2;
            Identifier textura = textura(tipo, h.cuadro() + (int) (t * 12));
            int tinte = color;
            if (lluvia) {
                // Cada hoja se apaga al acercarse a la mitad
                double caida = t * 1.8 - (h.fuerza() - 0.2);
                int a = (int) (alfa * Math.min(1.0, (1 - caida) * 2.5));
                tinte = (a << 24) | COLORES[tipo];
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, textura, x, y, 0, 0,
                    c.tamano, c.tamano, c.tamano, c.tamano, tinte);
        }
    }

    private static Identifier textura(int tipo, int cuadro) {
        String nombre = TEXTURAS[tipo];
        if (nombre.endsWith("_")) {
            nombre += cuadro % 12;
        }
        return Identifier.withDefaultNamespace("textures/particle/" + nombre + ".png");
    }

    /** Lluvia continua a pantalla completa, para el menú principal y el modo AFK. */
    static void lluviaAmbiente(GuiGraphicsExtractor graphics) {
        Config c = ParticulasInventario.config;
        int tipo = Math.floorMod(c.tipo, NOMBRES.length);
        int color = ((int) (255 * 0.7f * c.opacidad / 100f) << 24) | COLORES[tipo];
        double segundos = System.nanoTime() / 1e9;
        int ancho = graphics.guiWidth();
        int alto = graphics.guiHeight();

        for (int i = 0; i < 60; i++) {
            double velocidad = 0.08 + (i % 7) * 0.012;
            double caida = (segundos * velocidad + i * 0.7548776662) % 1.0;
            int x = (int) ((i * 0.6180339887) % 1.0 * ancho + Math.sin(segundos + i) * 10);
            int y = (int) (caida * (alto + c.tamano * 2)) - c.tamano;
            graphics.blit(RenderPipelines.GUI_TEXTURED, textura(tipo, i + (int) (segundos * 6)), x, y, 0, 0,
                    c.tamano, c.tamano, c.tamano, c.tamano, color);
        }
    }
}
