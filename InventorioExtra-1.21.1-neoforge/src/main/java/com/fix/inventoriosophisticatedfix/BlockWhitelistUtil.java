package com.fix.inventoriosophisticatedfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class BlockWhitelistUtil {

    public static boolean isBlockWhitelisted(BlockState blockState) {
        Block block = blockState.getBlock();
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);

        List<? extends String> whitelist = ModConfig.SERVER.blockMiningWhitelist.get();

        for (String entry : whitelist) {
            if (entry == null || entry.isEmpty()) continue;
            entry = entry.trim().toLowerCase();

            // Tag reference: "#namespace:tag_path"
            if (entry.startsWith("#")) {
                String tagStr = entry.substring(1);
                if (matchesTag(blockState, tagStr)) return true;
                continue;
            }

            // Mod wildcard: "modname:*"
            if (entry.endsWith(":*")) {
                String modId = entry.substring(0, entry.length() - 2);
                if (blockId.getNamespace().equals(modId)) return true;
                continue;
            }

            // Exact block ID
            if (blockId.toString().equals(entry)) return true;
        }

        return false;
    }

    private static boolean matchesTag(BlockState blockState, String tagStr) {
        try {
            String[] parts = tagStr.split(":", 2);
            if (parts.length != 2) return false;
            TagKey<Block> tagKey = TagKey.create(
                    BuiltInRegistries.BLOCK.key(),
                    ResourceLocation.parse(parts[0] + ":" + parts[1])
            );
            return blockState.is(tagKey);
        } catch (Exception e) {
            return false;
        }
    }
}
