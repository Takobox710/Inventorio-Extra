package com.fix.inventoriosophisticatedfix.mixin;

import com.fix.inventoriosophisticatedfix.ModConfig;
import de.rubixdev.inventorio.client.ui.InventorioScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

/**
 * Hook into Inventorio's toggle button positioning.
 * Extends InventorioScreen so the mixin hierarchy matches.
 */
@Mixin(InventorioScreen.class)
public abstract class InventorioRepositionMixin extends AbstractContainerScreen {

    @Shadow(remap = false)
    private ImageButton toggleButton;

    // Dummy constructor (never called — mixin is merged into target)
    private InventorioRepositionMixin() { super(null, null, null); }

    // Reflection for leftPos/topPos (parent class fields)
    private static Field fieldLeftPos;
    private static Field fieldTopPos;
    private static boolean reflectionInit = false;

    private static void initReflection() {
        if (reflectionInit) return;
        reflectionInit = true;
        try {
            try {
                fieldLeftPos = AbstractContainerScreen.class.getDeclaredField("leftPos");
                fieldTopPos = AbstractContainerScreen.class.getDeclaredField("topPos");
            } catch (NoSuchFieldException e1) {
                int count = 0;
                for (Field f : AbstractContainerScreen.class.getDeclaredFields()) {
                    if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        if (count == 6) fieldLeftPos = f;
                        if (count == 7) fieldTopPos = f;
                        count++;
                    }
                }
            }
            if (fieldLeftPos != null) fieldLeftPos.setAccessible(true);
            if (fieldTopPos != null) fieldTopPos.setAccessible(true);
        } catch (Exception ignored) {}
    }

    private static int getIntField(Field f, Object obj) {
        initReflection();
        try { if (f != null) return f.getInt(obj); } catch (Exception ignored) {}
        return 0;
    }

    /**
     * Apply position offset when the toggle button is first created.
     */
    @Inject(method = "addToggleButton", at = @At("RETURN"), require = 0, remap = false)
    private static void inventorioFix$repositionButtonOnCreate(Screen screen, CallbackInfoReturnable<Button> cir) {
        Button button = cir.getReturnValue();
        if (button == null) return;

        int configX = ModConfig.vanillaToggleOffsetX;
        int configY = ModConfig.vanillaToggleOffsetY;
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
     * renderBg is a Minecraft method override — remap=true lets the mixin
     * system map the Mojang name to the runtime (intermediary) name.
     */
    @Inject(method = "renderBg", at = @At("RETURN"), require = 0, remap = true)
    private void inventorioFix$repositionButtonEveryFrame(CallbackInfo ci) {
        if (toggleButton == null) return;

        boolean combined = ModConfig.combinedButtonMode;
        int configX, configY;

        if (combined) {
            configX = ModConfig.vanillaToggleOffsetX;
            configY = ModConfig.vanillaToggleOffsetY;
        } else {
            configX = ModConfig.inventorioToggleOffsetX;
            configY = ModConfig.inventorioToggleOffsetY;
        }

        if (configX < 0 && configY < 0) return;

        int lp = getIntField(fieldLeftPos, this);
        int tp = getIntField(fieldTopPos, this);
        if (configX >= 0) toggleButton.setX(lp + configX);
        if (configY >= 0) toggleButton.setY(tp + configY);
    }
}
