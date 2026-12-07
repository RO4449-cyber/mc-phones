package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;

public final class Gallery {
    private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("'IMG_'yyyyMMdd_HHmmss", Locale.ROOT);
    private static List<Path> cached;

    public static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("isaacphone").resolve("photos");
    }

    public static synchronized List<Path> list() {
        if (cached != null) {
            return cached;
        } else {
            List<Path> found = new ArrayList<>();
            Path dir = dir();
            if (Files.isDirectory(dir)) {
                try (Stream<Path> files = Files.list(dir)) {
                    files.filter(Photos::supported).forEach(found::add);
                } catch (IOException var7) {
                    IsaacPhone.LOG.warn("Couldn't read the phone's photos", var7);
                }
            }

            found.sort(Comparator.<Path, String>comparing(p -> p.getFileName().toString()).reversed());
            cached = List.copyOf(found);
            return cached;
        }
    }

    public static synchronized void forget() {
        cached = null;
    }

    public static Path save(BufferedImage image) throws IOException {
        byte[] bytes = Photos.jpeg(image, 0.92F);
        return write(bytes);
    }

    public static synchronized Path write(byte[] bytes) throws IOException {
        Path dir = dir();
        Files.createDirectories(dir);
        String base = NAME.format(LocalDateTime.now());
        Path path = dir.resolve(base + ".jpg");

        for (int n = 1; Files.exists(path); n++) {
            path = dir.resolve(base + "_" + n + ".jpg");
        }

        Files.write(path, bytes);
        cached = null;
        return path;
    }

    public static boolean delete(Path path) {
        try {
            boolean gone = Files.deleteIfExists(path);
            forget();
            return gone;
        } catch (IOException var2) {
            IsaacPhone.LOG.warn("Couldn't delete {}", path, var2);
            return false;
        }
    }

    public static long taken(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException var2) {
            return 0L;
        }
    }

    private Gallery() {
    }
}
