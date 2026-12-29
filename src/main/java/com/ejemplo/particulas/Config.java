package com.ejemplo.particulas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path RUTA = FabricLoader.getInstance().getConfigDir().resolve("particulas-inventario.json");

    public boolean activo = true;
    public boolean sonido = true;
    public int opacidad = 100;

    public int tipo = 0;
    public int forma = 0;
    public int cantidad = 40;
    public int dispersion = 100;
    public int tamano = 10;
    public int desvanecido = 1;
    public int encogerMs = 200;

    public int climaMenu = 0;
    public int hojasMenu = 0;
    public int climaAfk = 0;
    public int hojasAfk = 0;
    public int afkSegundos = 60;

    static Config cargar() {
        try {
            if (Files.exists(RUTA)) {
                Config c = GSON.fromJson(Files.readString(RUTA), Config.class);
                if (c != null) return c;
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
