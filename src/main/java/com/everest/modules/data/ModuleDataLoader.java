package com.everest.modules.data;

import com.everest.modules.Modules;
import com.everest.modules.core.register.ModuleRegistry;
import com.everest.modules.core.register.ModuleSlotRegistry;
import com.everest.modules.networking.ModulePayloads;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

import javax.swing.text.html.Option;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ModuleDataLoader implements SimpleSynchronousResourceReloadListener {
    private record Loaded(ModulePayloads.Entry entry, int order) {}
    private static List<ModulePayloads.Entry> modules = List.of();

    public static List<ModulePayloads.Entry> modules() {
        return modules;
    }

    public static Optional<ModulePayloads.Entry> find(Identifier id) {
        return modules().stream().filter(e -> e.id().equals(id)).findFirst();
    }

    @Override
    public Identifier getFabricId() {
        return Modules.id("modules");
    }

    @Override
    public void reload(ResourceManager manager) {
        List<Loaded> loaded = new ArrayList<>();

        manager.findResources("modules", file -> file.getPath().endsWith(".json")).forEach((file, resource) -> {
            String path = file.getPath();
            Identifier id = Identifier.of(file.getNamespace(),
                    path.substring("modules/".length(), path.length() - ".json".length()));

            try (Reader reader = resource.getReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                ModulePayloads.Entry entry = new ModulePayloads.Entry(id,
                        JsonHelper.getString(json, "name"),
                        Identifier.of(JsonHelper.getString(json, "texture")),
                        Optional.ofNullable(JsonHelper.getString(json, "slot", null)).map(Identifier::of));

                if (entry.slot().isPresent() && !ModuleSlotRegistry.exists(entry.slot().get())) {
                    Modules.LOGGER.warn("Module {} uses unknown slot {}, skipping", id, entry.slot().get());
                    return;
                }

                if (ModuleRegistry.get(id) == null) {
                    Modules.LOGGER.warn("Module {} has JSON but no registered onUse, skipping", id);
                    return;
                }
                loaded.add(new Loaded(entry, JsonHelper.getInt(json, "order", 0)));
            } catch (Exception e) {
                Modules.LOGGER.error("Could not load module {}", file, e);
            }
        });

        loaded.sort(Comparator.comparingInt(Loaded::order).thenComparing(l -> l.entry().id().toString()));
        modules = loaded.stream().map(Loaded::entry).toList();
    }
}