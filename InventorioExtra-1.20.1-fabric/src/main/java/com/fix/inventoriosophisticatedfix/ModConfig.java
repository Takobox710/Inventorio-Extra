package com.fix.inventoriosophisticatedfix;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Simple JSON-based config for Fabric.
 * Stores all settings in config/inventorio_sophisticated_fix.json
 */
public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir()
            .resolve("inventorio_sophisticated_fix.json");

    // Tool replacement toggles
    public static boolean toolReplacementEnabled = true;
    public static boolean replaceWhenEmptyHanded = true;
    public static boolean replaceWhenHoldingTool = false;

    // Whitelists
    public static List<String> toolReplacementWhitelist = new ArrayList<>();
    public static List<String> blockMiningWhitelist = new ArrayList<>();

    // Sort button position
    public static int sortButtonOffsetX = -1;
    public static int sortButtonOffsetY = -1;
    public static boolean showSortButton = true;

    // Button position
    public static boolean combinedButtonMode = true;
    public static int vanillaToggleOffsetX = -1;
    public static int vanillaToggleOffsetY = -1;
    public static int inventorioToggleOffsetX = -1;
    public static int inventorioToggleOffsetY = -1;

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            com.google.gson.JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();

            if (json.has("tool_replacement")) {
                com.google.gson.JsonObject tr = json.getAsJsonObject("tool_replacement");
                if (tr.has("enabled")) toolReplacementEnabled = tr.get("enabled").getAsBoolean();
                if (tr.has("replace_when_empty_handed")) replaceWhenEmptyHanded = tr.get("replace_when_empty_handed").getAsBoolean();
                if (tr.has("replace_when_holding_tool")) replaceWhenHoldingTool = tr.get("replace_when_holding_tool").getAsBoolean();
            }

            if (json.has("tool_replacement_whitelist")) {
                com.google.gson.JsonObject tw = json.getAsJsonObject("tool_replacement_whitelist");
                if (tw.has("items")) {
                    toolReplacementWhitelist = new ArrayList<>();
                    for (JsonElement e : tw.getAsJsonArray("items")) {
                        toolReplacementWhitelist.add(e.getAsString());
                    }
                }
            }

            if (json.has("block_mining_whitelist")) {
                com.google.gson.JsonObject bw = json.getAsJsonObject("block_mining_whitelist");
                if (bw.has("blocks")) {
                    blockMiningWhitelist = new ArrayList<>();
                    for (JsonElement e : bw.getAsJsonArray("blocks")) {
                        blockMiningWhitelist.add(e.getAsString());
                    }
                }
            }

            if (json.has("button_position")) {
                com.google.gson.JsonObject bp = json.getAsJsonObject("button_position");
                if (bp.has("combined_mode")) combinedButtonMode = bp.get("combined_mode").getAsBoolean();
                if (bp.has("vanilla_toggle_x")) vanillaToggleOffsetX = bp.get("vanilla_toggle_x").getAsInt();
                if (bp.has("vanilla_toggle_y")) vanillaToggleOffsetY = bp.get("vanilla_toggle_y").getAsInt();
                if (bp.has("inventorio_toggle_x")) inventorioToggleOffsetX = bp.get("inventorio_toggle_x").getAsInt();
                if (bp.has("inventorio_toggle_y")) inventorioToggleOffsetY = bp.get("inventorio_toggle_y").getAsInt();
                if (bp.has("sort_button_x")) sortButtonOffsetX = bp.get("sort_button_x").getAsInt();
                if (bp.has("sort_button_y")) sortButtonOffsetY = bp.get("sort_button_y").getAsInt();
                if (bp.has("show_sort_button")) showSortButton = bp.get("show_sort_button").getAsBoolean();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        com.google.gson.JsonObject json = new com.google.gson.JsonObject();

        // Tool replacement
        com.google.gson.JsonObject tr = new com.google.gson.JsonObject();
        tr.addProperty("enabled", toolReplacementEnabled);
        tr.addProperty("replace_when_empty_handed", replaceWhenEmptyHanded);
        tr.addProperty("replace_when_holding_tool", replaceWhenHoldingTool);
        json.add("tool_replacement", tr);

        // Tool whitelist
        com.google.gson.JsonObject tw = new com.google.gson.JsonObject();
        com.google.gson.JsonArray itemsArr = new com.google.gson.JsonArray();
        for (String s : toolReplacementWhitelist) itemsArr.add(s);
        tw.add("items", itemsArr);
        json.add("tool_replacement_whitelist", tw);

        // Block whitelist
        com.google.gson.JsonObject bw = new com.google.gson.JsonObject();
        com.google.gson.JsonArray blocksArr = new com.google.gson.JsonArray();
        for (String s : blockMiningWhitelist) blocksArr.add(s);
        bw.add("blocks", blocksArr);
        json.add("block_mining_whitelist", bw);

        // Button position
        com.google.gson.JsonObject bp = new com.google.gson.JsonObject();
        bp.addProperty("combined_mode", combinedButtonMode);
        bp.addProperty("vanilla_toggle_x", vanillaToggleOffsetX);
        bp.addProperty("vanilla_toggle_y", vanillaToggleOffsetY);
        bp.addProperty("inventorio_toggle_x", inventorioToggleOffsetX);
        bp.addProperty("inventorio_toggle_y", inventorioToggleOffsetY);
        bp.addProperty("sort_button_x", sortButtonOffsetX);
        bp.addProperty("sort_button_y", sortButtonOffsetY);
        bp.addProperty("show_sort_button", showSortButton);
        json.add("button_position", bp);

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(json, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
