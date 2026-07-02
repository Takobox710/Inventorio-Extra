package com.fix.inventoriosophisticatedfix.mixin;

import com.fix.inventoriosophisticatedfix.BlockWhitelistUtil;
import com.fix.inventoriosophisticatedfix.ModConfig;
import com.fix.inventoriosophisticatedfix.WhitelistUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Injects into Inventorio's PlayerInventoryExtraStuff to control tool replacement
 * based on config settings: master switch, whitelist, empty-hand, holding-tool.
 */
@Mixin(
    targets = "de.rubixdev.inventorio.player.inventory.PlayerInventoryExtraStuff",
    remap = false
)
public class PlayerInventoryExtraStuffMixin {

    @Unique private static final Logger FIX_LOG = LoggerFactory.getLogger("InventorioFix");

    // Cached reflection for tool belt access
    @Unique private static Method getAddonMethod;
    @Unique private static Method setDisplayToolMethod;
    @Unique private static Field toolBeltField;
    @Unique private static boolean toolBeltReflectionFailed = false;

    // ========== getMiningSpeedMultiplier ==========

    @Inject(method = "getMiningSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void inventorioFix$onGetMiningSpeed(BlockState blockState, CallbackInfoReturnable<Float> cir) {
        try {
            // 1. Master switch
            if (!ModConfig.SERVER.toolReplacementEnabled.get()) {
                cir.setReturnValue(1.0f);
                return;
            }

            // 1.5 Block whitelist check (mining only)
            if (BlockWhitelistUtil.isBlockWhitelisted(blockState)) {
                cir.setReturnValue(1.0f);
                return;
            }

            ItemStack mainHand = getRawMainHandItem();

            // 2. Whitelist
            if (!mainHand.isEmpty() && WhitelistUtil.isWhitelisted(mainHand)) {
                cir.setReturnValue(1.0f);
                return;
            }

            // 3. Empty hand check
            if (!ModConfig.SERVER.replaceWhenEmptyHanded.get() && mainHand.isEmpty()) {
                cir.setReturnValue(1.0f);
                return;
            }

            // 4. Replace when holding tool — bypass Inventorio's guard
            if (ModConfig.SERVER.replaceWhenHoldingTool.get() && !mainHand.isEmpty()) {
                float bestSpeed = searchToolBeltForBetterTool(blockState, mainHand);
                if (bestSpeed > 0) {
                    cir.setReturnValue(bestSpeed);
                    return;
                }
                // No better tool found — fall through to Inventorio's normal logic
            }
        } catch (Exception e) {
            FIX_LOG.error("[ToolReplacement] getMiningSpeedMultiplier hook failed", e);
        }
    }

    // ========== prePlayerAttack ==========

    @Inject(method = "prePlayerAttack", at = @At("HEAD"), cancellable = true)
    private void inventorioFix$onPrePlayerAttack(CallbackInfo ci) {
        try {
            // 1. Master switch
            if (!ModConfig.SERVER.toolReplacementEnabled.get()) {
                ci.cancel();
                return;
            }

            ItemStack mainHand = getRawMainHandItem();

            // 2. Whitelist
            if (!mainHand.isEmpty() && WhitelistUtil.isWhitelisted(mainHand)) {
                ci.cancel();
                return;
            }

            // 3. Empty hand check
            if (!ModConfig.SERVER.replaceWhenEmptyHanded.get() && mainHand.isEmpty()) {
                ci.cancel();
                return;
            }

            // 4. Replace when holding tool — let Inventorio proceed
            //    (playerAttackConditions injection handles the guard bypass)
        } catch (Exception e) {
            FIX_LOG.error("[ToolReplacement] prePlayerAttack hook failed", e);
        }
    }

    // ========== playerAttackConditions (private) — bypass tool guard ==========

    @Inject(method = "playerAttackConditions", at = @At("HEAD"), cancellable = true, require = 0)
    private void inventorioFix$onPlayerAttackConditions(CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.SERVER.toolReplacementEnabled.get()
                && ModConfig.SERVER.replaceWhenHoldingTool.get()) {
            cir.setReturnValue(true);
        }
    }

    // ========== Tool belt search for replaceWhenHoldingTool ==========

    /**
     * Searches the tool belt for a faster tool than the one currently held.
     * If found, sets displayTool via reflection and returns the speed.
     * Returns 0 if no better tool was found.
     */
    @Unique
    private float searchToolBeltForBetterTool(BlockState blockState, ItemStack currentHand) {
        if (toolBeltReflectionFailed) return 0;

        try {
            Player player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null) return 0;

            Object addon = getAddon(player);
            if (addon == null) return 0;

            @SuppressWarnings("unchecked")
            List<ItemStack> toolBelt = (List<ItemStack>) toolBeltField.get(addon);
            float handSpeed = Math.max(1.0f, currentHand.getDestroySpeed(blockState));

            ItemStack bestTool = ItemStack.EMPTY;
            float bestSpeed = handSpeed;

            for (ItemStack tool : toolBelt) {
                if (tool.isEmpty()) continue;
                float speed = tool.getDestroySpeed(blockState);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestTool = tool;
                }
            }

            if (!bestTool.isEmpty()) {
                setDisplayToolMethod.invoke(addon, bestTool);
                return bestSpeed;
            }
        } catch (Exception e) {
            FIX_LOG.error("[ReplaceWhenHoldingTool] Tool belt search failed", e);
            toolBeltReflectionFailed = true;
        }
        return 0;
    }

    // ========== Reflection helpers ==========

    @Unique
    private static Object getAddon(Player player) throws Exception {
        if (getAddonMethod == null) {
            Class<?> addonClass = null;
            try {
                addonClass = Class.forName("de.rubixdev.inventorio.player.PlayerInventoryAddon");
            } catch (ClassNotFoundException e) {
                addonClass = Class.forName("me.lizardofoz.inventorio.player.PlayerInventoryAddon");
            }
            getAddonMethod = addonClass.getMethod("getInventoryAddon", Player.class);
            setDisplayToolMethod = findMethodInHierarchy(addonClass, "setDisplayTool", ItemStack.class);

            Class<?> extClass = addonClass.getSuperclass(); // PlayerInventoryExtraStuff
            while (extClass != null) {
                try {
                    toolBeltField = extClass.getField("toolBelt");
                    break;
                } catch (NoSuchFieldException e) {
                    extClass = extClass.getSuperclass();
                }
            }
            if (toolBeltField == null) {
                // Try PlayerInventoryExtension
                try {
                    Class<?> invExtClass = Class.forName("de.rubixdev.inventorio.player.inventory.PlayerInventoryExtension");
                    toolBeltField = invExtClass.getField("toolBelt");
                } catch (ClassNotFoundException e) {
                    Class<?> invExtClass = Class.forName("me.lizardofoz.inventorio.player.inventory.PlayerInventoryExtension");
                    toolBeltField = invExtClass.getField("toolBelt");
                }
            }
        }
        return getAddonMethod.invoke(null, player);
    }

    @Unique
    private static Method findMethodInHierarchy(Class<?> clazz, String name, Class<?>... params) throws Exception {
        Class<?> c = clazz;
        while (c != null) {
            try { return c.getMethod(name, params); }
            catch (NoSuchMethodException e) { c = c.getSuperclass(); }
        }
        throw new NoSuchMethodException(name);
    }

    @Unique
    private static ItemStack getRawMainHandItem() {
        Player player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) return ItemStack.EMPTY;
        Inventory inv = player.getInventory();
        return inv.getItem(inv.selected);
    }
}
