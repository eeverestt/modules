package com.everest.modules.core.item;

import net.minecraft.item.Item;
import com.everest.modules.core.Module;

public class ModuleItem extends Item implements ModuleAssociated{
    private final Module module;

    public ModuleItem(Settings settings, Module module) {
        super(settings);
        this.module = module;
    }

    @Override
    public Module getModule() {
        return module;
    }
}
