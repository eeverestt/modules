package com.everest.modules.core.register;

import com.everest.modules.core.functionalinterface.ModuleAction;
import com.everest.modules.core.Module;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

public final class ModuleRegistry {
    private static final Map<Identifier, Module> MODULES = new HashMap<>();

    public static Module register(Identifier id, ModuleAction onUse) {
        return register(id, onUse, player -> {});
    }

    public static Module register(Identifier id, ModuleAction onUse, ModuleAction onDisable) {
        Module module = new Module(id, onUse, onDisable);
        if (MODULES.putIfAbsent(id, module) != null) {
            throw new IllegalStateException("Duplicate module: " + id);
        }
        return module;
    }

    public static Module get(Identifier id) {
        return MODULES.get(id);
    }
}
