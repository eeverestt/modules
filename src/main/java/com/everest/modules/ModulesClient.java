package com.everest.modules;

import com.everest.modules.client.ui.ModuleBar;
import com.everest.modules.client.ui.ModuleSlotScreen;
import com.everest.modules.event.KeyInputHandler;
import com.everest.modules.networking.ModulePayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class ModulesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyInputHandler.init();
        ModuleSlotScreen.init();
        ClientPlayNetworking.registerGlobalReceiver(ModulePayloads.Sync.ID,
                (payload, context) -> ModuleBar.sync(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ModuleBar.reset());
        HudRenderCallback.EVENT.register((context, tickCounter) -> ModuleBar.render(context));
    }
}
