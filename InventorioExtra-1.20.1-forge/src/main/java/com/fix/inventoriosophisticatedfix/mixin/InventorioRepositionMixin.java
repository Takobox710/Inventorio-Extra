package com.fix.inventoriosophisticatedfix.mixin;

import com.fix.inventoriosophisticatedfix.ModConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

/**
 * Hook into Inventorio's toggle button positioning.
 *
 * Two injections:
 * 1. addToggleButton (static) — sets initial position for BOTH screens.
 * 2. drawBackground (instance, m_7286_) — overrides position per-frame for InventorioScreen
 *    (which resets button position every frame).
 *
 * Combined mode: both screens use vanillaToggleOffset.
 * Split mode: InventoryScreen uses vanillaToggleOffset, InventorioScreen uses inventorioToggleOffset.
 */
@Mixin(
    targets = "de.rubixdev.inventorio.client.ui.InventorioScreen",
    remap = false
)
public class InventorioRepositionMixin {

    // Reflection for leftPos/topPos (parent class fields, can't use @Shadow)
    private static Field fieldLeftPos;
    private static Field fieldTopPos;
    private static Field fieldToggleButton;
    private static boolean reflectionInit = false;

    private static void initReflection() {
        if (reflectionInit) return;
        reflectionInit = true;
        try {
            // leftPos/topPos on AbstractContainerScreen
            try {
                fieldLeftPos = AbstractContainerScreen.class.getDeclaredField("leftPos");
                fieldTopPos = AbstractContainerScreen.class.getDeclaredField("topPos");
            } catch (NoSuchFieldException e1) {
                try {
                    fieldLeftPos = AbstractContainerScreen.class.getDeclaredField("f_97735_");
                    fieldTopPos = AbstractContainerScreen.class.getDeclaredField("f_97736_");
                } catch (NoSuchFieldException e2) {
                    int count = 0;
                    for (Field f : AbstractContainerScreen.class.getDeclaredFields()) {
                        if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                            if (count == 6) fieldLeftPos = f;
                            if (count == 7) fieldTopPos = f;
                            count++;
                        }
                    }
                }
            }

            // toggleButton on InventorioScreen
            Class<?> targetClass = Class.forName("de.rubixdev.inventorio.client.ui.InventorioScreen");
            for (Field f : targetClass.getDeclaredFields()) {
                if (ImageButton.class.isAssignableFrom(f.getType()) && f.getName().contains("toggle")) {
                    fieldToggleButton = f;
                    break;
                }
            }
            if (fieldToggleButton == null) {
                try { fieldToggleButton = targetClass.getDeclaredField("toggleButton"); } catch (Exception ignored) {}
            }

            if (fieldLeftPos != null) fieldLeftPos.setAccessible(true);
            if (fieldTopPos != null) fieldTopPos.setAccessible(true);
            if (fieldToggleButton != null) fieldToggleButton.setAccessible(true);
        } catch (Exception ignored) {}
    }

    private static int getIntField(Field f, Object obj) {
        initReflection();
        try { if (f != null) return f.getInt(obj); } catch (Exception ignored) {}
        return 0;
    }

    private static ImageButton getToggleButton(Object screen) {
        initReflection();
        try { if (fieldToggleButton != null) return (ImageButton) fieldToggleButton.get(screen); } catch (Exception ignored) {}
        return null;
    }

    /**
     * Apply position offset when the toggle button is first created.
     * Uses vanillaToggleOffset (works for both screens initially).
     */
    @Inject(method = "addToggleButton", at = @At("RETURN"), require = 0)
    private static void inventorioFix$repositionButtonOnCreate(Screen screen, CallbackInfoReturnable<Button> cir) {
        Button button = cir.getReturnValue();
        if (button == null) return;

        int configX = ModConfig.SERVER.vanillaToggleOffsetX.get();
        int configY = ModConfig.SERVER.vanillaToggleOffsetY.get();
        if (configX < 0 && configY < 0) return;

        if (screen instanceof AbstractContainerScreen<?> containerScreen) {
            int lp = getIntField(fieldLeftPos, containerScreen);
            int tp = getIntField(fieldTopPos, containerScreen);
            if (configX >= 0) button.setX(lp + configX);
            if (configY >= 0) button.setY(tp + configY);
        }
    }

    /**
     * Override button position every frame for InventorioScreen.
     * InventorioScreen.drawBackground() resets toggleButton.x/y every frame,
     * so we must re-apply the offset after that reset.
     *
     * Combined mode: use vanillaToggleOffset (same as vanilla screen).
     * Split mode: use inventorioToggleOffset (separate position).
     */
    @Inject(method = "m_7286_", at = @At("RETURN"), require = 0)
    private void inventorioFix$repositionButtonEveryFrame(CallbackInfo ci) {
        ImageButton toggleBtn = getToggleButton(this);
        if (toggleBtn == null) return;

        boolean combined = ModConfig.SERVER.combinedButtonMode.get();
        int configX, configY;

        if (combined) {
            configX = ModConfig.SERVER.vanillaToggleOffsetX.get();
            configY = ModConfig.SERVER.vanillaToggleOffsetY.get();
        } else {
            configX = ModConfig.SERVER.inventorioToggleOffsetX.get();
            configY = ModConfig.SERVER.inventorioToggleOffsetY.get();
        }

        if (configX < 0 && configY < 0) return;

        int lp = getIntField(fieldLeftPos, this);
        int tp = getIntField(fieldTopPos, this);
        if (configX >= 0) toggleBtn.setX(lp + configX);
        if (configY >= 0) toggleBtn.setY(tp + configY);
    }
}
