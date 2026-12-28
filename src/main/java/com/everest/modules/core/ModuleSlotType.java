package com.everest.modules.core;

import com.everest.modules.core.register.ModuleSlotRegistry;
import net.minecraft.util.Identifier;

public record ModuleSlotType(Identifier id) {
    public String translationKey() {
        return id.toTranslationKey();
    }
}
