package com.everest.modules.mixin.client;

import com.everest.modules.client.binds.ModuleHotkeys;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void modules$hotkeys(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (window == client.getWindow().getHandle() && client.player != null
                && client.currentScreen == null && client.getOverlay() == null
                && ModuleHotkeys.onKey(key, scancode, action)) {
            ci.cancel();
        }
    }
}
