package com.fix.inventoriosophisticatedfix.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes the incompatibility between Inventorio's displayTool system and
 * SophisticatedBackpacks' (SophisticatedCore) auto-feeding upgrade.
 *
 * Bug: When FeedingUpgradeWrapper.tryFeedingStack calls player.getMainHandItem(),
 * Inventorio's mixin on PlayerInventory.getMainHandStack() returns displayTool
 * (a direct reference to a tool belt ItemStack) instead of the actual hotbar item.
 * The feeding code then writes this tool belt reference into the hotbar slot,
 * overwriting the real item and creating a phantom duplicate.
 *
 * Fix: Redirect the getMainHandItem() call in tryFeedingStack to directly access
 * the raw inventory slot, bypassing Inventorio's displayTool override entirely.
 *
 * Also applies to isHeldItemForFood and any other getMainHandItem calls in the
 * same class that interact with feeding logic.
 */
@Mixin(
    targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper",
    remap = false
)
public class FeedingUpgradeWrapperMixin {

    /**
     * Replaces player.getMainHandItem() in tryFeedingStack with a direct inventory
     * slot access that bypasses Inventorio's getMainHandStack mixin.
     */
    @Redirect(
        method = "tryFeedingStack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"
        ),
        remap = false
    )
    private ItemStack inventorioSophisticatedFix$getActualMainHandItem(Player player) {
        return player.getInventory().items.get(player.getInventory().selected);
    }

    /**
     * Same fix for isFoodCheckActive which also reads getMainHandItem during its
     * evaluation. Without this, Inventorio's displayTool can pollute the check.
     */
    @Redirect(
        method = "isFoodCheckActive",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"
        ),
        require = 0,
        remap = false
    )
    private ItemStack inventorioSophisticatedFix$getActualMainHandItemInCheck(Player player) {
        return player.getInventory().items.get(player.getInventory().selected);
    }
}