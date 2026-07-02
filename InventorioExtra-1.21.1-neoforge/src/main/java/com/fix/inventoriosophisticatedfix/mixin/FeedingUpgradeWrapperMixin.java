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
 * Redirects player.getMainHandItem() calls in FeedingUpgradeWrapper to directly
 * access the raw inventory slot, bypassing Inventorio's displayTool override.
 */
@Mixin(
    targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper",
    remap = false
)
public class FeedingUpgradeWrapperMixin {

    @Redirect(
        method = "tryFeedingStack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"
        ),
        remap = false
    )
    private ItemStack inventorioSophisticatedFix$getActualMainHandItem(Player player) {
        return player.getInventory().items.get(player.getInventory().selected);
    }

    @Redirect(
        method = "isFoodCheckActive",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"
        ),
        require = 0,
        remap = false
    )
    private ItemStack inventorioSophisticatedFix$getActualMainHandItemInCheck(Player player) {
        return player.getInventory().items.get(player.getInventory().selected);
    }
}
