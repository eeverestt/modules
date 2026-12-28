package com.everest.modules.mixin.client;

import com.everest.modules.client.ui.ModuleBar;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void modules$blockItemUse(CallbackInfo ci) {
        if (ModuleBar.isOpen()) ci.cancel();
    }

    @ModifyVariable(method = "handleBlockBreaking", at = @At("HEAD"), argsOnly = true)
    private boolean modules$blockBreaking(boolean breaking) {
        return breaking && !ModuleBar.isOpen();
    }
}
