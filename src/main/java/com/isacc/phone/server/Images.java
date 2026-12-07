package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.AvatarPacket;
import com.isacc.phone.net.ImagePacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.UploadPacket;
import com.isacc.phone.net.UploadedPacket;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

public final class Images {
    public static final int PHOTO_SIDE = 256;
    public static final int POST_SIDE = 1024;
    private static final long HOUR = 3600000L;
    private static final long STALE = 60000L;
    private static final long UNUSED = 900000L;
    private static final long FACE_GAP = 30000L;
    private static final Map<UUID, Images.Upload> UPLOADS = new HashMap<>();
    private static final Map<UUID, Long> FACES = new HashMap<>();
    private static final Map<UUID, Deque<Long>> RATE = new HashMap<>();
    private static final Map<UUID, long[]> ASKS = new HashMap<>();
    private static int clock;

    public static boolean enabled() {
        return (Boolean)PhoneConfig.IMAGES.get();
    }

    public static void part(ServerPlayer player, UploadPacket msg) {
        UUID id = player.getUUID();
        int most = ((Integer)PhoneConfig.IMAGE_KB.get() * 1024 + 30000 - 1) / 30000;
        int purpose = msg.purpose();
        if (purpose == 0 || purpose == 1 || purpose == 2 || purpose == 4) {
            if (msg.parts() >= 1 && msg.part() >= 0 && msg.part() < msg.parts()) {
                Images.Upload up = UPLOADS.get(id);
                if (up == null || up.token != msg.token()) {
                    if (msg.part() != 0) {
                        return;
                    }

                    if (!enabled()) {
                        fail(player, msg.token(), "isaacphone.notice.images_off");
                        return;
                    }

                    if (purpose == 2 && PhoneData.get(player.level().getServer()).accountOf(id) == null) {
                        fail(player, msg.token(), "isaacphone.notice.bird_account");
                        return;
                    }

                    if (msg.parts() > most) {
                        fail(player, msg.token(), "isaacphone.notice.image_big");
                        return;
                    }

                    if (!Messaging.allowed(player)) {
                        Net.toPlayer(player, new UploadedPacket(msg.token(), 0));
                        return;
                    }

                    if (limited(id)) {
                        fail(player, msg.token(), "isaacphone.notice.image_slow");
                        return;
                    }

                    up = new Images.Upload(msg.token(), msg.purpose(), msg.parts());
                    UPLOADS.put(id, up);
                }

                if (msg.parts() == up.parts.length) {
                    if (up.parts[msg.part()] == null) {
                        up.parts[msg.part()] = msg.data();
                        up.received++;
                    }

                    if (up.received >= up.parts.length) {
                        UPLOADS.remove(id);
                        finish(player, up);
                    }
                }
            }
        }
    }

    private static void finish(ServerPlayer player, Images.Upload up) {
        int total = 0;

        for (byte[] p : up.parts) {
            total += p.length;
        }

        if (total > (Integer)PhoneConfig.IMAGE_KB.get() * 1024) {
            fail(player, up.token, "isaacphone.notice.image_big");
        } else {
            byte[] all = new byte[total];
            int at = 0;

            for (byte[] p : up.parts) {
                System.arraycopy(p, 0, all, at, p.length);
                at += p.length;
            }

            boolean wide = up.purpose == 1 || up.purpose == 4;
            if (!valid(all, wide ? 1024 : 256)) {
                fail(player, up.token, "isaacphone.notice.image_bad");
            } else {
                PhoneData.Image image = store(player.level().getServer(), player.getUUID(), up.purpose, all);
                if (image == null) {
                    fail(player, up.token, "isaacphone.notice.image_bad");
                } else {
                    RATE.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>()).addLast(System.currentTimeMillis());
                    if (up.purpose == 0) {
                        setPhoto(player.level().getServer(), player.getUUID(), image.id);
                    }

                    if (up.purpose == 2) {
                        Bird.setPhoto(player.level().getServer(), player.getUUID(), image.id);
                    }

                    Net.toPlayer(player, new UploadedPacket(up.token, image.id));
                }
            }
        }
    }

    public static boolean valid(byte[] bytes, int side) {
        try {
            boolean var8;
            try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                if (in == null) {
                    return false;
                }

                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) {
                    return false;
                }

                ImageReader reader = readers.next();

                try {
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (!format.equals("jpeg") && !format.equals("png")) {
                        return false;
                    }

                    reader.setInput(in, true, true);
                    int w = reader.getWidth(0);
                    int h = reader.getHeight(0);
                    if (w >= 1 && h >= 1 && w <= side && h <= side) {
                        return reader.read(0) != null;
                    }

                    var8 = false;
                } finally {
                    reader.dispose();
                }
            }

            return var8;
        } catch (RuntimeException | IOException var17) {
            return false;
        }
    }

    @Nullable
    public static PhoneData.Image store(MinecraftServer server, UUID owner, int kind, byte[] bytes) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Image image = data.addImage(owner, kind);

        try {
            Path path = file(server, image.id);
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);
            return image;
        } catch (IOException var7) {
            IsaacPhone.LOG.warn("Couldn't save a photo for {}", owner, var7);
            data.removeImage(image.id);
            return null;
        }
    }

    public static void setPhoto(MinecraftServer server, UUID owner, int image) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Image meta = data.image(image);
        if (meta != null) {
            data.use(meta);
        }

        int old = data.setPhoto(owner, image);
        if (old > 0 && old != image) {
            delete(server, old);
        }

        broadcast(server, owner);
    }

    public static void clearPhoto(MinecraftServer server, UUID owner) {
        PhoneData data = PhoneData.get(server);
        int old = data.setPhoto(owner, 0);
        if (old > 0) {
            delete(server, old);
        }

        broadcast(server, owner);
    }

    public static void clearFace(MinecraftServer server, UUID owner) {
        PhoneData data = PhoneData.get(server);
        int old = data.setFace(owner, 0);
        if (old > 0) {
            delete(server, old);
            broadcast(server, owner);
        }
    }

    public static void face(ServerPlayer player, byte[] bytes) {
        UUID id = player.getUUID();
        long now = System.currentTimeMillis();
        Long last = FACES.get(id);
        if (last == null || now - last >= 30000L) {
            FACES.put(id, now);
            if (bytes.length != 0 && faceShaped(bytes)) {
                MinecraftServer server = player.level().getServer();
                PhoneData data = PhoneData.get(server);
                int old = data.faceOf(id);
                if (old > 0) {
                    try {
                        if (Arrays.equals(Files.readAllBytes(file(server, old)), bytes)) {
                            return;
                        }
                    } catch (IOException var10) {
                    }
                }

                PhoneData.Image image = store(server, id, 3, bytes);
                if (image != null) {
                    data.use(image);
                    data.setFace(id, image.id);
                    if (old > 0) {
                        delete(server, old);
                    }

                    broadcast(server, id);
                }
            }
        }
    }

    static boolean faceShaped(byte[] bytes) {
        try {
            boolean var6;
            try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                if (in == null) {
                    return false;
                }

                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) {
                    return false;
                }

                ImageReader reader = readers.next();

                try {
                    if (!reader.getFormatName().equalsIgnoreCase("png")) {
                        return false;
                    }

                    reader.setInput(in, true, true);
                    int w = reader.getWidth(0);
                    int h = reader.getHeight(0);
                    if (w == h * 2 && (h == 8 || h == 16 || h == 32)) {
                        return reader.read(0) != null;
                    }

                    var6 = false;
                } finally {
                    reader.dispose();
                }
            }

            return var6;
        } catch (RuntimeException | IOException var15) {
            return false;
        }
    }

    private static void broadcast(MinecraftServer server, UUID owner) {
        PhoneData data = PhoneData.get(server);
        AvatarPacket packet = new AvatarPacket(List.of(new AvatarPacket.Entry(owner, data.photoOf(owner), data.faceOf(owner))));

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Net.toPlayer(p, packet);
        }
    }

    public static void delete(MinecraftServer server, int id) {
        if (id > 0) {
            PhoneData.get(server).removeImage(id);
            Clips.delete(file(server, id));
        }
    }

    public static void send(ServerPlayer player, int id) {
        if (!asking(player.getUUID())) {
            PhoneData data = PhoneData.get(player.level().getServer());
            byte[] bytes = new byte[0];
            PhoneData.Image image = data.image(id);
            if (image != null && visible(player, data, image)) {
                try {
                    bytes = Files.readAllBytes(file(player.level().getServer(), id));
                } catch (IOException var6) {
                }
            }

            if (bytes.length > 614400) {
                bytes = new byte[0];
            }

            Net.toPlayer(player, new ImagePacket(id, bytes));
        }
    }

    private static boolean visible(ServerPlayer player, PhoneData data, PhoneData.Image image) {
        if (image.kind == 4 && !image.owner.equals(player.getUUID())) {
            PhoneData.Chat chat = data.chatByKey(image.chat);
            return chat != null && chat.members.contains(player.getUUID());
        } else {
            return true;
        }
    }

    public static void photos(ServerPlayer player, List<UUID> ids) {
        PhoneData data = PhoneData.get(player.level().getServer());
        List<AvatarPacket.Entry> out = new ArrayList<>();

        for (int i = 0; i < Math.min(ids.size(), 64); i++) {
            UUID id = ids.get(i);
            out.add(new AvatarPacket.Entry(id, data.photoOf(id), data.faceOf(id)));
        }

        Net.toPlayer(player, new AvatarPacket(out));
    }

    public static void tick(MinecraftServer server) {
        if (++clock % 400 == 0) {
            long now = System.currentTimeMillis();
            UPLOADS.values().removeIf(up -> now - up.started > 60000L);

            for (Deque<Long> times : RATE.values()) {
                while (!times.isEmpty() && now - times.peekFirst() > 3600000L) {
                    times.removeFirst();
                }
            }

            RATE.values().removeIf(Collection::isEmpty);
            PhoneData data = PhoneData.get(server);
            List<Integer> stale = new ArrayList<>();

            for (PhoneData.Image image : data.images()) {
                boolean loose = image.kind == 1 || image.kind == 4;
                if (!image.used && loose && now - image.time > 900000L) {
                    stale.add(image.id);
                }
            }

            for (int id : stale) {
                delete(server, id);
            }
        }
    }

    private static boolean limited(UUID id) {
        Deque<Long> times = RATE.get(id);
        if (times == null) {
            return false;
        } else {
            long now = System.currentTimeMillis();

            while (!times.isEmpty() && now - times.peekFirst() > 3600000L) {
                times.removeFirst();
            }

            return times.size() >= (Integer)PhoneConfig.UPLOADS.get();
        }
    }

    private static boolean asking(UUID id) {
        long now = System.currentTimeMillis();
        long[] bucket = ASKS.computeIfAbsent(id, k -> new long[]{40L, now});
        bucket[0] = Math.min(40L, bucket[0] + (now - bucket[1]) / 150L);
        bucket[1] = now - (now - bucket[1]) % 150L;
        if (bucket[0] <= 0L) {
            return true;
        } else {
            bucket[0]--;
            return false;
        }
    }

    private static void fail(ServerPlayer player, int token, String key) {
        PhoneService.notice(player, key);
        Net.toPlayer(player, new UploadedPacket(token, 0));
    }

    public static Path file(MinecraftServer server, int id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("isaacphone_images").resolve(id + ".img");
    }

    public static void forget(UUID id) {
        UPLOADS.remove(id);
        ASKS.remove(id);
        FACES.remove(id);
    }

    public static void reset() {
        UPLOADS.clear();
        RATE.clear();
        ASKS.clear();
        FACES.clear();
    }

    private Images() {
    }

    private static final class Upload {
        final int token;
        final int purpose;
        final byte[][] parts;
        final long started = System.currentTimeMillis();
        int received;

        Upload(int token, int purpose, int parts) {
            this.token = token;
            this.purpose = purpose;
            this.parts = new byte[parts][];
        }
    }
}
