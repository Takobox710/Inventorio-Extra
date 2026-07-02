package com.fix.inventoriosophisticatedfix;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Server-side tick handler for whitelist enforcement.
 * Uses Inventorio's public API via reflection — no compile dependency needed.
 */
public class ForgeTickHandler {

    private static final Logger LOG = LoggerFactory.getLogger("InventorioFix");
    private static int logCooldown = 0;

    // Cached reflection references
    private static Method getInventoryAddonMethod;
    private static Method getDisplayToolMethod;
    private static Method setDisplayToolMethod;
    private static boolean reflectionFailed = false;

    public static void onServerTick(MinecraftServer server) {
        if (reflectionFailed) return;

        // Master switch: if tool replacement is off, skip cleanup
        if (!ModConfig.get().toolReplacementEnabled) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player == null || player.isSpectator()) continue;

            try {
                Object addon = getAddon(player);
                if (addon == null) continue;

                ItemStack displayTool = (ItemStack) getDisplayToolMethod.invoke(addon);
                if (displayTool.isEmpty()) continue;

                ItemStack mainHand = getRawMainHandItem(player);
                if (mainHand.isEmpty()) continue;

                if (WhitelistUtil.isWhitelisted(mainHand)) {
                    setDisplayToolMethod.invoke(addon, ItemStack.EMPTY);
                    if (logCooldown <= 0) {
                        LOG.info("[Whitelist] Cleared displayTool for whitelisted item: {}", mainHand.getItem());
                        logCooldown = 100;
                    }
                }

                if (logCooldown > 0) logCooldown--;
            } catch (Exception e) {
                if (!reflectionFailed) {
                    LOG.error("[Whitelist] ForgeTickHandler failed", e);
                    reflectionFailed = true;
                }
            }
        }
    }

    private static Object getAddon(Player player) throws Exception {
        if (getInventoryAddonMethod == null) {
            Class<?> addonClass = Class.forName("de.rubixdev.inventorio.player.PlayerInventoryAddon");
            getInventoryAddonMethod = addonClass.getMethod("getInventoryAddon", Player.class);
            getDisplayToolMethod = findMethodInHierarchy(addonClass, "getDisplayTool");
            setDisplayToolMethod = findMethodInHierarchy(addonClass, "setDisplayTool", ItemStack.class);
        }
        return getInventoryAddonMethod.invoke(null, player);
    }

    private static Method findMethodInHierarchy(Class<?> clazz, String name, Class<?>... params) throws Exception {
        Class<?> c = clazz;
        while (c != null) {
            try { return c.getMethod(name, params); }
            catch (NoSuchMethodException e) { c = c.getSuperclass(); }
        }
        throw new NoSuchMethodException(name);
    }

    /**
     * Read the raw item from the selected hotbar slot WITHOUT going through
     * player.getMainHandItem(), which is intercepted by Inventorio's mixin.
     */
    private static ItemStack getRawMainHandItem(Player player) {
        Inventory inv = player.getInventory();
        return inv.getItem(inv.selected);
    }
}
