package com.everest.modules.event;

import com.everest.modules.client.binds.ModuleHotkeys;
import com.everest.modules.client.ui.ModuleBar;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class KeyInputHandler {
    public static final String KEY_CATEGORY_INSIDIOUS = "category.modules";
    public static final String KEY_MODULE_BAR = "key.modules.module_bar";

    public static KeyBinding moduleBarKey;

    public static void initKeyInputs() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            while (moduleBarKey.wasPressed()) {
                if (client.player != null && !client.player.isSpectator()) ModuleBar.toggleOpen();
            }

            if (client.currentScreen != null) ModuleHotkeys.cancelBinding();

            if (ModuleBar.isOpen() && client.player != null && client.currentScreen == null) {
                while (client.options.useKey.wasPressed()) ModuleBar.useSelected();
                while (client.options.attackKey.wasPressed()) ModuleBar.toggleBinding();
            }
        });
    }

    public static void init() {
        moduleBarKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                KEY_MODULE_BAR,
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                KEY_CATEGORY_INSIDIOUS
        ));

        initKeyInputs();
    }
}