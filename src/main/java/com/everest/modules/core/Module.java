package com.everest.modules.core;

import com.everest.modules.core.functionalinterface.ModuleAction;
import net.minecraft.util.Identifier;

public record Module(Identifier id, ModuleAction onUse, ModuleAction onDisable) { }
