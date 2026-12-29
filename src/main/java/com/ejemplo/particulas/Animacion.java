package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Animacion {
    static final String[] FORMAS = {"Explosión", "Círculo", "Remolino", "Lluvia", "Corazón", "Estrella"};

    record Objeto(ItemStack stack, int x, int y) {}
    private record Hoja(float angulo, float fuerza, int cuadro) {}

    private static final List<Objeto> objetos = new ArrayList<>();
    private static final List<Hoja> hojas = new ArrayList<>();
    private static long inicio = -1;
    private static Fondo fondo;

    static void iniciar(Fondo nuevoFondo, List<Objeto> contenido) {
        if (Config.alfa(ParticulasInventario.config.inventario.opacidad, 1) == 0) {
            detener();
            return;
        }
        Random azar = new Random();
        fondo = nuevoFondo;
        objetos.clear();
        objetos.addAll(contenido);
        hojas.clear();
        for (int i = 0; i < ParticulasInventario.config.inventario.cantidad * 3; i++) {
            hojas.add(new Hoja(azar.nextFloat() * 6.283f, 0.2f + azar.nextFloat() * 0.8f, azar.nextInt(12)));
        }
        inicio = System.nanoTime();
    }

    static void detener() {
        inicio = -1;
    }

    static void dibujar(GuiGraphicsExtractor graphics) {
        if (inicio < 0) return;
        Config.Inventario c = ParticulasInventario.config.inventario;
        float ms = (System.nanoTime() - inicio) / 1_000_000f;
        int cx = graphics.guiWidth() / 2;
        int cy = graphics.guiHeight() / 2;

        if (ms < c.encogimiento) {
            float t = ms / c.encogimiento;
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
            if (fondo != null) {
                graphics.pose().translate(-88, -fondo.alto() / 2);
                fondo.dibujar(graphics);
            } else {
                graphics.pose().translate(-(minX + maxX) / 2, -(minY + maxY) / 2);
                graphics.fill(minX - 8, minY - 18, maxX + 8, maxY + 8, 0xC0303030);
                for (Objeto o : objetos) {
                    graphics.fill(o.x() - 1, o.y() - 1, o.x() + 17, o.y() + 17, 0xC0606060);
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
                float t = (ms - c.encogimiento) / (c.desvanecido * (lluvia ? 2f : 1f));
        if (t >= 1f) {
            detener();
            return;
        }

        float avance = 1f - (1f - t) * (1f - t) * (1f - t);
        float visible = Math.min(1f, (1f - t) / 0.65f);
        float alfa = visible * Config.alfa(c.opacidad, c.opacidadMinima) * (lluvia ? 0.6f : 1f);
        if (alfa <= 0) return;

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
            float brillo = alfa;
            if (lluvia) {
                // Cada hoja se apaga al acercarse a la mitad
                double caida = t * 1.8 - (h.fuerza() - 0.2);
                brillo *= (float) Math.min(1.0, (1 - caida) * 2.5);
            }
            Hojas.dibujar(graphics, c.tipo, i, h.cuadro() + (int) (t * 8), x, y, c.tamano, brillo);
        }
    }
}
