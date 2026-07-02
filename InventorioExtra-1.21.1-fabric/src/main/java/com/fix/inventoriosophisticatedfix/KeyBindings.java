package com.fix.inventoriosophisticatedfix;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class KeyBindings {

    public static KeyMapping addToolToWhitelistKey;
    public static KeyMapping addBlockToWhitelistKey;
    public static KeyMapping openToolWhitelistScreenKey;
    public static KeyMapping openBlockWhitelistScreenKey;
    public static KeyMapping toggleMasterSwitchKey;
    public static KeyMapping openConfigScreenKey;
    public static KeyMapping sortInventoryKey;

    private static final String CATEGORY = "key.category.inventorio_sophisticated_fix";

    static {
        addToolToWhitelistKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.add_tool_to_whitelist",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, CATEGORY);

        addBlockToWhitelistKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.add_block_to_whitelist",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY);

        openToolWhitelistScreenKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.open_tool_whitelist_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        openBlockWhitelistScreenKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.open_block_whitelist_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        toggleMasterSwitchKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.toggle_master_switch",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        openConfigScreenKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.open_config_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        sortInventoryKey = new KeyMapping(
                "key.inventorio_sophisticated_fix.sort_inventory",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        while (addToolToWhitelistKey.consumeClick()) {
            handleToggleToolWhitelist(mc);
        }
        while (addBlockToWhitelistKey.consumeClick()) {
            handleToggleBlockWhitelist(mc);
        }
        while (openToolWhitelistScreenKey.consumeClick()) {
            mc.setScreen(new ConfigScreen(null));
        }
        while (openBlockWhitelistScreenKey.consumeClick()) {
            mc.setScreen(new BlockConfigScreen(null));
        }
        while (toggleMasterSwitchKey.consumeClick()) {
            handleToggleMasterSwitch();
        }
        while (openConfigScreenKey.consumeClick()) {
            mc.setScreen(new MainMenuScreen(null));
        }
        while (sortInventoryKey.consumeClick()) {
            handleSortInventory(mc);
        }
    }

    private static void handleToggleToolWhitelist(Minecraft mc) {
        Inventory inv = mc.player.getInventory();
        ItemStack stack = inv.getItem(inv.selected);

        if (stack.isEmpty()) {
            NotificationOverlay.show(
                    Component.translatable("inventorio_sophisticated_fix.notification.no_item").getString(),
                    0xFFFFFF);
            return;
        }

        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String name = NameUtil.getDisplayName(itemId);
        List<String> current = ModConfig.get().toolReplacementWhitelist;

        if (current.contains(itemId)) {
            List<String> newList = new ArrayList<>(current);
            newList.remove(itemId);
            ModConfig.get().toolReplacementWhitelist = newList;
            ModConfig.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.tool_removed").getString(), name),
                    0xFF5555);
        } else {
            List<String> newList = new ArrayList<>(current);
            newList.add(itemId);
            ModConfig.get().toolReplacementWhitelist = newList;
            ModConfig.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.tool_added").getString(), name),
                    0x55FF55);
        }
    }

    private static void handleToggleBlockWhitelist(Minecraft mc) {
        if (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            NotificationOverlay.show(
                    Component.translatable("inventorio_sophisticated_fix.notification.no_block").getString(),
                    0xFFFFFF);
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) mc.hitResult;
        BlockState blockState = mc.level.getBlockState(blockHit.getBlockPos());
        String blockId = BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).toString();
        String name = NameUtil.getBlockDisplayName(blockId);
        List<String> current = ModConfig.get().blockMiningWhitelist;

        if (current.contains(blockId)) {
            List<String> newList = new ArrayList<>(current);
            newList.remove(blockId);
            ModConfig.get().blockMiningWhitelist = newList;
            ModConfig.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.block_removed").getString(), name),
                    0xFF5555);
        } else {
            List<String> newList = new ArrayList<>(current);
            newList.add(blockId);
            ModConfig.get().blockMiningWhitelist = newList;
            ModConfig.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.block_added").getString(), name),
                    0x55FF55);
        }
    }

    private static void handleSortInventory(Minecraft mc) {
        try {
            Class<?> screenClass = Class.forName("de.rubixdev.inventorio.client.ui.InventorioScreen");
            if (mc.screen != null && screenClass.isInstance(mc.screen)) {
                SortNetworkHandler.sendSortRequest();
                mc.getSoundManager().play(
                    net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
        } catch (Exception ignored) {}
    }

    private static void handleToggleMasterSwitch() {
        boolean current = ModConfig.get().toolReplacementEnabled;
        ModConfig.get().toolReplacementEnabled = !current;
        ModConfig.save();

        if (current) {
            NotificationOverlay.show(
                    Component.translatable("inventorio_sophisticated_fix.notification.tool_replacement_off").getString(),
                    0xFF5555);
        } else {
            NotificationOverlay.show(
                    Component.translatable("inventorio_sophisticated_fix.notification.tool_replacement_on").getString(),
                    0x55FF55);
        }
    }
}
