package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

public class PantallaConfig extends Screen {
    private static final String[] PESTANAS = {"General", "Al cerrar", "Menú y AFK"};
    private int pestana = 0;
    private int fila = 0;
    private boolean confirmar = false;

    public PantallaConfig() {
        super(Component.literal("Partículas del inventario"));
    }

    @Override
    protected void init() {
        Config c = ParticulasInventario.config;
        Config d = new Config(); // valores de fábrica
        fila = 0;

        for (int i = 0; i < PESTANAS.length; i++) {
            int indice = i;
            Button b = boton(PESTANAS[i], width / 2 - 153 + i * 103, 26, 100, () -> pestana = indice);
            b.active = pestana != i;
        }

        if (pestana == 0) {
            opcion("Mod: " + (c.activo ? "Activado" : "Desactivado"),
                    () -> c.activo = !c.activo, () -> c.activo = d.activo);
            opcion("Sonido: " + siNo(c.sonido), () -> c.sonido = !c.sonido, () -> c.sonido = d.sonido);
            opcion("Opacidad: " + c.opacidad + " %",
                    () -> c.opacidad = siguiente(c.opacidad, 50, 100, 25), () -> c.opacidad = d.opacidad);
        } else if (pestana == 1) {
            opcion("Hojas: " + nombre(Animacion.NOMBRES, c.tipo),
                    () -> c.tipo = (c.tipo + 1) % Animacion.NOMBRES.length, () -> c.tipo = d.tipo);
            opcion("Forma: " + nombre(Animacion.FORMAS, c.forma),
                    () -> c.forma = (c.forma + 1) % Animacion.FORMAS.length, () -> c.forma = d.forma);
            opcion("Cantidad: " + c.cantidad,
                    () -> c.cantidad = siguiente(c.cantidad, 20, 120, 20), () -> c.cantidad = d.cantidad);
            opcion("Dispersión: " + c.dispersion,
                    () -> c.dispersion = siguiente(c.dispersion, 50, 250, 50), () -> c.dispersion = d.dispersion);
            opcion("Tamaño: " + c.tamano,
                    () -> c.tamano = siguiente(c.tamano, 6, 18, 4), () -> c.tamano = d.tamano);
            opcion("Desvanecido: " + nombre(Animacion.DESVANECIDOS, c.desvanecido),
                    () -> c.desvanecido = (c.desvanecido + 1) % 3, () -> c.desvanecido = d.desvanecido);
            opcion("Encogimiento: " + c.encogerMs + " ms",
                    () -> c.encogerMs = siguiente(c.encogerMs, 100, 500, 100), () -> c.encogerMs = d.encogerMs);
        } else {
            opcion("Clima en menú: " + nombre(Animacion.CLIMAS, c.climaMenu),
                    () -> c.climaMenu = (c.climaMenu + 1) % 4, () -> c.climaMenu = d.climaMenu);
            opcion("Hojas en menú: " + nombre(Animacion.NOMBRES, c.hojasMenu),
                    () -> c.hojasMenu = (c.hojasMenu + 1) % Animacion.NOMBRES.length,
                    () -> c.hojasMenu = d.hojasMenu);
            opcion("Clima AFK: " + nombre(Animacion.CLIMAS, c.climaAfk),
                    () -> c.climaAfk = (c.climaAfk + 1) % 4, () -> c.climaAfk = d.climaAfk);
            opcion("Hojas AFK: " + nombre(Animacion.NOMBRES, c.hojasAfk),
                    () -> c.hojasAfk = (c.hojasAfk + 1) % Animacion.NOMBRES.length,
                    () -> c.hojasAfk = d.hojasAfk);
            opcion("AFK tras: " + c.afkSegundos + " s",
                    () -> c.afkSegundos = siguiente(c.afkSegundos, 30, 180, 30),
                    () -> c.afkSegundos = d.afkSegundos);
        }

        boton(confirmar ? "¿Seguro?" : "Restablecer todo", width / 2 - 153, 214, 100, () -> {
            if (confirmar) ParticulasInventario.config = new Config();
            confirmar = !confirmar;
        });
        boton("Probar", width / 2 - 50, 214, 100, () -> {
            onClose();
            if (ParticulasInventario.config.activo) Animacion.iniciar(false, List.of());
        });
        boton("Listo", width / 2 + 53, 214, 100, this::onClose);
    }

    private Button boton(String texto, int x, int y, int ancho, Runnable accion) {
        return addRenderableWidget(Button.builder(Component.literal(texto), b -> {
            accion.run();
            if (minecraft.gui.screen() == this) rebuildWidgets();
        }).bounds(x, y, ancho, 20).build());
    }

    /** Una fila: el botón de la opción y, al lado, el que la restablece. */
    private void opcion(String texto, Runnable cambiar, Runnable restablecer) {
        int y = 52 + fila++ * 22;
        boton(texto, width / 2 - 115, y, 208, cambiar);
        boton("↺", width / 2 + 95, y, 20, restablecer);
    }

    private static String nombre(String[] lista, int indice) {
        return lista[Math.floorMod(indice, lista.length)];
    }

    private static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    private static int siguiente(int valor, int minimo, int maximo, int paso) {
        return valor + paso > maximo ? minimo : valor + paso;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        ParticulasInventario.config.guardar();
        minecraft.gui.setScreen(null);
    }
}
