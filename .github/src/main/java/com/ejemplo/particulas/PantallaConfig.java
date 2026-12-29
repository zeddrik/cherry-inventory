package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

public class PantallaConfig extends Screen {
    public PantallaConfig() {
        super(Component.literal("Partículas del inventario"));
    }

    @Override
    protected void init() {
        Config c = ParticulasInventario.config;
        boton(0, "Tipo: " + Animacion.NOMBRES[Math.floorMod(c.tipo, Animacion.NOMBRES.length)],
                () -> c.tipo = (c.tipo + 1) % Animacion.NOMBRES.length);
        boton(1, "Cantidad: " + c.cantidad, () -> c.cantidad = siguiente(c.cantidad, 20, 120, 20));
        boton(2, "Desvanecido: " + Animacion.DESVANECIDOS[Math.floorMod(c.desvanecido, 3)],
                () -> c.desvanecido = (c.desvanecido + 1) % 3);
        boton(3, "Encogimiento: " + c.encogerMs + " ms", () -> c.encogerMs = siguiente(c.encogerMs, 100, 500, 100));
        boton(4, "Dispersión: " + c.dispersion, () -> c.dispersion = siguiente(c.dispersion, 50, 250, 50));
        boton(5, "Tamaño: " + c.tamano, () -> c.tamano = siguiente(c.tamano, 6, 18, 4));
        boton(6, "Forma: " + Animacion.FORMAS[Math.floorMod(c.forma, Animacion.FORMAS.length)],
                () -> c.forma = (c.forma + 1) % Animacion.FORMAS.length);
        boton(7, "Sonido: " + (c.sonido ? "Sí" : "No"), () -> c.sonido = !c.sonido);
        boton(8, "Opacidad: " + c.opacidad + " %", () -> c.opacidad = siguiente(c.opacidad, 50, 100, 25));
        boton(9, "Lluvia en menú: " + (c.lluviaMenu ? "Sí" : "No"), () -> c.lluviaMenu = !c.lluviaMenu);
        boton(10, "Lluvia AFK: " + (c.lluviaAfk ? "Sí" : "No"), () -> c.lluviaAfk = !c.lluviaAfk);
        boton(11, "AFK tras: " + c.afkSegundos + " s", () -> c.afkSegundos = siguiente(c.afkSegundos, 30, 180, 30));

        addRenderableWidget(Button.builder(Component.literal("Probar"), b -> {
            onClose();
            Animacion.iniciar(false, List.of());
        }).bounds(width / 2 - 102, 172, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(width / 2 + 2, 172, 100, 20).build());
    }

    private static int siguiente(int valor, int minimo, int maximo, int paso) {
        return valor + paso > maximo ? minimo : valor + paso;
    }

    private void boton(int fila, String texto, Runnable accion) {
        addRenderableWidget(Button.builder(Component.literal(texto), b -> {
            accion.run();
            rebuildWidgets();
        }).bounds(width / 2 - 154 + (fila % 2) * 156, 32 + (fila / 2) * 22, 152, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 14, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        ParticulasInventario.config.guardar();
        minecraft.gui.setScreen(null);
    }
}
