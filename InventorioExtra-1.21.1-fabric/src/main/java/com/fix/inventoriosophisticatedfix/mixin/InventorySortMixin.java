package com.fix.inventoriosophisticatedfix.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;
import java.util.List;
import org.lwjgl.glfw.GLFW;

/**
 * Adds a sort inventory button to Inventorio's inventory screen.
 * Draws directly in drawBackground (on top of all textures) and handles
 * click detection manually via mouseClicked injection.
 *
 * Sorts vanilla inventory rows (9-35) and Deep Pockets rows independently.
 * Does NOT sort: hotbar, tool belt, utility belt, armor, crafting grid.
 *
 * Fabric version: uses Mojang method names (Loom handles intermediary mapping),
 * sorts directly on client (no network packet), and uses ModConfig static fields.
 */
@Mixin(
    targets = "de.rubixdev.inventorio.client.ui.InventorioScreen",
    remap = false
)
public class InventorySortMixin {

    private static final Logger SORT_LOGGER = LoggerFactory.getLogger("InventorioExtras/Sort");

    // Sort button textures (10x10 each)
    @Unique private static final ResourceLocation SORT_BUTTON_TEXTURE =
        ResourceLocation.fromNamespaceAndPath("inventorio_sophisticated_fix", "textures/gui/sort_button.png");
    @Unique private static final ResourceLocation SORT_BUTTON_HOVER_TEXTURE =
        ResourceLocation.fromNamespaceAndPath("inventorio_sophisticated_fix", "textures/gui/sort_button_hover.png");

    // Tooltip colors
    @Unique private static final int COLOR_TOOLTIP_BG = 0xF0100010;

    // Button position: default offsets (used when config is -1)
    @Unique private static final int DEFAULT_SORT_BTN_XOFF = 154;
    @Unique private static final int DEFAULT_SORT_BTN_YOFF = 68;
    @Unique private static final int SORT_BTN_SIZE = 10;

    @Unique
    private int inventorioExtras$getSortBtnX() {
        int cfg = com.fix.inventoriosophisticatedfix.ModConfig.get().sortButtonOffsetX;
        return cfg >= 0 ? cfg : DEFAULT_SORT_BTN_XOFF;
    }

    @Unique
    private int inventorioExtras$getSortBtnY() {
        int cfg = com.fix.inventoriosophisticatedfix.ModConfig.get().sortButtonOffsetY;
        return cfg >= 0 ? cfg : DEFAULT_SORT_BTN_YOFF;
    }

    // ========================================================================
    // Injection: renderBg — Draw sort button on top
    // ========================================================================

    @Inject(method = "renderBg", at = @At("RETURN"), remap = true, require = 0)
    private void inventorioExtras$drawSortButton(
            GuiGraphics guiGraphics, float delta, int mouseX, int mouseY, CallbackInfo ci
    ) {
        try {
            int guiLeft = inventorioExtras$getGuiLeft();
            int guiTop = inventorioExtras$getGuiTop();

            if (!com.fix.inventoriosophisticatedfix.ModConfig.get().showSortButton) return;

            int bx = guiLeft + inventorioExtras$getSortBtnX();
            int by = guiTop + inventorioExtras$getSortBtnY();

            boolean hovered = mouseX >= bx && mouseX < bx + SORT_BTN_SIZE
                           && mouseY >= by && mouseY < by + SORT_BTN_SIZE;

            // Draw sort button texture
            ResourceLocation tex = hovered ? SORT_BUTTON_HOVER_TEXTURE : SORT_BUTTON_TEXTURE;
            guiGraphics.blit(tex, bx, by, 0, 0, SORT_BTN_SIZE, SORT_BTN_SIZE, SORT_BTN_SIZE, SORT_BTN_SIZE);

            // Tooltip on hover
            if (hovered) {
                inventorioExtras$drawTooltip(guiGraphics, mouseX, mouseY);
            }
        } catch (Exception ignored) {}
    }

    // ========================================================================
    // Tooltip Drawing
    // ========================================================================

    @Unique
    private void inventorioExtras$drawTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.gui.Font font = mc.font;
        net.minecraft.network.chat.Component text =
            net.minecraft.network.chat.Component.translatable("inventorio_sophisticated_fix.config.sort_inventory");

        int tw = font.width(text);
        int tx = mouseX + 12;
        int ty = mouseY - 12;
        guiGraphics.fill(tx - 3, ty - 3, tx + tw + 3, ty + 10 + 3, COLOR_TOOLTIP_BG);
        guiGraphics.fill(tx - 2, ty - 2, tx + tw + 2, ty + 10 + 2, 0xFF5000FF);
        guiGraphics.fill(tx - 1, ty - 1, tx + tw + 1, ty + 10 + 1, 0xFF2B0B3D);
        guiGraphics.drawString(font, text, tx, ty, 0xFFFFFF);
    }

    // ========================================================================
    // Injection: mouseClicked — Detect clicks on sort button
    // ========================================================================

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, remap = true, require = 0)
    private void inventorioExtras$onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) return;
        try {
            int guiLeft = inventorioExtras$getGuiLeft();
            int guiTop = inventorioExtras$getGuiTop();

            int bx = guiLeft + inventorioExtras$getSortBtnX();
            int by = guiTop + inventorioExtras$getSortBtnY();

            if (mouseX >= bx && mouseX < bx + SORT_BTN_SIZE
             && mouseY >= by && mouseY < by + SORT_BTN_SIZE) {
                inventorioExtras$doSort();
                cir.setReturnValue(true);
            }
        } catch (Exception ignored) {}
    }

    // ========================================================================
    // Injection: containerTick — Check R key via GLFW each tick
    // ========================================================================

    @Unique private boolean inventorioExtras$rKeyWasDown = false;

    @Inject(method = "containerTick", at = @At("HEAD"), remap = true, require = 0)
    private void inventorioExtras$checkSortKey(CallbackInfo ci) {
        try {
            long window = net.minecraft.client.Minecraft.getInstance().getWindow().getWindow();
            boolean rDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_R) == GLFW.GLFW_PRESS;
            if (rDown && !inventorioExtras$rKeyWasDown) {
                inventorioExtras$doSort();
            }
            inventorioExtras$rKeyWasDown = rDown;
        } catch (Exception ignored) {}
    }

    // ========================================================================
    // Sorting Logic — Send sort request to server
    // ========================================================================

    @Unique
    private void inventorioExtras$doSort() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            com.fix.inventoriosophisticatedfix.SortNetworkHandler.sendSortRequest();
        } catch (Exception ignored) {}
    }

    // ========================================================================
    // Reflection Helpers — same three-layer fallback as InventorioRepositionMixin
    // ========================================================================

    @Unique private static java.lang.reflect.Field _flp;
    @Unique private static java.lang.reflect.Field _ftp;
    @Unique private static boolean _rfi = false;

    @Unique private void _initRefl() {
        if (_rfi) return; _rfi = true;
        try {
            _flp = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("leftPos");
            _ftp = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("topPos");
        } catch (NoSuchFieldException e1) {
            try {
                _flp = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("f_97735_");
                _ftp = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("f_97736_");
            } catch (NoSuchFieldException e2) {
                int count = 0;
                for (java.lang.reflect.Field f : net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredFields()) {
                    if (f.getType() == int.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        if (count == 6) _flp = f;
                        if (count == 7) _ftp = f;
                        count++;
                    }
                }
            }
        }
        if (_flp != null) _flp.setAccessible(true);
        if (_ftp != null) _ftp.setAccessible(true);
    }

    @Unique private int inventorioExtras$getGuiLeft() {
        _initRefl();
        try { if (_flp != null) return _flp.getInt(this); } catch (Exception ignored) {}
        return 0;
    }

    @Unique private int inventorioExtras$getGuiTop() {
        _initRefl();
        try { if (_ftp != null) return _ftp.getInt(this); } catch (Exception ignored) {}
        return 0;
    }
}
