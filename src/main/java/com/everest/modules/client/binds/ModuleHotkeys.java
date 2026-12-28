package com.everest.modules.client.binds;

import com.everest.modules.Modules;
import com.everest.modules.client.ui.ModuleBar;
import com.everest.modules.event.KeyInputHandler;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class ModuleHotkeys {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("modules_hotkeys.json");
    private static final Gson GSON = new Gson();
    private static final Map<String, String> KEYS = load(); // module id -> key name

    private static Identifier binding;

    public static Identifier binding() { return binding; }

    public static void startBinding(Identifier module) { binding = module; }

    public static void cancelBinding() { binding = null; }

    public static Text keyText(Identifier module) {
        String key = KEYS.get(module.toString());
        return key == null ? null : InputUtil.fromTranslationKey(key).getLocalizedText();
    }

    public static boolean onKey(int key, int scancode, int action) {
        if (action != GLFW.GLFW_PRESS) return false;

        if (binding == null) {
            String name = InputUtil.fromKeyCode(key, scancode).getTranslationKey();
            KEYS.forEach((module, bound) -> {
                if (bound.equals(name)) ModuleBar.use(Identifier.of(module));
            });
            return false;
        }

        if (KeyInputHandler.moduleBarKey.matchesKey(key, scancode)) {
            cancelBinding();
            return false;
        }

        if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            KEYS.remove(binding.toString());
            save();
        } else if (key != GLFW.GLFW_KEY_ESCAPE) {
            String name = InputUtil.fromKeyCode(key, scancode).getTranslationKey();
            KEYS.values().removeIf(name::equals);
            KEYS.put(binding.toString(), name);
            save();
        }
        cancelBinding();
        return true;
    }

    private static Map<String, String> load() {
        if (Files.exists(FILE)) {
            try {
                Map<String, String> saved = GSON.fromJson(Files.readString(FILE),
                        new TypeToken<HashMap<String, String>>() {}.getType());
                if (saved != null) return saved;
            } catch (Exception e) {
                Modules.LOGGER.error("Could not read module hotkeys", e);
            }
        }
        return new HashMap<>();
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(KEYS));
        } catch (IOException e) {
            Modules.LOGGER.error("Could not save module hotkeys", e);
        }
    }

    private ModuleHotkeys() {}
}
