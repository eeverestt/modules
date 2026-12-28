package com.everest.modules.networking;

import com.everest.modules.Modules;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;

public final class ModulePayloads {
    public record Entry(Identifier id, String nameKey, Identifier texture, Optional<Identifier> slot) {
        public static final PacketCodec<ByteBuf, Entry> CODEC = PacketCodec.tuple(
                Identifier.PACKET_CODEC, Entry::id,
                PacketCodecs.STRING, Entry::nameKey,
                Identifier.PACKET_CODEC, Entry::texture,
                PacketCodecs.optional(Identifier.PACKET_CODEC), Entry::slot,
                Entry::new);
    }

    public record Installed(Identifier slot, ItemStack stack) {
        public static final PacketCodec<RegistryByteBuf, Installed> CODEC = PacketCodec.tuple(
                Identifier.PACKET_CODEC, Installed::slot,
                ItemStack.PACKET_CODEC, Installed::stack,
                Installed::new);
    }

    public record Remove(Identifier slot) implements CustomPayload {
        public static final CustomPayload.Id<Remove> ID = new CustomPayload.Id<>(Modules.id("remove"));
        public static final PacketCodec<ByteBuf, Remove> CODEC =
                Identifier.PACKET_CODEC.xmap(Remove::new, Remove::slot);

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Sync(List<Entry> modules, List<Identifier> enabled,
                       List<Installed> slots) implements CustomPayload {
        public static final CustomPayload.Id<Sync> ID = new CustomPayload.Id<>(Modules.id("sync"));
        public static final PacketCodec<RegistryByteBuf, Sync> CODEC = PacketCodec.tuple(
                Entry.CODEC.collect(PacketCodecs.toList()), Sync::modules,
                Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), Sync::enabled,
                Installed.CODEC.collect(PacketCodecs.toList()), Sync::slots,
                Sync::new);

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Toggle(Identifier module) implements CustomPayload {
        public static final CustomPayload.Id<Toggle> ID = new CustomPayload.Id<>(Modules.id("toggle"));
        public static final PacketCodec<ByteBuf, Toggle> CODEC =
                Identifier.PACKET_CODEC.xmap(Toggle::new, Toggle::module);

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Sync.ID, Sync.CODEC);
        PayloadTypeRegistry.playC2S().register(Toggle.ID, Toggle.CODEC);
        PayloadTypeRegistry.playC2S().register(Remove.ID, Remove.CODEC);
    }

    private ModulePayloads() {}
}
