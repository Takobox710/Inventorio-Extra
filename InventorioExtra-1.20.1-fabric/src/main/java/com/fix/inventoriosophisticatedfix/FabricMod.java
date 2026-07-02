package com.fix.inventoriosophisticatedfix;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

public class FabricMod implements ModInitializer {
    public static final String MOD_ID = "inventorio_sophisticated_fix";
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ModConfig.load();
        SortNetworkHandler.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> ForgeTickHandler.onServerTick(server));
        LOGGER.info("[InventorioFix] Mod loaded successfully");
    }
}
