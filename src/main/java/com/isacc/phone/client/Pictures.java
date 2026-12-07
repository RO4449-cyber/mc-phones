package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.net.AvatarAskPacket;
import com.isacc.phone.net.AvatarPacket;
import com.isacc.phone.net.ImageAskPacket;
import com.isacc.phone.net.Net;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public final class Pictures {
    private static final int KEEP = 48;
    private static final Map<Integer, Pictures.Slot> SLOTS = new LinkedHashMap<>(16, 0.75F, true);
    private static final Set<Integer> ASKED = new HashSet<>();
    private static final Map<UUID, Integer> PHOTOS = new HashMap<>();
    private static final Map<UUID, Integer> FACES = new HashMap<>();
    private static final Set<UUID> WANTED = new LinkedHashSet<>();
    private static final Map<Integer, byte[]> RAW = new LinkedHashMap<>(16, 0.75F, true);
    private static final Map<Integer, List<Consumer<byte[]>>> WAITERS = new HashMap<>();
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "isaacphone-pictures");
        thread.setDaemon(true);
        return thread;
    });
    private static long askedAt;

    @Nullable
    public static Pictures.Slot image(int id) {
        if (id <= 0) {
            return null;
        } else {
            Pictures.Slot slot = SLOTS.get(id);
            if (slot != null) {
                return slot;
            } else {
                if (ASKED.add(id)) {
                    Net.toServer(new ImageAskPacket(id));
                }

                return null;
            }
        }
    }

    public static void received(int id, byte[] data) {
        List<Consumer<byte[]>> waiting = WAITERS.remove(id);
        if (data.length != 0) {
            RAW.put(id, data);
            Iterator<Integer> old = RAW.keySet().iterator();

            while (RAW.size() > 12 && old.hasNext()) {
                old.next();
                old.remove();
            }

            if (waiting != null) {
                for (Consumer<byte[]> then : waiting) {
                    then.accept(data);
                }
            }

            WORK.execute(() -> {
                NativeImage image = Photos.decode(data, 1024);
                if (image != null) {
                    Minecraft.getInstance().execute(() -> keep(id, image));
                }
            });
        }
    }

    public static void keep(int id, NativeImage image) {
        Identifier location = IsaacPhone.id("picture/" + id);
        DynamicTexture texture = new DynamicTexture(() -> "isaacphone_tex", image);
        Minecraft.getInstance().getTextureManager().register(location, texture);
        SLOTS.put(id, new Pictures.Slot(location, image.getWidth(), image.getHeight()));
        ASKED.add(id);
        Iterator<Entry<Integer, Pictures.Slot>> it = SLOTS.entrySet().iterator();

        while (SLOTS.size() > 48 && it.hasNext()) {
            Entry<Integer, Pictures.Slot> oldest = it.next();
            Minecraft.getInstance().getTextureManager().release(oldest.getValue().location());
            ASKED.remove(oldest.getKey());
            it.remove();
        }
    }

    public static void bytes(int id, Consumer<byte[]> then) {
        byte[] known = RAW.get(id);
        if (known != null) {
            then.accept(known);
        } else {
            boolean asked = WAITERS.containsKey(id);
            WAITERS.computeIfAbsent(id, k -> new ArrayList<>()).add(then);
            if (!asked) {
                Net.toServer(new ImageAskPacket(id));
            }
        }
    }

    public static int photo(@Nullable UUID id) {
        if (id == null) {
            return 0;
        } else {
            Integer known = PHOTOS.get(id);
            if (known != null) {
                return known;
            } else {
                WANTED.add(id);
                return 0;
            }
        }
    }

    public static int face(UUID id) {
        Integer known = FACES.get(id);
        if (known != null) {
            return known;
        } else {
            WANTED.add(id);
            return 0;
        }
    }

    public static void photos(AvatarPacket msg) {
        for (AvatarPacket.Entry entry : msg.entries()) {
            PHOTOS.put(entry.id(), entry.photo());
            FACES.put(entry.id(), entry.face());
        }
    }

    public static void tick() {
        if (!WANTED.isEmpty() && Util.getMillis() - askedAt >= 250L) {
            askedAt = Util.getMillis();
            List<UUID> batch = new ArrayList<>();
            Iterator<UUID> it = WANTED.iterator();

            while (it.hasNext() && batch.size() < 64) {
                UUID id = it.next();
                it.remove();
                if (!PHOTOS.containsKey(id) || !FACES.containsKey(id)) {
                    PHOTOS.putIfAbsent(id, 0);
                    FACES.putIfAbsent(id, 0);
                    batch.add(id);
                }
            }

            if (!batch.isEmpty()) {
                Net.toServer(new AvatarAskPacket(batch));
            }
        }
    }

    public static void reset() {
        for (Pictures.Slot slot : SLOTS.values()) {
            Minecraft.getInstance().getTextureManager().release(slot.location());
        }

        SLOTS.clear();
        ASKED.clear();
        RAW.clear();
        WAITERS.clear();
        PHOTOS.clear();
        FACES.clear();
        WANTED.clear();
    }

    private Pictures() {
    }

    public record Slot(Identifier location, int width, int height) {
    }
}
