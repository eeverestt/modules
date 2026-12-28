package com.everest.modules.client;

import com.everest.modules.builtins.ModuleSlots;
import com.everest.modules.core.ModuleSlotType;
import com.everest.modules.core.register.ModuleSlotRegistry;
import com.everest.modules.mixin.acess.client.HandledScreenAccessor;
import com.everest.modules.networking.ModulePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class ModuleSlotScreen {
    private static final int SIZE = 18;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen) || client.player == null
                    || client.player.isCreative()) return;

            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) ->
                    render(s, context, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> {
                ModuleSlotType type = slotAt(s, mouseX, mouseY);
                if (type == null) return true;
                if (!ModuleBar.installed(type.id()).isEmpty()) {
                    ClientPlayNetworking.send(new ModulePayloads.Remove(type.id()));
                }
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, mouseX, mouseY, button) ->
                    slotAt(s, mouseX, mouseY) == null);
        });
    }

    private static int slotX(Screen screen, int index) {
        return ((HandledScreenAccessor) screen).modules$getX() + (index % 9) * SIZE;
    }

    private static int slotY(Screen screen, int index) {
        return ((HandledScreenAccessor) screen).modules$getY() - (index / 9 + 1) * SIZE - 2;
    }

    private static ModuleSlotType slotAt(Screen screen, double mouseX, double mouseY) {
        int i = 0;
        for (ModuleSlotType type : ModuleSlotRegistry.all()) {
            int x = slotX(screen, i), y = slotY(screen, i++);
            if (mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE) return type;
        }
        return null;
    }

    private static void render(Screen screen, DrawContext context, int mouseX, int mouseY) {
        var textRenderer = MinecraftClient.getInstance().textRenderer;
        int i = 0;
        for (ModuleSlotType type : ModuleSlotRegistry.all()) {
            int x = slotX(screen, i), y = slotY(screen, i++);
            context.fill(x, y, x + SIZE, y + SIZE, 0xFF373737);
            context.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0xFF8B8B8B);
            ItemStack stack = ModuleBar.installed(type.id());
            context.drawItem(stack, x + 1, y + 1);
            context.drawItemInSlot(textRenderer, stack, x + 1, y + 1);
        }

        ModuleSlotType hovered = slotAt(screen, mouseX, mouseY);
        if (hovered == null) return;
        ItemStack stack = ModuleBar.installed(hovered.id());
        if (stack.isEmpty()) {
            context.drawTooltip(textRenderer, Text.translatable(hovered.translationKey()), mouseX, mouseY);
        } else {
            context.drawItemTooltip(textRenderer, stack, mouseX, mouseY);
        }
    }

    private ModuleSlotScreen() {}
}
