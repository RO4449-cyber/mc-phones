package com.isacc.phone.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

public final class SavedPins {
    public static final int MAX = 32;
    public static final int NAME = 24;
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<SavedPins.Pin> PINS = new ArrayList<>();
    private static String loaded = "";

    public static List<SavedPins.Pin> list() {
        String key = world();
        if (!key.equals(loaded)) {
            load(key);
        }

        return PINS;
    }

    public static boolean add(SavedPins.Pin pin) {
        List<SavedPins.Pin> all = list();
        if (all.size() < 32 && !loaded.isEmpty()) {
            all.add(pin);
            save();
            return true;
        } else {
            return false;
        }
    }

    public static void remove(int index) {
        List<SavedPins.Pin> all = list();
        if (index >= 0 && index < all.size()) {
            all.remove(index);
            save();
        }
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("isaacphone").resolve("pins.json");
    }

    private static String world() {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer local = mc.getSingleplayerServer();
        if (local != null) {
            Path root = local.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            return root.getFileName() == null ? "" : "world:" + root.getFileName();
        } else {
            ServerData server = mc.getCurrentServer();
            return server == null ? "" : "server:" + server.ip.toLowerCase(Locale.ROOT);
        }
    }

    private static JsonObject read() {
        Path path = file();
        if (!Files.exists(path)) {
            return new JsonObject();
        } else {
            try {
                JsonElement root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
                return root.isJsonObject() ? root.getAsJsonObject() : new JsonObject();
            } catch (RuntimeException | IOException var2) {
                LOG.warn("Could not read map pins", var2);
                return new JsonObject();
            }
        }
    }

    private static void load(String key) {
        PINS.clear();
        loaded = key;
        if (!key.isEmpty()) {
            JsonElement list = read().get(key);
            if (list != null && list.isJsonArray()) {
                for (JsonElement e : list.getAsJsonArray()) {
                    if (e.isJsonObject() && PINS.size() < 32) {
                        JsonObject o = e.getAsJsonObject();

                        try {
                            String name = o.get("name").getAsString();
                            PINS.add(
                                new SavedPins.Pin(
                                    name.length() > 24 ? name.substring(0, 24) : name,
                                    o.get("x").getAsInt(),
                                    o.get("y").getAsInt(),
                                    o.get("z").getAsInt(),
                                    o.get("dim").getAsString()
                                )
                            );
                        } catch (RuntimeException var6) {
                        }
                    }
                }
            }
        }
    }

    private static void save() {
        if (!loaded.isEmpty()) {
            JsonObject root = read();
            JsonArray list = new JsonArray();

            for (SavedPins.Pin p : PINS) {
                JsonObject o = new JsonObject();
                o.addProperty("name", p.name());
                o.addProperty("x", p.x());
                o.addProperty("y", p.y());
                o.addProperty("z", p.z());
                o.addProperty("dim", p.dimension());
                list.add(o);
            }

            if (list.isEmpty()) {
                root.remove(loaded);
            } else {
                root.add(loaded, list);
            }

            Path path = file();

            try {
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8);
            } catch (IOException var5) {
                LOG.warn("Could not save map pins", var5);
            }
        }
    }

    public static void reset() {
        PINS.clear();
        loaded = "";
    }

    private SavedPins() {
    }

    public record Pin(String name, int x, int y, int z, String dimension) {
    }
}
