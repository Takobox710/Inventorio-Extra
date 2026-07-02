package com.fix.inventoriosophisticatedfix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.network.NetworkEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server-side sort message. Performs sorting on the server so changes sync properly.
 */
public class SortInventoryMessage {

    public SortInventoryMessage() {}

    public static void encode(SortInventoryMessage msg, FriendlyByteBuf buf) {}

    public static SortInventoryMessage decode(FriendlyByteBuf buf) {
        return new SortInventoryMessage();
    }

    public static void handle(SortInventoryMessage msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            // Sort vanilla main inventory (slots 9-35) on server
            SortingHandler.sortMainInventory(player);

            // Sort Deep Pockets slots on server
            sortDeepPocketsOnServer(player);
        });
        ctx.get().setPacketHandled(true);
    }

    private static void sortDeepPocketsOnServer(ServerPlayer player) {
        try {
            // Get InventorioScreenHandler from player's current screen handler
            AbstractContainerMenu menu = player.containerMenu;
            if (menu == null) return;

            // Check if it's an InventorioScreenHandler
            Class<?> handlerClass = Class.forName("de.rubixdev.inventorio.player.InventorioScreenHandler");
            if (!handlerClass.isInstance(menu)) return;

            // Get available deep pockets range
            Method getRange = handlerClass.getMethod("getAvailableDeepPocketsRange");
            Object range = getRange.invoke(menu);
            if (range == null) return;

            Method isEmpty = range.getClass().getMethod("isEmpty");
            if ((boolean) isEmpty.invoke(range)) return;

            Method getFirst = range.getClass().getMethod("getFirst");
            Method getLast = range.getClass().getMethod("getLast");
            int first = (int) getFirst.invoke(range);
            int last = (int) getLast.invoke(range);

            // Collect deep pocket slots
            List<Slot> deepPocketSlots = new ArrayList<>();
            for (int i = first; i <= last; i++) {
                deepPocketSlots.add(menu.getSlot(i));
            }

            // Sort them
            SortingHandler.sortDeepPockets(deepPocketSlots, deepPocketSlots.size());
        } catch (Exception e) {
            // Deep pockets not available or sort failed — silent
        }
    }
}
