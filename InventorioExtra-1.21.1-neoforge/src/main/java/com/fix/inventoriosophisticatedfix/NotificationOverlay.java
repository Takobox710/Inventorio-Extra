package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@OnlyIn(Dist.CLIENT)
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

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (ticksRemaining > 0) ticksRemaining--;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (ticksRemaining <= 0 || message.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        GuiGraphics gui = event.getGuiGraphics();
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
