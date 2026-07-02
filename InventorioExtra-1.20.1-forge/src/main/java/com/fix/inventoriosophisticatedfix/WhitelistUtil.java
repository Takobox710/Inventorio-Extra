package com.fix.inventoriosophisticatedfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class WhitelistUtil {

    /**
     * Checks if the given ItemStack is on the whitelist.
     * Supports:
     * - Exact item IDs: "minecraft:compass"
     * - Tag references: "#minecraft:pickaxes"
     * - Mod wildcards: "modname:*"
     */
    public static boolean isWhitelisted(ItemStack stack) {
        if (stack.isEmpty()) return false;

        List<? extends String> whitelist = ModConfig.SERVER.toolReplacementWhitelist.get();
        Item item = stack.getItem();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);

        for (String entry : whitelist) {
            if (entry == null || entry.isEmpty()) continue;
            entry = entry.trim().toLowerCase();

            // Tag reference: "#namespace:tag_path"
            if (entry.startsWith("#")) {
                String tagStr = entry.substring(1);
                if (matchesTag(item, tagStr)) return true;
                continue;
            }

            // Mod wildcard: "modname:*"
            if (entry.endsWith(":*")) {
                String modId = entry.substring(0, entry.length() - 2);
                if (itemId.getNamespace().equals(modId)) return true;
                continue;
            }

            // Exact item ID: "minecraft:compass"
            if (itemId.toString().equals(entry)) return true;
        }

        return false;
    }

    private static boolean matchesTag(Item item, String tagStr) {
        try {
            String[] parts = tagStr.split(":", 2);
            if (parts.length != 2) return false;
            TagKey<Item> tagKey = TagKey.create(BuiltInRegistries.ITEM.key(), new ResourceLocation(parts[0], parts[1]));
            return item.builtInRegistryHolder().is(tagKey);
        } catch (Exception e) {
            return false;
        }
    }
}
