package com.fix.inventoriosophisticatedfix;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

public class SortNetworkHandler {

    public static final ResourceLocation SORT_PACKET =
        new ResourceLocation("inventorio_sophisticated_fix", "sort");

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SORT_PACKET, (server, player, handler, buf, responseSender) -> {
            server.execute(() -> {
                SortingHandler.sortMainInventory(player);
                sortDeepPocketsOnServer(player);
            });
        });
    }

    private static void sortDeepPocketsOnServer(ServerPlayer player) {
        try {
            AbstractContainerMenu menu = player.containerMenu;
            if (menu == null) return;

            Class<?> handlerClass = Class.forName("de.rubixdev.inventorio.player.InventorioScreenHandler");
            if (!handlerClass.isInstance(menu)) return;

            java.lang.reflect.Method getRange = handlerClass.getMethod("getAvailableDeepPocketsRange");
            Object range = getRange.invoke(menu);
            if (range == null) return;

            java.lang.reflect.Method isEmpty = range.getClass().getMethod("isEmpty");
            if ((boolean) isEmpty.invoke(range)) return;

            java.lang.reflect.Method getFirst = range.getClass().getMethod("getFirst");
            java.lang.reflect.Method getLast = range.getClass().getMethod("getLast");
            int first = (int) getFirst.invoke(range);
            int last = (int) getLast.invoke(range);

            List<Slot> deepPocketSlots = new ArrayList<>();
            for (int i = first; i <= last; i++) {
                deepPocketSlots.add(menu.getSlot(i));
            }
            SortingHandler.sortDeepPockets(deepPocketSlots, deepPocketSlots.size());
        } catch (Exception ignored) {}
    }

    public static void sendSortRequest() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.getConnection() != null) {
            net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            net.minecraft.network.FriendlyByteBuf buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(SORT_PACKET, buf);
        }
    }
}
