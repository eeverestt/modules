package com.everest.modules.core.register;

import com.everest.modules.core.ModuleSlotType;
import net.minecraft.util.Identifier;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class ModuleSlotRegistry {
    private static final Map<Identifier, ModuleSlotType> TYPES = new HashMap<>();

    public static ModuleSlotType register(Identifier id) {
        ModuleSlotType type = new ModuleSlotType(id);
        if  (TYPES.putIfAbsent(id, type) != null) {
            throw new IllegalStateException("Duplicate module slot id " + id);
        }
        return type;
    }

    public static boolean exists(Identifier id) {
        return TYPES.containsKey(id);
    }

    public static Collection<ModuleSlotType> all() {
        return TYPES.values();
    }

    private ModuleSlotRegistry() {}
}
