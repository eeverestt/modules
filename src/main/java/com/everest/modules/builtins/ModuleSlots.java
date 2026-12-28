package com.everest.modules.builtins;

import com.everest.modules.Modules;
import com.everest.modules.core.ModuleSlotType;
import com.everest.modules.core.register.ModuleSlotRegistry;
import net.minecraft.util.Identifier;

public class ModuleSlots {
    public static final ModuleSlotType FLASHLIGHT = ModuleSlotRegistry.register(Modules.id("flashlight"));
    public static final ModuleSlotType TOOLBOX = ModuleSlotRegistry.register(Modules.id("toolbox"));
    public static final ModuleSlotType TRINKET = ModuleSlotRegistry.register(Modules.id("trinket"));
    public static final ModuleSlotType ARTIFACT = ModuleSlotRegistry.register(Modules.id("artifact"));

    public static void init() {}
}
