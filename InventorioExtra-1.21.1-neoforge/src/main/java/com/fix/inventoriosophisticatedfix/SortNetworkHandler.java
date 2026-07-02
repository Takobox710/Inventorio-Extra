package com.fix.inventoriosophisticatedfix;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.List;

public class SortNetworkHandler {

    public static final CustomPacketPayload.Type<SortPayload> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("inventorio_sophisticated_fix", "sort"));

    public static final StreamCodec<FriendlyByteBuf, SortPayload> CODEC =
        StreamCodec.unit(new SortPayload());

    public record SortPayload() implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(TYPE, CODEC, (payload, context) -> {
            context.enqueueWork(() -> handleSortOnServer(context));
        });
    }

    private static void handleSortOnServer(IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        if (player == null) return;

        SortingHandler.sortMainInventory(player);
        sortDeepPocketsOnServer(player);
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
            mc.getConnection().send(new SortPayload());
        }
    }
}
