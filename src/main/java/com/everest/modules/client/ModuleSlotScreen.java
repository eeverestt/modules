package com.everest.modules.client;

import com.everest.modules.Modules;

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
import java.util.List;
import net.minecraft.util.Identifier;

public final class ModuleSlotScreen {
    private static final Identifier BACKGROUND = Modules.id("module_slots");
    private static final int SIZE = 18;
    private static final int PADDING = 4;
    private static final int COLUMNS = 9;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen) || client.player == null
                    || client.player.isCreative()) return;

            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) ->
                    render(s, context, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> {
                if (!overPanel(s, mouseX, mouseY)) return true;
                ModuleSlotType type = slotAt(s, mouseX, mouseY);
                if (type != null) ClientPlayNetworking.send(new ModulePayloads.Remove(type.id()));
                return false;
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, mouseX, mouseY, button) ->
                    !overPanel(s, mouseX, mouseY));
        });
    }

    private static List<ModuleSlotType> filled() {
        return ModuleSlotRegistry.all().stream()
                .filter(type -> !ModuleBar.installed(type.id()).isEmpty())
                .toList();
    }

    private static int left(Screen screen) {
        return ((HandledScreenAccessor) screen).modules$getX();
    }

    private static int panelWidth(int count) {
        return Math.min(count, COLUMNS) * SIZE + PADDING * 2;
    }

    private static int panelHeight(int count) {
        return ((count + COLUMNS - 1) / COLUMNS) * SIZE + PADDING * 2;
    }

    private static int top(Screen screen, int count) {
        return ((HandledScreenAccessor) screen).modules$getY() - panelHeight(count) - 2;
    }

    private static boolean overPanel(Screen screen, double mouseX, double mouseY) {
        int count = filled().size();
        if (count == 0) return false;
        int x = left(screen), y = top(screen, count);
        return mouseX >= x && mouseX < x + panelWidth(count)
                && mouseY >= y && mouseY < y + panelHeight(count);
    }

    private static ModuleSlotType slotAt(Screen screen, double mouseX, double mouseY) {
        List<ModuleSlotType> slots = filled();
        for (int i = 0; i < slots.size(); i++) {
            int x = left(screen) + PADDING + (i % COLUMNS) * SIZE;
            int y = top(screen, slots.size()) + PADDING + (i / COLUMNS) * SIZE;
            if (mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE) return slots.get(i);
        }
        return null;
    }

    private static void render(Screen screen, DrawContext context, int mouseX, int mouseY) {
        List<ModuleSlotType> slots = filled();
        if (slots.isEmpty()) return;

        var textRenderer = MinecraftClient.getInstance().textRenderer;
        int top = top(screen, slots.size());
        context.drawGuiTexture(BACKGROUND, left(screen), top, panelWidth(slots.size()), panelHeight(slots.size()));

        ModuleSlotType hovered = slotAt(screen, mouseX, mouseY);
        for (int i = 0; i < slots.size(); i++) {
            int x = left(screen) + PADDING + (i % COLUMNS) * SIZE;
            int y = top + PADDING + (i / COLUMNS) * SIZE;
            if (slots.get(i).equals(hovered)) context.fill(x, y, x + SIZE, y + SIZE, 0x80FFFFFF);
            ItemStack stack = ModuleBar.installed(slots.get(i).id());
            context.drawItem(stack, x + 1, y + 1);
            context.drawItemInSlot(textRenderer, stack, x + 1, y + 1);
        }

        if (hovered != null) {
            context.drawItemTooltip(textRenderer, ModuleBar.installed(hovered.id()), mouseX, mouseY);
        }
    }

    private ModuleSlotScreen() {}
}
