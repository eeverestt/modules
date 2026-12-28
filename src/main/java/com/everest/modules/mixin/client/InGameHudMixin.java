package com.everest.modules.mixin.client;

import com.everest.modules.client.ui.ModuleBar;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = {"renderMainHud", "renderExperienceLevel"}, at = @At("HEAD"))
    private void insidious$slideStart(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        context.getMatrices().push();
        context.getMatrices().translate(0, ModuleBar.hotbarOffset(), 0);
    }

    @Inject(method = {"renderMainHud", "renderExperienceLevel"}, at = @At("RETURN"))
    private void insidious$slideEnd(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}
