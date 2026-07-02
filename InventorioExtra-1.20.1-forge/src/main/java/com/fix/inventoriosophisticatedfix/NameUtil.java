package com.fix.inventoriosophisticatedfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.*;

/**
 * Utility for looking up items by their localized display name (e.g. Chinese names).
 * Builds a reverse map from display name → item ID on first access.
 */
public class NameUtil {

    private static Map<String, List<String>> nameToIds = null;
    private static String cachedLocale = "";

    /** Returns matching item IDs for a display name query (substring match, case-insensitive) */
    public static List<String> findByDisplayName(String query) {
        rebuildIfNeeded();
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) return Collections.emptyList();

        List<String> results = new ArrayList<>();
        for (var entry : nameToIds.entrySet()) {
            if (entry.getKey().contains(q)) {
                results.addAll(entry.getValue());
            }
        }
        return results;
    }

    /** Gets the current display name of an item ID */
    public static String getDisplayName(String itemId) {
        try {
            String[] parts = itemId.split(":", 2);
            if (parts.length != 2) return itemId;
            ResourceLocation rl = new ResourceLocation(parts[0], parts[1]);
            Item item = BuiltInRegistries.ITEM.get(rl);
            if (item == null) return itemId;
            return Component.translatable(item.getDescriptionId()).getString();
        } catch (Exception e) {
            return itemId;
        }
    }

    /** Returns all registered item IDs */
    public static List<String> getAllItemIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation rl : BuiltInRegistries.ITEM.keySet()) {
            ids.add(rl.toString());
        }
        Collections.sort(ids);
        return ids;
    }

    /** Gets the current display name of a block ID */
    public static String getBlockDisplayName(String blockId) {
        try {
            String[] parts = blockId.split(":", 2);
            if (parts.length != 2) return blockId;
            ResourceLocation rl = new ResourceLocation(parts[0], parts[1]);
            Block block = BuiltInRegistries.BLOCK.get(rl);
            if (block == null) return blockId;
            return Component.translatable(block.getDescriptionId()).getString();
        } catch (Exception e) {
            return blockId;
        }
    }

    /** Returns all registered block IDs */
    public static List<String> getAllBlockIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation rl : BuiltInRegistries.BLOCK.keySet()) {
            ids.add(rl.toString());
        }
        Collections.sort(ids);
        return ids;
    }

    private static void rebuildIfNeeded() {
        String locale = net.minecraft.client.Minecraft.getInstance().getLanguageManager()
                .getSelected();
        if (nameToIds != null && cachedLocale.equals(locale)) return;

        cachedLocale = locale;
        nameToIds = new HashMap<>();

        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation rl = BuiltInRegistries.ITEM.getKey(item);
            if (rl == null) continue;
            String id = rl.toString();
            String displayName = Component.translatable(item.getDescriptionId()).getString().toLowerCase();

            nameToIds.computeIfAbsent(displayName, k -> new ArrayList<>()).add(id);
        }
    }
}
