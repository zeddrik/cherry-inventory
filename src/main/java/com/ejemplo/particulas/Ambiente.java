package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Hojas, lluvia y nieve a pantalla completa, con viento movido por el cursor. */
public class Ambiente {
    private static class Particula {
        float x, y, vx, vy, fase, ritmo;
    }

    private final Random azar = new Random();
    private final List<Particula> hojas = new ArrayList<>();
    private final List<Particula> lluvia = new ArrayList<>();
    private final List<Particula> nieve = new ArrayList<>();
    private long anterior;
    private float ratonX = -1, ratonY = -1, reloj, esperaSonido;

    /** mouseX negativo significa que no hay cursor. */
    void dibujar(GuiGraphicsExtractor graphics, Config.Ambiental c, int mouseX, int mouseY) {
        long ahora = System.nanoTime();
        float dt = (ahora - anterior) / 1e9f;
        anterior = ahora;
        if (dt > 0.5f) { // estaba oculto: no arrastrar el movimiento viejo del cursor
            dt = 0;
            ratonX = -1;
            esperaSonido = 0;
        }
        dt = Math.min(dt, 0.05f);
        reloj += dt;

        float vientoX = 0, vientoY = 0;
        if (dt > 0 && mouseX >= 0 && ratonX >= 0) {
            vientoX = Math.max(-300, Math.min(300, (mouseX - ratonX) / dt));
            vientoY = Math.max(-300, Math.min(300, (mouseY - ratonY) / dt));
        }
        ratonX = mouseX;
        ratonY = mouseY;

        int ancho = graphics.guiWidth();
        int alto = graphics.guiHeight();
        float alfaHojas = c.clima == 0 ? Config.alfa(c.hojas.opacidad, c.opacidadMinima) : 0;
        float alfaLluvia = c.clima == 2 ? Config.alfa(c.lluvia.opacidad, c.opacidadMinima) : 0;
        float alfaNieve = c.clima == 1 ? Config.alfa(c.nieve.opacidad, c.opacidadMinima) : 0;

        if (alfaLluvia > 0) {
            ajustar(lluvia, c.lluvia.cantidad, ancho, alto);
            int color = ((int) (255 * alfaLluvia) << 24) | 0x8FB4FF;
            for (Particula p : lluvia) {
                p.y += (220 + p.ritmo * 120) * dt;
                p.x += c.lluvia.dispersion * (0.5f + p.ritmo * 0.5f) * dt;
                envolver(p, ancho, alto, c.lluvia.tamano);
                graphics.fill((int) p.x, (int) p.y, (int) p.x + 1, (int) p.y + c.lluvia.tamano, color);
            }
        }

        if (alfaNieve > 0) {
            ajustar(nieve, c.nieve.cantidad, ancho, alto);
            // Copos de Minecraft: las mismas texturas de la partícula de nieve
            int color = ((int) (255 * alfaNieve) << 24) | 0xECF4FF;
            int lado = Math.max(4, c.nieve.tamano);
            for (Particula p : nieve) {
                p.y += (15 + p.ritmo * 25) * dt;
                p.x += (float) Math.sin(reloj * (0.5f + p.ritmo) + p.fase) * c.nieve.dispersion * 0.5f * dt;
                envolver(p, ancho, alto, lado);
                int cuadro = (int) (reloj * 2 + p.fase) % 8;
                Identifier copo = Identifier.withDefaultNamespace("textures/particle/generic_" + cuadro + ".png");
                graphics.blit(RenderPipelines.GUI_TEXTURED, copo, (int) p.x, (int) p.y, 0, 0,
                        lado, lado, lado, lado, color);
            }
        }

        if (alfaHojas > 0) {
            ajustar(hojas, c.hojas.cantidad, ancho, alto);
            float radio = c.radioViento * 8;
            float freno = (float) Math.exp(-1.5f * dt);
            for (int i = 0; i < hojas.size(); i++) {
                Particula p = hojas.get(i);
                float dx = p.x - mouseX, dy = p.y - mouseY;
                float distancia = (float) Math.sqrt(dx * dx + dy * dy);
                if (mouseX >= 0 && distancia < radio) {
                    float fuerza = (1 - distancia / radio) * 4 * dt;
                    p.vx = Math.max(-140, Math.min(140, p.vx + vientoX * fuerza));
                    p.vy = Math.max(-140, Math.min(140, p.vy + vientoY * fuerza));
                }
                p.vx *= freno;
                p.vy *= freno;
                float deriva = (i % 2 == 0 ? 1 : -1) * c.hojas.dispersion * (0.1f + p.ritmo * 0.3f);
                float vaiven = (float) Math.sin(reloj * (0.8f + p.ritmo) + p.fase) * c.hojas.dispersion * 0.5f;
                p.x += (deriva + vaiven + p.vx) * dt;
                p.y += (18 + p.ritmo * 28 + p.vy) * dt;
                envolver(p, ancho, alto, c.hojas.tamano);
                Hojas.dibujar(graphics, c.tipo, i, i + (int) (reloj * (3 + i % 4)),
                        (int) p.x, (int) p.y, c.hojas.tamano, alfaHojas);
            }
            esperaSonido -= dt;
            if (esperaSonido <= 0) {
                Hojas.sonar(c.volumen);
                esperaSonido = 4 + azar.nextFloat() * 3;
            }
        }
    }

    private void ajustar(List<Particula> lista, int cantidad, int ancho, int alto) {
        while (lista.size() > cantidad) lista.remove(lista.size() - 1);
        while (lista.size() < cantidad) {
            Particula p = new Particula();
            p.x = azar.nextFloat() * ancho;
            p.y = azar.nextFloat() * alto;
            p.fase = azar.nextFloat() * 6.283f;
            p.ritmo = azar.nextFloat();
            lista.add(p);
        }
    }

    private void envolver(Particula p, int ancho, int alto, int margen) {
        if (p.y > alto) {
            p.y = -margen;
            p.x = azar.nextFloat() * ancho;
        }
        if (p.y < -margen - 1) p.y = alto;
        p.x = ((p.x % ancho) + ancho) % ancho;
    }
}
