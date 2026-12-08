package com.mcphones;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Carries data over from the old "isaacphone" names so existing worlds, configs,
 * photos and pins keep working after the rename to MC Phones.
 */
public final class Legacy {
    public static final String OLD_ID = "isaacphone";

    /** Moves {@code from} to {@code to} when only the old one exists. */
    public static void move(Path from, Path to) {
        try {
            if (Files.exists(from) && !Files.exists(to)) {
                Path parent = to.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.move(from, to);
                MCPhones.LOG.info("[MC Phones] Migrated {} -> {}", from, to);
            }
        } catch (IOException e) {
            MCPhones.LOG.warn("[MC Phones] Could not migrate {} -> {}: {}", from, to, e.toString());
        }
    }

    /** Renames world save data written under the old mod id. Must run before the overworld loads. */
    public static void world(MinecraftServer server) {
        Path data = server.getWorldPath(LevelResource.ROOT).resolve("data");
        move(data.resolve(OLD_ID + ".dat"), data.resolve(MCPhones.MODID + ".dat"));
        for (String folder : new String[]{"_images", "_notes", "_voicemail"}) {
            move(data.resolve(OLD_ID + folder), data.resolve(MCPhones.MODID + folder));
        }
    }

    private Legacy() {
    }
}
