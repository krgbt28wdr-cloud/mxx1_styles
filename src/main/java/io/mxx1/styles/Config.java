package io.mxx1.styles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Einstellungen, gespeichert in config/mxx1_styles.json */
public final class Config {
    public int accent = 0xA855F7;        // Menüfarbe (RGB)
    public int effectColor = 0xA855F7;   // Farbe der Effekte (RGB)
    public int killEffect = 0;
    public int maceEffect = 0;
    /** Bereich (z. B. "swords") -> Name des Quell-Packs */
    public Map<String, String> selection = new LinkedHashMap<>();
    /** Eigene Einzel-Einträge: Name (z. B. "diamond_block") -> Name des Quell-Packs */
    public Map<String, String> custom = new LinkedHashMap<>();

    private static Config instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("mxx1_styles.json");
    }

    public static Config get() {
        if (instance == null) load();
        return instance;
    }

    private static void load() {
        try {
            if (Files.exists(file())) {
                instance = GSON.fromJson(Files.readString(file()), Config.class);
            }
        } catch (Exception e) {
            Mxx1StylesClient.LOGGER.warn("Config konnte nicht gelesen werden", e);
        }
        if (instance == null) instance = new Config();
        if (instance.selection == null) instance.selection = new LinkedHashMap<>();
        if (instance.custom == null) instance.custom = new LinkedHashMap<>();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(get()));
        } catch (IOException e) {
            Mxx1StylesClient.LOGGER.warn("Config konnte nicht gespeichert werden", e);
        }
    }
}
