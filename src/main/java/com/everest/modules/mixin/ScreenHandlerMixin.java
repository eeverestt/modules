package com.everest.modules.mixin;

import com.everest.modules.core.item.ModuleAssociated;
import com.everest.modules.core.register.SlotManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
public class ScreenHandlerMixin {
    @Inject(method = "onSlotClick", at = @At("HEAD"), cancellable = true)
    private void modules$shiftInstall(int index, int button, SlotActionType action, PlayerEntity player, CallbackInfo ci) {
        ScreenHandler handler = (ScreenHandler) (Object) this;
        if (action != SlotActionType.QUICK_MOVE || !(handler instanceof PlayerScreenHandler)
                || player.isCreative() || player.isSpectator()
                || index < 0 || index >= handler.slots.size()) return;

        Slot slot = handler.getSlot(index);
        if (slot.inventory != player.getInventory()
                || !(slot.getStack().getItem() instanceof ModuleAssociated)) return;

        if (!(player instanceof ServerPlayerEntity server) || SlotManager.install(server, slot)) ci.cancel();
    }
}
