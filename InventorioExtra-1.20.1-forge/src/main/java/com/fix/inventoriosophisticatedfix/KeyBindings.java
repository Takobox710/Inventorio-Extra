package com.fix.inventoriosophisticatedfix;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class KeyBindings {

    public static net.minecraft.client.KeyMapping addToolToWhitelistKey;
    public static net.minecraft.client.KeyMapping addBlockToWhitelistKey;
    public static net.minecraft.client.KeyMapping openToolWhitelistScreenKey;
    public static net.minecraft.client.KeyMapping openBlockWhitelistScreenKey;
    public static net.minecraft.client.KeyMapping toggleMasterSwitchKey;
    public static net.minecraft.client.KeyMapping openConfigScreenKey;
    public static net.minecraft.client.KeyMapping sortInventoryKey;

    private static final String CATEGORY = "key.category.inventorio_sophisticated_fix";

    static {
        addToolToWhitelistKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.add_tool_to_whitelist",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, CATEGORY);

        addBlockToWhitelistKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.add_block_to_whitelist",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY);

        openToolWhitelistScreenKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.open_tool_whitelist_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        openBlockWhitelistScreenKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.open_block_whitelist_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        toggleMasterSwitchKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.toggle_master_switch",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        openConfigScreenKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.open_config_screen",
                InputConstants.UNKNOWN.getValue(), CATEGORY);

        sortInventoryKey = new net.minecraft.client.KeyMapping(
                "key.inventorio_sophisticated_fix.sort_inventory",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(addToolToWhitelistKey);
        event.register(addBlockToWhitelistKey);
        event.register(openToolWhitelistScreenKey);
        event.register(openBlockWhitelistScreenKey);
        event.register(toggleMasterSwitchKey);
        event.register(openConfigScreenKey);
        event.register(sortInventoryKey);
    }

    // NOTE: onClientTick uses @SubscribeEvent on the FORGE event bus.
    // It is registered separately in InventorioSophisticatedFix via
    // MinecraftForge.EVENT_BUS.register(KeyBindings.class).
    // Do NOT register this class on the mod event bus — it contains
    // both mod-bus and forge-bus handlers that must be separated.

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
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
        List<? extends String> current = ModConfig.SERVER.toolReplacementWhitelist.get();

        if (current.contains(itemId)) {
            // Remove from whitelist
            List<String> newList = new ArrayList<>(current);
            newList.remove(itemId);
            ModConfig.SERVER.toolReplacementWhitelist.set(newList);
            ModConfig.SERVER_SPEC.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.tool_removed").getString(), name),
                    0xFF5555);
        } else {
            // Add to whitelist
            List<String> newList = new ArrayList<>(current);
            newList.add(itemId);
            ModConfig.SERVER.toolReplacementWhitelist.set(newList);
            ModConfig.SERVER_SPEC.save();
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
        List<? extends String> current = ModConfig.SERVER.blockMiningWhitelist.get();

        if (current.contains(blockId)) {
            // Remove from whitelist
            List<String> newList = new ArrayList<>(current);
            newList.remove(blockId);
            ModConfig.SERVER.blockMiningWhitelist.set(newList);
            ModConfig.SERVER_SPEC.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.block_removed").getString(), name),
                    0xFF5555);
        } else {
            // Add to whitelist
            List<String> newList = new ArrayList<>(current);
            newList.add(blockId);
            ModConfig.SERVER.blockMiningWhitelist.set(newList);
            ModConfig.SERVER_SPEC.save();
            NotificationOverlay.show(String.format(
                    Component.translatable("inventorio_sophisticated_fix.notification.block_added").getString(), name),
                    0x55FF55);
        }
    }

    private static void handleSortInventory(Minecraft mc) {
        // Only works on Inventorio's inventory screen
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
        boolean current = ModConfig.SERVER.toolReplacementEnabled.get();
        ModConfig.SERVER.toolReplacementEnabled.set(!current);
        ModConfig.SERVER_SPEC.save();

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
