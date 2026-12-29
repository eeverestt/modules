package com.everest.modules.core.register;

import com.everest.modules.Modules;
import com.everest.modules.core.register.ModuleRegistry;
import com.everest.modules.core.register.SlotManager;
import com.everest.modules.data.ModuleDataLoader;
import com.everest.modules.networking.ModulePayloads;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resource.ResourceType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import com.everest.modules.core.Module;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private static final AttachmentType<List<Identifier>> ENABLED = AttachmentRegistry.<List<Identifier>>builder()
            .persistent(Identifier.CODEC.listOf())
            .copyOnDeath()
            .buildAndRegister(Modules.id("enabled_modules"));

    public static void init() {
        SlotManager.init();
        ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new ModuleDataLoader());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            reapply(handler.player);
            sync(handler.player);
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) ->
                PlayerLookup.all(server).forEach(ModuleManager::sync));

        Identifier afterCopy = Modules.id("after_attachment_copy");
        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, afterCopy);
        ServerPlayerEvents.AFTER_RESPAWN.register(afterCopy, (oldPlayer, newPlayer, alive) -> {
            if (!alive) reapply(newPlayer);
            sync(newPlayer);
        });

        ServerPlayNetworking.registerGlobalReceiver(ModulePayloads.Toggle.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (!player.isAlive() || player.isSpectator()) return;
            setEnabled(player, payload.module(), !isEnabled(player, payload.module()));
        });
    }

    private static void reapply(ServerPlayerEntity player) {
        for (Identifier id : enabled(player)) {
            Module behaviour = ModuleRegistry.get(id);
            boolean loaded = ModuleDataLoader.modules().stream().anyMatch(e -> e.id().equals(id));
            if (behaviour != null && loaded) behaviour.onUse().run(player);
        }
    }

    public static boolean isEnabled(ServerPlayerEntity player, Identifier id) {
        return enabled(player).contains(id);
    }

    public static void setEnabled(ServerPlayerEntity player, Module module, boolean value) {
        setEnabled(player, module.id(), value);
    }

    public static void setEnabled(ServerPlayerEntity player, Identifier id, boolean value) {
        Module behaviour = ModuleRegistry.get(id);
        if (behaviour == null || isEnabled(player, id) == value) return;
        if (value) {
            var entry = ModuleDataLoader.find(id);
            if (entry.isEmpty() || (entry.get().slot().isPresent() && !SlotManager.has(player, id))) return;
        }

        List<Identifier> updated = new ArrayList<>(enabled(player));
        if (value) updated.add(id);
        else updated.remove(id);
        player.setAttached(ENABLED, List.copyOf(updated));

        (value ? behaviour.onUse() : behaviour.onDisable()).run(player);
        sync(player);
    }

    static void disableMissing(ServerPlayerEntity player) {
        for (Identifier id : List.copyOf(enabled(player))) {
            boolean needsItem = ModuleDataLoader.find(id).flatMap(ModulePayloads.Entry::slot).isPresent();
            if (needsItem && !SlotManager.has(player, id)) setEnabled(player, id, false);
        }
    }

    private static List<Identifier> enabled(ServerPlayerEntity player) {
        return player.getAttachedOrElse(ENABLED, List.of());
    }

    static void sync(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player,
                new ModulePayloads.Sync(
                        ModuleDataLoader.modules(), enabled(player), SlotManager.snapshot(player)));
    }

    private ModuleManager() {}
}
