package com.isacc.phone.server;

import com.isacc.phone.voice.Voice;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

public final class Clips {
    private static final Map<UUID, ScheduledFuture<?>> PLAYING = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "isaacphone-playback");
        thread.setDaemon(true);
        return thread;
    });

    public static void play(UUID listener, List<Clips.Frame> frames) {
        stop(listener);
        long start = System.nanoTime();
        int[] next = new int[]{0};
        AtomicReference<ScheduledFuture<?>> self = new AtomicReference<>();
        ScheduledFuture<?> task = TIMER.scheduleAtFixedRate(() -> {
            long elapsed = (System.nanoTime() - start) / 1000000L;

            while (next[0] < frames.size() && frames.get(next[0]).at() <= elapsed) {
                Voice.play(listener, frames.get(next[0]).data(), next[0]);
                next[0]++;
            }

            if (next[0] >= frames.size()) {
                Voice.stop(listener, next[0]);
                PLAYING.remove(listener, self.get());
                ScheduledFuture<?> mine = self.get();
                if (mine != null) {
                    mine.cancel(false);
                }
            }
        }, 0L, 20L, TimeUnit.MILLISECONDS);
        self.set(task);
        PLAYING.put(listener, task);
    }

    public static void stop(UUID listener) {
        ScheduledFuture<?> task = PLAYING.remove(listener);
        if (task != null) {
            task.cancel(false);
            Voice.stop(listener, 0L);
        }
    }

    public static void write(Path path, List<Clips.Frame> frames) throws IOException {
        Files.createDirectories(path.getParent());

        try (
            OutputStream out = Files.newOutputStream(path);
            DataOutputStream data = new DataOutputStream(out);
        ) {
            data.writeInt(frames.size());

            for (Clips.Frame frame : frames) {
                data.writeInt(frame.at());
                data.writeShort(frame.data().length);
                data.write(frame.data());
            }
        }
    }

    public static List<Clips.Frame> read(Path path) throws IOException {
        Object var12;
        try (
            InputStream in = Files.newInputStream(path);
            DataInputStream data = new DataInputStream(in);
        ) {
            int count = data.readInt();
            List<Clips.Frame> frames = new ArrayList<>(count);

            for (int i = 0; i < count; i++) {
                int at = data.readInt();
                byte[] bytes = new byte[data.readUnsignedShort()];
                data.readFully(bytes);
                frames.add(new Clips.Frame(at, bytes));
            }

            var12 = frames;
        }

        return (List<Clips.Frame>)var12;
    }

    static void delete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException var2) {
        }
    }

    static void deleteAll(Path folder) {
        if (Files.isDirectory(folder)) {
            try (Stream<Path> walk = Files.walk(folder)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(p);
                }
            } catch (IOException var6) {
            }
        }
    }

    public static void reset() {
        for (UUID id : new ArrayList<>(PLAYING.keySet())) {
            stop(id);
        }
    }

    private Clips() {
    }

    public record Frame(int at, byte[] data) {
    }
}
