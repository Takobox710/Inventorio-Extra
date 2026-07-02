package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.*;

public class NameUtil {

    private static Map<String, List<String>> nameToIds = null;
    private static String cachedLocale = "";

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

    public static String getDisplayName(String itemId) {
        try {
            ResourceLocation rl = ResourceLocation.parse(itemId);
            Item item = BuiltInRegistries.ITEM.get(rl);
            if (item == null) return itemId;
            return Component.translatable(item.getDescriptionId()).getString();
        } catch (Exception e) {
            return itemId;
        }
    }

    public static List<String> getAllItemIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation rl : BuiltInRegistries.ITEM.keySet()) {
            ids.add(rl.toString());
        }
        Collections.sort(ids);
        return ids;
    }

    public static String getBlockDisplayName(String blockId) {
        try {
            ResourceLocation rl = ResourceLocation.parse(blockId);
            Block block = BuiltInRegistries.BLOCK.get(rl);
            if (block == null) return blockId;
            return Component.translatable(block.getDescriptionId()).getString();
        } catch (Exception e) {
            return blockId;
        }
    }

    public static List<String> getAllBlockIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation rl : BuiltInRegistries.BLOCK.keySet()) {
            ids.add(rl.toString());
        }
        Collections.sort(ids);
        return ids;
    }

    private static void rebuildIfNeeded() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getLanguageManager() == null) return;
        String locale = mc.getLanguageManager().getSelected();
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
