package com.everest.modules.core.item;

import net.minecraft.item.Item;
import com.everest.modules.core.Module;

public class ModuleItem extends Item implements ModuleAssociated{
    private final Module module;
    private final boolean drops;

    public ModuleItem(Settings settings, Module module, boolean drops) {
        super(settings);
        this.module = module;
        this.drops = drops;
    }

    @Override
    public Module getModule() {
        return module;
    }

    @Override
    public boolean drops() {
        return drops;
    }
}
