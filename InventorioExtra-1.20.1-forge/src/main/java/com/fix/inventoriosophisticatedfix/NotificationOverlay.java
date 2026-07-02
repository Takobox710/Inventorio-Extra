package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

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
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ticksRemaining > 0) ticksRemaining--;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (ticksRemaining <= 0 || message.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        GuiGraphics gui = event.getGuiGraphics();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Fade out in the last 20 ticks
        int alpha = ticksRemaining > 20 ? 255 : (int) (255.0f * ticksRemaining / 20.0f);

        // Position: lower area of screen (above hotbar)
        int textWidth = mc.font.width(message);
        int x = (screenWidth - textWidth) / 2;
        int y = screenHeight - 75;

        // Text with alpha fade
        int textColor = color | ((alpha & 0xFF) << 24);
        gui.drawString(mc.font, message, x, y, textColor);
    }
}
