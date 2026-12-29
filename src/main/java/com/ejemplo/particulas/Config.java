package com.ejemplo.particulas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path RUTA = FabricLoader.getInstance().getConfigDir().resolve("particulas-inventario-v2.json");

    public static class Efecto {
        public int cantidad, tamano, dispersion, opacidad;

        Efecto(int cantidad, int tamano, int dispersion, int opacidad) {
            this.cantidad = cantidad;
            this.tamano = tamano;
            this.dispersion = dispersion;
            this.opacidad = opacidad;
        }
    }

    public static class Inventario {
        public int tipo = 0, forma = 0, cantidad = 40, dispersion = 100, tamano = 10;
        public int desvanecido = 800, encogimiento = 200;
        public int opacidad = 100, opacidadMinima = 15, volumen = 80;
    }

    public static class Ambiental {
        public int clima = 0; // 0 hojas, 1 nieve, 2 lluvia, 3 nada
        public int tipo = 0;
        public Efecto hojas;
        public Efecto lluvia = new Efecto(120, 10, 20, 75);
        public Efecto nieve = new Efecto(80, 8, 40, 75);
        public int radioViento = 5, opacidadMinima = 15, volumen = 30;

        Ambiental(int opacidadHojas) {
            hojas = new Efecto(60, 10, 50, opacidadHojas);
        }
    }

    public boolean activo = true;
    public Inventario inventario = new Inventario();
    public Ambiental menu = new Ambiental(75);
    public Ambiental afk = new Ambiental(75);
    public boolean verEnPausa = false;
    public boolean lluviaAfkActiva = true;
    public int afkSegundos = 60;

    /** 0 apaga el efecto; los valores bajos se suben hasta la opacidad mínima. */
    static float alfa(int opacidad, int minima) {
        return opacidad <= 0 ? 0f : Math.max(opacidad, minima) / 100f;
    }

    static Config cargar() {
        try {
            if (Files.exists(RUTA)) {
                Config c = GSON.fromJson(Files.readString(RUTA), Config.class);
                if (c != null && c.inventario != null && c.menu != null && c.afk != null) return c;
            }
        } catch (Exception e) {
            System.err.println("No se pudo leer la configuración: " + e.getMessage());
        }
        return new Config();
    }

    void guardar() {
        try {
            Files.writeString(RUTA, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("No se pudo guardar la configuración: " + e.getMessage());
        }
    }
}
