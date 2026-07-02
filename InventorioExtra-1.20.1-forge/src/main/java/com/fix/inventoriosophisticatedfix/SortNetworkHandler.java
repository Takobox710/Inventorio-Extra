package com.fix.inventoriosophisticatedfix;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Network handler for inventory sort packets.
 * Client sends sort request → Server performs sort → Server syncs back to client.
 */
public class SortNetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("inventorio_sophisticated_fix", "sort"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(0, SortInventoryMessage.class,
            SortInventoryMessage::encode,
            SortInventoryMessage::decode,
            SortInventoryMessage::handle);
    }

    /** Send a sort request from client to server */
    public static void sendSortRequest() {
        CHANNEL.sendToServer(new SortInventoryMessage());
    }
}
