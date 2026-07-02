package com.fix.inventoriosophisticatedfix;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(InventorioSophisticatedFix.MOD_ID)
public class InventorioSophisticatedFix {
    public static final String MOD_ID = "inventorio_sophisticated_fix";
    private static final Logger LOGGER = LogUtils.getLogger();

    public InventorioSophisticatedFix(ModContainer modContainer) {
        // Register config
        modContainer.registerConfig(ModConfig.Type.SERVER, com.fix.inventoriosophisticatedfix.ModConfig.SERVER_SPEC);

        // Register networking for inventory sorting
        modContainer.getEventBus().addListener(SortNetworkHandler::registerPayloads);

        // Register the tick handler on the NeoForge event bus
        NeoForge.EVENT_BUS.register(ForgeTickHandler.class);
        LOGGER.info("[InventorioFix] ForgeTickHandler registered on EVENT_BUS");

        // Client-only registrations
        if (FMLEnvironment.dist == Dist.CLIENT) {
            // Register config screen
            modContainer.registerExtensionPoint(
                    IConfigScreenFactory.class,
                    (IConfigScreenFactory) (container, screen) -> new MainMenuScreen(screen)
            );

            // Register keybindings (mod event bus — method reference)
            modContainer.getEventBus().addListener(KeyBindings::register);
            // Register keypress handler (NeoForge event bus)
            NeoForge.EVENT_BUS.register(KeyBindings.class);
            // Register HUD notification overlay (NeoForge event bus)
            NeoForge.EVENT_BUS.register(NotificationOverlay.class);
        }

        LOGGER.info("[InventorioFix] Mod loaded successfully");
    }
}
