package com.everest.modules.core.functionalinterface;

import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface ModuleAction {
    void run(ServerPlayerEntity player);
}
