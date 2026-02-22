package com.autotrash.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

public final class AutoTrashConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotrash-config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "autotrash.json";

    private final Set<String> trackedItemIds = new HashSet<>();
    private final Path path;

    private AutoTrashConfig(Path path) {
        this.path = path;
    }

    public static AutoTrashConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        AutoTrashConfig config = new AutoTrashConfig(path);

        if (!Files.exists(path)) {
            config.save();
            return config;
        }

        try (Reader reader = Files.newBufferedReader(path)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null) {
                return config;
            }

            JsonArray array = root.getAsJsonArray("tracked_items");
            if (array == null) {
                return config;
            }

            for (JsonElement element : array) {
                if (!element.isJsonPrimitive()) {
                    continue;
                }
                String itemId = element.getAsString();
                Identifier identifier = Identifier.tryParse(itemId);
                if (identifier != null && Registries.ITEM.containsId(identifier)) {
                    config.trackedItemIds.add(itemId);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load config file {}", path, e);
        }

        return config;
    }

    public synchronized void save() {
        JsonObject root = new JsonObject();
        JsonArray array = new JsonArray();

        for (String id : new TreeSet<>(trackedItemIds)) {
            array.add(id);
        }

        root.add("tracked_items", array);

        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config file {}", path, e);
        }
    }

    public synchronized Set<String> snapshot() {
        return Set.copyOf(trackedItemIds);
    }

    public synchronized void replaceTrackedItems(Set<String> updated) {
        trackedItemIds.clear();
        trackedItemIds.addAll(updated);
    }

    public synchronized boolean isTracked(Item item) {
        return trackedItemIds.contains(Registries.ITEM.getId(item).toString());
    }

    public synchronized int size() {
        return trackedItemIds.size();
    }
}
