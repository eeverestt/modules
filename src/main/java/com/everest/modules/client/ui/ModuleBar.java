package com.everest.modules.client.ui;

import com.everest.modules.Modules;
import com.everest.modules.client.binds.ModuleHotkeys;
import com.everest.modules.core.item.ModuleAssociated;
import com.everest.modules.networking.ModulePayloads;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModuleBar {
    private static final Identifier HEXAGON = Modules.id("textures/ui/module.png");
    private static final Identifier SELECTED_HEXAGON = Modules.id("textures/ui/selected_module.png");

    private static final int HEX_SIZE = 26;
    private static final int ICON_SIZE = 14;
    private static final int GAP = 2;
    private static final int VISIBLE = 9;
    private static final float ANIMATION_MS = 350f;
    private static final float HIDE_DISTANCE = 80f;

    private static List<ModulePayloads.Entry> modules = List.of();
    private static Set<Identifier> enabled = Set.of();
    private static boolean open;
    private static int selected;
    private static double scrollAmount;
    private static float progress;
    private static long lastFrame;
    private static final Map<Identifier, Long> lastUse = new HashMap<>();
    private static Map<Identifier, ItemStack> installed = Map.of();

    public static boolean isOpen() { return open; }

    public static void toggleOpen() {
        open = !open;
        ModuleHotkeys.cancelBinding();
        scrollAmount = 0;
    }

    public static void sync(ModulePayloads.Sync payload) {
        Map<Identifier, ItemStack> stacks = new HashMap<>();
        payload.slots().forEach(i -> stacks.put(i.slot(), i.stack()));
        installed = stacks;

        modules = payload.modules().stream().filter(m -> m.slot().map(slot -> {
            ItemStack stack = stacks.get(slot);
            return stack != null && stack.getItem() instanceof ModuleAssociated a
                    && a.getModule().id().equals(m.id());
        }).orElse(true)).toList();
        enabled = Set.copyOf(payload.enabled());
        selected = MathHelper.clamp(selected, 0, Math.max(0, modules.size() - 1));
        //System.out.println("module bar sync " + payload.slots());
    }

    public static ItemStack installed(Identifier slot) {
        return installed.getOrDefault(slot, ItemStack.EMPTY);
    }

    public static void reset() {
        modules = List.of();
        enabled = Set.of();
        installed = Map.of();
        open = false;
        selected = 0;
        progress = 0;
        scrollAmount = 0;
        lastUse.clear();
        ModuleHotkeys.cancelBinding();
        //new Throwable("module bar reset").printStackTrace();
    }

    public static void scroll(double amount) {
        if (modules.isEmpty()) return;
        ModuleHotkeys.cancelBinding();
        scrollAmount += amount;
        int steps = (int) scrollAmount;
        scrollAmount -= steps;
        selected = Math.floorMod(selected - steps, modules.size());
    }

    public static void useSelected() {
        if (progress < 0.75f || modules.isEmpty() || ModuleHotkeys.binding() != null) return;
        use(modules.get(selected).id());
    }

    public static void use(Identifier id) {
        long now = Util.getMeasuringTimeMs();
        if (modules.stream().noneMatch(m -> m.id().equals(id)) || now - lastUse.getOrDefault(id, 0L) < 500) return;
        lastUse.put(id, now);
        ClientPlayNetworking.send(new ModulePayloads.Toggle(id));
        MinecraftClient.getInstance().player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 0.2F);
    }

    public static void toggleBinding() {
        if (ModuleHotkeys.binding() != null) ModuleHotkeys.cancelBinding();
        else if (progress >= 0.75f && !modules.isEmpty()) ModuleHotkeys.startBinding(modules.get(selected).id());
    }

    public static float hotbarOffset() {
        return smooth(progress * 2f) * HIDE_DISTANCE;
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static void animate() {
        long now = Util.getMeasuringTimeMs();
        float delta = Math.min(now - lastFrame, 50L) / ANIMATION_MS;
        lastFrame = now;
        progress = MathHelper.clamp(progress + (open ? delta : -delta), 0f, 1f);
    }

    public static void render(DrawContext context) {
        animate();
        MinecraftClient client = MinecraftClient.getInstance();
        float visible = smooth(progress * 2f - 1f);
        if (visible <= 0f || client.options.hudHidden) return;

        int centerX = context.getScaledWindowWidth() / 2;
        int screenHeight = context.getScaledWindowHeight();

        context.getMatrices().push();
        context.getMatrices().translate(0, (1f - visible) * HIDE_DISTANCE, 3000);

        if (modules.isEmpty()) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.translatable("hud.modules.no_modules"), centerX, screenHeight - 20, 0xAAAAAA);
        } else {
            int count = Math.min(VISIBLE, modules.size());
            int first = MathHelper.clamp(selected - count / 2, 0, modules.size() - count);
            int left = centerX - (count * (HEX_SIZE + GAP) - GAP) / 2;
            int y = screenHeight - HEX_SIZE - 6;

            for (int i = 0; i < count; i++) {
                int index = first + i;
                ModulePayloads.Entry module = modules.get(index);
                drawSlot(context, module, left + i * (HEX_SIZE + GAP), y, index == selected, enabled.contains(module.id()));
            }

            ModulePayloads.Entry current = modules.get(selected);
            if (ModuleHotkeys.binding() != null) {
                context.drawCenteredTextWithShadow(client.textRenderer,
                        Text.translatable("hud.modules.press_key"), centerX, y - 16, 0xFFFF55);
                context.drawCenteredTextWithShadow(client.textRenderer,
                        Text.translatable("hud.modules.press_key_hint"), centerX, y - 27, 0xAAAAAA);
            } else {
                var title = Text.translatable(current.nameKey());
                Text key = ModuleHotkeys.keyText(current.id());
                if (key != null) title.append(" [").append(key).append("]");
                context.drawCenteredTextWithShadow(client.textRenderer, title, centerX, y - 16,
                        enabled.contains(current.id()) ? 0x55FF55 : 0xFFFFFF);
            }
        }
        context.getMatrices().pop();
    }

    public static Identifier icon(Identifier id) {
        return modules.stream().filter(m -> m.id().equals(id))
                .map(ModulePayloads.Entry::texture)
                .findFirst().orElse(null);
    }

    private static void drawSlot(DrawContext context, ModulePayloads.Entry module, int x, int y, boolean isSelected, boolean isEnabled) {
        context.getMatrices().push();
        if (isSelected) {
            context.getMatrices().translate(x + HEX_SIZE / 2f, y + HEX_SIZE / 2f - 3, 0);
            //context.getMatrices().scale(1.2f, 1.2f, 1f);
            context.getMatrices().translate(-(x + HEX_SIZE / 2f), -(y + HEX_SIZE / 2f), 0);
        }

        RenderSystem.enableBlend();
        float brightness = isSelected ? 1f : 0.7f;
        if (isEnabled) context.setShaderColor(0.4f * brightness, brightness, 0.4f * brightness, 1f);
        else context.setShaderColor(brightness, brightness, brightness, 1f);
        drawFull(context, isSelected ? SELECTED_HEXAGON : HEXAGON, x, y, HEX_SIZE);

        context.setShaderColor(1f, 1f, 1f, 1f);
        int inset = (HEX_SIZE - ICON_SIZE) / 2;
        drawFull(context, module.texture(), x + inset, y + inset, ICON_SIZE);
        RenderSystem.disableBlend();
        context.getMatrices().pop();
    }

    private static void drawFull(DrawContext context, Identifier texture, int x, int y, int size) {
        context.drawTexture(texture, x, y, size, size, 0f, 0f, size, size, size, size);
    }

    private ModuleBar() {}
}
