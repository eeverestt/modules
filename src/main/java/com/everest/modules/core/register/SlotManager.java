package com.everest.modules.core.register;

import com.everest.modules.Modules;
import com.everest.modules.core.item.ModuleAssociated;
import com.everest.modules.data.ModuleDataLoader;
import com.everest.modules.networking.ModulePayloads;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.GameRules;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SlotManager {
    private static final AttachmentType<Map<Identifier, ItemStack>> SLOTS =
            AttachmentRegistry.<Map<Identifier, ItemStack>>builder()
                    .persistent(Codec.unboundedMap(Identifier.CODEC, ItemStack.CODEC))
                    .copyOnDeath()
                    .buildAndRegister(Modules.id("module_slots"));

    public static void init() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            Item item = stack.getItem();
            if (player.isSpectator() || !(item instanceof ModuleAssociated associated)) {
                return TypedActionResult.pass(stack);
            }
            if (player.getItemCooldownManager().isCoolingDown(item)) return TypedActionResult.fail(stack);
            player.getItemCooldownManager().set(item, 10);
            if (player instanceof ServerPlayerEntity server) {
                int handSlot = hand == Hand.MAIN_HAND ? 36 + server.getInventory().selectedSlot : 45;
                if (server.isSneaking() && install(server, server.playerScreenHandler.getSlot(handSlot))) {
                    ItemStack returned = server.getStackInHand(hand);
                    if (!returned.isEmpty()) server.getItemCooldownManager().set(returned.getItem(), 10);
                } else {
                    Identifier id = associated.getModule().id();
                    ModuleManager.setEnabled(server, id, !ModuleManager.isEnabled(server, id));
                }
            }
            return TypedActionResult.success(stack);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isAlive()) ModuleManager.disableMissing(player);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player
                    && !player.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) {
                dropAll(player);
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(ModulePayloads.Remove.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (player.isAlive() && !player.isSpectator()) remove(player, payload.slot());
        });
    }

    public static ItemStack getStack(ServerPlayerEntity player, Identifier slot) {
        return installed(player).getOrDefault(slot, ItemStack.EMPTY).copy();
    }

    public static List<ModulePayloads.Installed> snapshot(ServerPlayerEntity player) {
        return installed(player).entrySet().stream()
                .map(e -> new ModulePayloads.Installed(e.getKey(), e.getValue().copy())).toList();
    }

    public static boolean has(ServerPlayerEntity player, Identifier module) {
        if (installed(player).values().stream().anyMatch(s -> matches(s, module))) return true;
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (matches(player.getInventory().getStack(i), module)) return true;
        }
        return matches(player.currentScreenHandler.getCursorStack(), module);
    }

    public static boolean install(ServerPlayerEntity player, Slot source) {
        ItemStack stack = source.getStack();
        if (!(stack.getItem() instanceof ModuleAssociated associated) || !source.canTakeItems(player)) return false;

        Identifier module = associated.getModule().id();
        Identifier slot = ModuleDataLoader.find(module).flatMap(ModulePayloads.Entry::slot).orElse(null);
        if (slot == null) return false;

        Map<Identifier, ItemStack> map = new HashMap<>(installed(player));
        ItemStack old = map.getOrDefault(slot, ItemStack.EMPTY).copy();
        map.put(slot, source.takeStack(1));
        player.setAttached(SLOTS, Map.copyOf(map));

        if (!old.isEmpty()) {
            Identifier oldModule = ((ModuleAssociated) old.getItem()).getModule().id();
            if (!oldModule.equals(module)) ModuleManager.setEnabled(player, oldModule, false);
            if (!source.hasStack() && source.canInsert(old)) source.setStack(old);
            else player.getInventory().offerOrDrop(old);
        }
        ModuleManager.sync(player);
        return true;
    }

    public static void remove(ServerPlayerEntity player, Identifier slot) {
        Map<Identifier, ItemStack> map = new HashMap<>(installed(player));
        ItemStack old = map.remove(slot);
        if (old == null) return;
        player.setAttached(SLOTS, Map.copyOf(map));
        if (old.getItem() instanceof ModuleAssociated associated) {
            ModuleManager.setEnabled(player, associated.getModule().id(), false);
        }
        player.getInventory().offerOrDrop(old.copy());
        ModuleManager.sync(player);
    }

    private static void dropAll(ServerPlayerEntity player) {
        Map<Identifier, ItemStack> map = new HashMap<>(installed(player));
        Map<Identifier, ItemStack> retained = new HashMap<>();

        for (var entry : map.entrySet()) {
            ItemStack stack = entry.getValue();

            if (stack.getItem() instanceof ModuleAssociated associated) {
                if (!associated.drops()) {
                    retained.put(entry.getKey(), stack);
                    continue;
                }

                ModuleManager.setEnabled(player, associated.getModule().id(), false);
            }

            if (!EnchantmentHelper.hasAnyEnchantmentsWith(stack, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) {
                player.dropItem(stack.copy(), true, false);
            }
        }
        player.setAttached(SLOTS, retained);
    }

    private static boolean matches(ItemStack stack, Identifier module) {
        return stack.getItem() instanceof ModuleAssociated a && a.getModule().id().equals(module);
    }

    private static Map<Identifier, ItemStack> installed(ServerPlayerEntity player) {
        return player.getAttachedOrElse(SLOTS, Map.of());
    }

    private SlotManager() {}
}
