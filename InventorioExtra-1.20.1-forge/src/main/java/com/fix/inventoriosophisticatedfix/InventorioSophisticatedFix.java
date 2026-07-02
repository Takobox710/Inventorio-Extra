package com.fix.inventoriosophisticatedfix;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(InventorioSophisticatedFix.MOD_ID)
public class InventorioSophisticatedFix {
    public static final String MOD_ID = "inventorio_sophisticated_fix";
    private static final Logger LOGGER = LogUtils.getLogger();

    public InventorioSophisticatedFix() {
        // Register config
        ModConfig.register();

        // Register network handler for inventory sorting
        SortNetworkHandler.register();

        // MANUALLY register the tick handler on the FORGE event bus
        MinecraftForge.EVENT_BUS.register(ForgeTickHandler.class);
        LOGGER.info("[InventorioFix] ForgeTickHandler registered on EVENT_BUS");

        // Register config screen (client only)
        if (FMLEnvironment.dist.isClient()) {
            ModLoadingContext.get().registerExtensionPoint(
                    net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                            (mc, screen) -> new MainMenuScreen(screen)
                    )
            );

            // Register keybindings (mod event bus — method reference, NOT class registration)
            net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus()
                    .addListener(KeyBindings::register);
            // Register keypress handler (Forge event bus)
            MinecraftForge.EVENT_BUS.register(KeyBindings.class);
            // Register HUD notification overlay (Forge event bus)
            MinecraftForge.EVENT_BUS.register(NotificationOverlay.class);
        }

        LOGGER.info("[InventorioFix] Mod loaded successfully");
    }
}
