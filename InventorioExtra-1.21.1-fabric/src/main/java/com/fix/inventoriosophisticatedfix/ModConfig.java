package com.fix.inventoriosophisticatedfix;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ModConfig {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .excludeFieldsWithModifiers(java.lang.reflect.Modifier.TRANSIENT, java.lang.reflect.Modifier.STATIC)
            .create();

    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("inventorio_sophisticated_fix.json");

    // Singleton instance
    private static ModConfig INSTANCE = new ModConfig();

    // === Tool replacement settings ===
    public boolean toolReplacementEnabled = true;
    public boolean replaceWhenEmptyHanded = true;
    public boolean replaceWhenHoldingTool = false;

    // === Whitelists ===
    public List<String> toolReplacementWhitelist = new ArrayList<>();
    public List<String> blockMiningWhitelist = new ArrayList<>();

    // === Button position ===
    public boolean combinedButtonMode = true;
    public int vanillaToggleOffsetX = -1;
    public int vanillaToggleOffsetY = -1;
    public int inventorioToggleOffsetX = -1;
    public int inventorioToggleOffsetY = -1;

    // === Sort button position ===
    public int sortButtonOffsetX = -1;
    public int sortButtonOffsetY = -1;
    public boolean showSortButton = true;

    public static ModConfig get() {
        return INSTANCE;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                }
            } catch (IOException e) {
                System.err.println("[InventorioFix] Failed to load config: " + e.getMessage());
            }
        }
        // Save to ensure defaults are written
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[InventorioFix] Failed to save config: " + e.getMessage());
        }
    }
}
