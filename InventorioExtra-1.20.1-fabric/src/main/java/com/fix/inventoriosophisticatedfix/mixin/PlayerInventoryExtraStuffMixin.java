package com.fix.inventoriosophisticatedfix.mixin;

import com.fix.inventoriosophisticatedfix.BlockWhitelistUtil;
import com.fix.inventoriosophisticatedfix.ModConfig;
import com.fix.inventoriosophisticatedfix.WhitelistUtil;
import de.rubixdev.inventorio.player.inventory.PlayerInventoryHandFeatures;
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
 * Injects into Inventorio's PlayerInventoryExtraStuff to control tool replacement.
 * Extends the target class so the mixin hierarchy matches.
 */
@Mixin(value = de.rubixdev.inventorio.player.inventory.PlayerInventoryExtraStuff.class, remap = true)
public abstract class PlayerInventoryExtraStuffMixin extends PlayerInventoryHandFeatures {

    // Dummy constructor (never called — mixin is merged into target)
    private PlayerInventoryExtraStuffMixin(Player player) { super(player); }

    @Unique private static final Logger FIX_LOG = LoggerFactory.getLogger("InventorioFix");

    @Unique private static Method getAddonMethod;
    @Unique private static Method setDisplayToolMethod;
    @Unique private static Field toolBeltField;
    @Unique private static boolean toolBeltReflectionFailed = false;

    // ========== getMiningSpeedMultiplier ==========

    @Inject(method = "getMiningSpeedMultiplier", at = @At("HEAD"), cancellable = true, remap = false)
    private void inventorioFix$onGetMiningSpeed(BlockState blockState, CallbackInfoReturnable<Float> cir) {
        try {
            if (!ModConfig.toolReplacementEnabled) {
                cir.setReturnValue(1.0f);
                return;
            }

            if (BlockWhitelistUtil.isBlockWhitelisted(blockState)) {
                cir.setReturnValue(1.0f);
                return;
            }

            ItemStack mainHand = getRawMainHandItem();

            if (!mainHand.isEmpty() && WhitelistUtil.isWhitelisted(mainHand)) {
                cir.setReturnValue(1.0f);
                return;
            }

            if (!ModConfig.replaceWhenEmptyHanded && mainHand.isEmpty()) {
                cir.setReturnValue(1.0f);
                return;
            }

            if (ModConfig.replaceWhenHoldingTool && !mainHand.isEmpty()) {
                float bestSpeed = searchToolBeltForBetterTool(blockState, mainHand);
                if (bestSpeed > 0) {
                    cir.setReturnValue(bestSpeed);
                    return;
                }
            }
        } catch (Exception e) {
            FIX_LOG.error("[ToolReplacement] getMiningSpeedMultiplier hook failed", e);
        }
    }

    // ========== prePlayerAttack ==========

    @Inject(method = "prePlayerAttack", at = @At("HEAD"), cancellable = true, remap = false)
    private void inventorioFix$onPrePlayerAttack(CallbackInfo ci) {
        try {
            if (!ModConfig.toolReplacementEnabled) {
                ci.cancel();
                return;
            }

            ItemStack mainHand = getRawMainHandItem();

            if (!mainHand.isEmpty() && WhitelistUtil.isWhitelisted(mainHand)) {
                ci.cancel();
                return;
            }

            if (!ModConfig.replaceWhenEmptyHanded && mainHand.isEmpty()) {
                ci.cancel();
                return;
            }
        } catch (Exception e) {
            FIX_LOG.error("[ToolReplacement] prePlayerAttack hook failed", e);
        }
    }

    // ========== playerAttackConditions (private) — bypass tool guard ==========

    @Inject(method = "playerAttackConditions", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void inventorioFix$onPlayerAttackConditions(CallbackInfoReturnable<Boolean> cir) {
        if (ModConfig.toolReplacementEnabled && ModConfig.replaceWhenHoldingTool) {
            cir.setReturnValue(true);
        }
    }

    // ========== Tool belt search ==========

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
            Class<?> addonClass = Class.forName("de.rubixdev.inventorio.player.PlayerInventoryAddon");
            getAddonMethod = addonClass.getMethod("getInventoryAddon", Player.class);
            setDisplayToolMethod = findMethodInHierarchy(addonClass, "setDisplayTool", ItemStack.class);

            Class<?> extClass = addonClass.getSuperclass();
            while (extClass != null) {
                try {
                    toolBeltField = extClass.getField("toolBelt");
                    break;
                } catch (NoSuchFieldException e) {
                    extClass = extClass.getSuperclass();
                }
            }
            if (toolBeltField == null) {
                try {
                    Class<?> invExtClass = Class.forName("de.rubixdev.inventorio.player.inventory.PlayerInventoryExtension");
                    toolBeltField = invExtClass.getField("toolBelt");
                } catch (ClassNotFoundException ignored) {}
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
