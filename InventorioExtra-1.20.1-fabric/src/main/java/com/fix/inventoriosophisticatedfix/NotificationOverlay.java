package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * HUD notification overlay for Fabric.
 * Registered via HudRenderCallback.EVENT in FabricClientMod.
 */
public class NotificationOverlay {

    private static String message = "";
    private static int ticksRemaining = 0;
    private static int color = 0xFFFFFF;
    private static final int DEFAULT_DURATION = 80; // ~4 seconds

    public static void show(String msg) {
        show(msg, 0xFFFFFF);
    }

    public static void show(String msg, int textColor) {
        show(msg, textColor, DEFAULT_DURATION);
    }

    public static void show(String msg, int textColor, int duration) {
        message = msg;
        color = textColor;
        ticksRemaining = duration;
    }

    /**
     * Tick counter — called from FabricClientMod via ClientTickEvents.
     * Must be called once per GAME tick (20/s), NOT per render frame.
     */
    public static void tick() {
        if (ticksRemaining > 0) ticksRemaining--;
    }

    /**
     * Called from FabricClientMod via HudRenderCallback.EVENT (every frame).
     */
    public static void onRenderGui(GuiGraphics gui) {
        if (ticksRemaining <= 0 || message.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Fade out in the last 20 ticks
        int alpha = ticksRemaining > 20 ? 255 : (int) (255.0f * ticksRemaining / 20.0f);

        int textWidth = mc.font.width(message);
        int x = (screenWidth - textWidth) / 2;
        int y = screenHeight - 75;

        int textColor = color | ((alpha & 0xFF) << 24);
        gui.drawString(mc.font, message, x, y, textColor);
    }
}
