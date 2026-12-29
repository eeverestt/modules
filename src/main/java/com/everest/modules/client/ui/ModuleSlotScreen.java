package com.everest.modules.client.ui;

import com.everest.modules.Modules;
import com.everest.modules.core.ModuleSlotType;
import com.everest.modules.core.item.ModuleAssociated;
import com.everest.modules.core.register.ModuleSlotRegistry;
import com.everest.modules.mixin.acess.client.HandledScreenAccessor;
import com.everest.modules.networking.ModulePayloads;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.List;

public final class ModuleSlotScreen {
    private static final Identifier HEXAGON = Modules.id("textures/ui/module.png");
    private static final Identifier SELECTED_HEXAGON = Modules.id("textures/ui/selected_module.png");
    private static final int SIZE = 26;
    private static final int ICON_SIZE = 14;
    private static final int PADDING = 0;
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

        ModuleSlotType hovered = slotAt(screen, mouseX, mouseY);
        for (int i = 0; i < slots.size(); i++) {
            int x = left(screen) + PADDING + (i % COLUMNS) * SIZE;
            int y = top + PADDING + (i / COLUMNS) * SIZE;

            Identifier hexagon = slots.get(i).equals(hovered) ? SELECTED_HEXAGON : HEXAGON;
            RenderSystem.enableBlend();
            context.drawTexture(hexagon, x, y, SIZE, SIZE, 0f, 0f, SIZE, SIZE, SIZE, SIZE);
            RenderSystem.disableBlend();

            ItemStack stack = ModuleBar.installed(slots.get(i).id());
            if (!(stack.getItem() instanceof ModuleAssociated a)) continue;

            Identifier icon = ModuleBar.icon(a.getModule().id());
            if (icon != null) {
                RenderSystem.enableBlend();
                int inset = (SIZE - ICON_SIZE) / 2;
                context.drawTexture(icon, x + inset, y + inset, ICON_SIZE, ICON_SIZE,
                        0f, 0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
                RenderSystem.disableBlend();
            }
        }

        if (hovered != null) {
            context.drawItemTooltip(textRenderer, ModuleBar.installed(hovered.id()), mouseX, mouseY);
        }
    }

    private ModuleSlotScreen() {}
}