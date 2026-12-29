package com.everest.modules;

import com.everest.modules.Modules;
import com.everest.modules.core.Module;
import com.everest.modules.core.item.ModuleItem;
import com.everest.modules.core.register.ModuleRegistry;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

public class TestModule {
    public static final Module TEST = ModuleRegistry.register(Modules.id("test"),
            player -> player.sendMessage(Text.literal("Test module ON"), false),
            player -> player.sendMessage(Text.literal("Test module OFF"), false));

    public static final Item TEST_ITEM = Registry.register(Registries.ITEM, Modules.id("test_module"),
            new ModuleItem(new Item.Settings().maxCount(1), TEST, false));

    public static void init() {}
}