package com.fix.inventoriosophisticatedfix;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FabricMod implements ModInitializer {
    public static final String MOD_ID = "inventorio_sophisticated_fix";
    private static final Logger LOGGER = LoggerFactory.getLogger("InventorioFix");

    @Override
    public void onInitialize() {
        ModConfig.load();
        SortNetworkHandler.register();
        LOGGER.info("[InventorioFix] Config loaded");

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ForgeTickHandler.onServerTick(server);
        });
        LOGGER.info("[InventorioFix] ForgeTickHandler registered via ServerTickEvents");

        LOGGER.info("[InventorioFix] Mod loaded successfully");
    }
}
