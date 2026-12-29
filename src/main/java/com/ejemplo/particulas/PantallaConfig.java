package com.ejemplo.particulas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

public class PantallaConfig extends Screen {
    private static final String[] CATEGORIAS = {"Inventario", "Menú principal", "AFK"};

    private final Screen padre;
    private final Ambiente vistaPrevia = new Ambiente();
    private int categoria = 0;
    private int seccion = 0;
    private int fila = 0;
    private boolean probando = false;

    public PantallaConfig(Screen padre) {
        super(Component.literal("Cherry Inventory"));
        this.padre = padre;
    }

    private Config config() {
        return ParticulasInventario.config;
    }

    private Config.Ambiental ambiental() {
        return categoria == 1 ? config().menu : config().afk;
    }

    @Override
    protected void init() {
        fila = 0;
        for (int i = 0; i < 3; i++) {
            int indice = i;
            boton(CATEGORIAS[i], width / 2 - 153 + i * 103, 22, 100, () -> {
                categoria = indice;
                seccion = 0;
                probando = false;
                Animacion.detener();
            }).active = categoria != i;
        }
        String[] secciones = categoria == 0 ? new String[]{"Hojas", "Efectos y sonido"}
                : new String[]{"Hojas", "Lluvia", "Nieve", "Viento y sonido"};
        int anchoSeccion = 306 / secciones.length;
        for (int i = 0; i < secciones.length; i++) {
            int indice = i;
            boton(secciones[i], width / 2 - 153 + i * anchoSeccion, 44, anchoSeccion - 2,
                    () -> seccion = indice).active = seccion != i;
        }

        if (categoria == 0) {
            filasInventario();
        } else {
            filasAmbiente();
        }

        boton("Restablecer pestaña", width / 2 - 153, 214, 116, () -> {
            Config fabrica = new Config();
            if (categoria == 0) config().inventario = fabrica.inventario;
            else if (categoria == 1) {
                config().menu = fabrica.menu;
                config().verEnPausa = fabrica.verEnPausa;
            } else {
                config().afk = fabrica.afk;
                config().afkSegundos = fabrica.afkSegundos;
                config().lluviaAfkActiva = fabrica.lluviaAfkActiva;
            }
            actualizarPrueba();
        });
        boton(probando ? "Detener" : "Probar", width / 2 - 34, 214, 80, () -> {
            probando = !probando;
            if (probando) {
                actualizarPrueba();
                Hojas.sonar(categoria == 0 ? config().inventario.volumen : ambiental().volumen);
            } else {
                Animacion.detener();
            }
        });
        boton("Listo", width / 2 + 49, 214, 104, this::onClose);
        boton(config().activo ? "Mod: Sí" : "Mod: No", 4, 4, 60, () -> {
            config().activo = !config().activo;
            probando = false;
            Animacion.detener();
        });
    }

    private void filasInventario() {
        Config.Inventario c = config().inventario;
        Config.Inventario d = new Config.Inventario();
        if (seccion == 0) {
            opcion("Estilo: " + estilo(c), "Ajustes listos para usar.",
                    () -> aplicarEstilo(c, "Sutil".equals(estilo(c)) ? 1 : "Normal".equals(estilo(c)) ? 2 : 0),
                    () -> aplicarEstilo(c, 1));
            opcion("Tipo de hoja: " + nombre(Hojas.NOMBRES, c.tipo), "Qué hojas salen al cerrar.",
                    () -> c.tipo = (c.tipo + 1) % Hojas.NOMBRES.length, () -> c.tipo = d.tipo);
            opcion("Forma: " + nombre(Animacion.FORMAS, c.forma), "La figura que dibujan las hojas.",
                    () -> c.forma = (c.forma + 1) % Animacion.FORMAS.length, () -> c.forma = d.forma);
            barra("Cantidad", "Cuántas hojas salen.", 10, 150, c.cantidad, d.cantidad, v -> c.cantidad = v);
            barra("Dispersión", "Hasta dónde se separan.", 20, 250, c.dispersion, d.dispersion,
                    v -> c.dispersion = v);
            barra("Tamaño", "Tamaño de cada hoja.", 4, 24, c.tamano, d.tamano, v -> c.tamano = v);
        } else {
            barra("Opacidad", "0 apaga el efecto. 100 es totalmente visible.", 0, 100, c.opacidad,
                    d.opacidad, v -> c.opacidad = v);
            barra("Opacidad mínima", "Valores de opacidad menores se suben hasta este.", 1, 40,
                    c.opacidadMinima, d.opacidadMinima, v -> c.opacidadMinima = v);
            barra("Desvanecimiento (ms)", "Cuánto tardan las hojas en desaparecer.", 200, 2000,
                    c.desvanecido, d.desvanecido, v -> c.desvanecido = v);
            barra("Encogimiento (ms)", "Cuánto tarda en achicarse el inventario. 0 lo quita.", 0, 500,
                    c.encogimiento, d.encogimiento, v -> c.encogimiento = v);
            barra("Volumen", "Sonido de hojas. 0 lo apaga.", 0, 100, c.volumen, d.volumen,
                    v -> c.volumen = v);
        }
    }

    private static final String[] ESTILOS = {"Sutil", "Normal", "Espectacular"};
    // cantidad, dispersión, tamaño, desvanecimiento, opacidad
    private static final int[][] VALORES = {{20, 60, 8, 500, 70}, {40, 100, 10, 800, 100}, {90, 170, 12, 1400, 100}};

    private static String estilo(Config.Inventario c) {
        int[] actual = {c.cantidad, c.dispersion, c.tamano, c.desvanecido, c.opacidad};
        for (int i = 0; i < VALORES.length; i++) {
            if (java.util.Arrays.equals(actual, VALORES[i])) return ESTILOS[i];
        }
        return "Personalizado";
    }

    private static void aplicarEstilo(Config.Inventario c, int i) {
        c.cantidad = VALORES[i][0];
        c.dispersion = VALORES[i][1];
        c.tamano = VALORES[i][2];
        c.desvanecido = VALORES[i][3];
        c.opacidad = VALORES[i][4];
    }

    private void filasAmbiente() {
        Config.Ambiental c = ambiental();
        Config fabrica = new Config();
        Config.Ambiental d = categoria == 1 ? fabrica.menu : fabrica.afk;
        String[] climas = {"Hojas", "Nieve", "Lluvia", "Nada"};
        opcion("Se muestra: " + nombre(climas, c.clima), "Solo se ve un efecto a la vez.",
                () -> {
                    c.clima = (c.clima + 1) % 4;
                    Config.Efecto elegido = c.clima == 0 ? c.hojas : c.clima == 1 ? c.nieve : c.lluvia;
                    if (elegido.opacidad == 0) elegido.opacidad = 75;
                }, () -> c.clima = 0);
        if (seccion == 0) {
            opcion("Tipo de hoja: " + nombre(Hojas.NOMBRES, c.tipo), "Qué hojas caen.",
                    () -> c.tipo = (c.tipo + 1) % Hojas.NOMBRES.length, () -> c.tipo = d.tipo);
            efecto(c.hojas, d.hojas, 200, 4, 24);
        } else if (seccion == 1) {
            efecto(c.lluvia, d.lluvia, 400, 3, 24);
        } else if (seccion == 2) {
            efecto(c.nieve, d.nieve, 300, 4, 16);
        } else {
            barra("Radio del viento", "Zona alrededor del cursor que empuja las hojas.", 2, 10,
                    c.radioViento, d.radioViento, v -> c.radioViento = v);
            barra("Volumen", "Sonido de hojas. 0 lo apaga.", 0, 100, c.volumen, d.volumen,
                    v -> c.volumen = v);
            barra("Opacidad mínima", "Valores de opacidad menores se suben hasta este.", 1, 40,
                    c.opacidadMinima, d.opacidadMinima, v -> c.opacidadMinima = v);
            if (categoria == 1) {
                opcion("Mostrar en pausa: " + siNo(config().verEnPausa),
                        "Usa estos efectos también en el menú de pausa.",
                        () -> config().verEnPausa = !config().verEnPausa,
                        () -> config().verEnPausa = false);
            } else {
                opcion("Efectos AFK: " + siNo(config().lluviaAfkActiva), "Activa o apaga el modo AFK.",
                        () -> config().lluviaAfkActiva = !config().lluviaAfkActiva,
                        () -> config().lluviaAfkActiva = true);
                barra("Activar tras (s)", "Segundos sin moverte para considerarte AFK.", 10, 600,
                        config().afkSegundos, 60, v -> config().afkSegundos = v);
            }
        }
    }

    private void efecto(Config.Efecto c, Config.Efecto d, int maximo, int minTamano, int maxTamano) {
        barra("Opacidad", "0 apaga este efecto.", 0, 100, c.opacidad, d.opacidad, v -> c.opacidad = v);
        barra("Cantidad", "Cuántas partículas hay en pantalla.", 10, maximo, c.cantidad, d.cantidad,
                v -> c.cantidad = v);
        barra("Tamaño", "Tamaño de cada partícula.", minTamano, maxTamano, c.tamano, d.tamano,
                v -> c.tamano = v);
        barra("Dispersión", "Cuánto se desvían hacia los costados.", 0, 100, c.dispersion, d.dispersion,
                v -> c.dispersion = v);
    }

    private Button boton(String texto, int x, int y, int ancho, Runnable accion) {
        return addRenderableWidget(Button.builder(Component.literal(texto), b -> {
            accion.run();
            if (minecraft.gui.screen() == this) rebuildWidgets();
        }).bounds(x, y, ancho, 20).build());
    }

    private void opcion(String texto, String ayuda, Runnable cambiar, Runnable restablecer) {
        int y = 68 + fila++ * 22;
        boton(texto, width / 2 - 115, y, 208, () -> {
            cambiar.run();
            actualizarPrueba();
        }).setTooltip(Tooltip.create(Component.literal(ayuda)));
        boton("↺", width / 2 + 95, y, 20, () -> {
            restablecer.run();
            actualizarPrueba();
        });
    }

    private void barra(String nombre, String ayuda, int min, int max, int valor, int fabrica,
                       IntConsumer guardar) {
        int y = 68 + fila++ * 22;
        Barra barra = new Barra(width / 2 - 115, y, 208, min, max, valor,
                v -> nombre + ": " + (v == 0 && min == 0 ? "Apagado" : v), v -> {
            guardar.accept(v);
            actualizarPrueba();
        });
        barra.setTooltip(Tooltip.create(Component.literal(ayuda)));
        addRenderableWidget(barra);
        boton("↺", width / 2 + 95, y, 20, () -> {
            guardar.accept(fabrica);
            actualizarPrueba();
        });
    }

    /** La vista previa del inventario se repite con los valores nuevos; las demás se actualizan solas. */
    private void actualizarPrueba() {
        if (probando && categoria == 0) Animacion.iniciar(Fondo.INVENTARIO, List.of());
    }

    private static class Barra extends AbstractSliderButton {
        private final int min, max;
        private final IntFunction<String> texto;
        private final IntConsumer guardar;

        Barra(int x, int y, int ancho, int min, int max, int valor, IntFunction<String> texto,
              IntConsumer guardar) {
            super(x, y, ancho, 20, Component.empty(), (double) (valor - min) / (max - min));
            this.min = min;
            this.max = max;
            this.texto = texto;
            this.guardar = guardar;
            updateMessage();
        }

        private int entero() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            if (texto != null) setMessage(Component.literal(texto.apply(entero())));
        }

        @Override
        protected void applyValue() {
            guardar.accept(entero());
        }
    }

    private static String nombre(String[] lista, int indice) {
        return lista[Math.floorMod(indice, lista.length)];
    }

    private static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 9, 0xFFFFFFFF);
        if (probando && config().activo) {
            if (categoria == 0) Animacion.dibujar(graphics);
            else vistaPrevia.dibujar(graphics, ambiental(), mouseX, mouseY);
        }
    }

    @Override
    public void onClose() {
        Animacion.detener();
        config().guardar();
        minecraft.gui.setScreen(padre);
    }
}
