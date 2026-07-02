package com.fix.inventoriosophisticatedfix;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class FabricClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(KeyBindings.addToolToWhitelistKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.addBlockToWhitelistKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.openToolWhitelistScreenKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.openBlockWhitelistScreenKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.toggleMasterSwitchKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.openConfigScreenKey);
        KeyBindingHelper.registerKeyBinding(KeyBindings.sortInventoryKey);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeyBindings.onClientTick();
            NotificationOverlay.tick();
        });
        HudRenderCallback.EVENT.register((gui, tickDelta) -> NotificationOverlay.onRenderGui(gui));
    }
}
