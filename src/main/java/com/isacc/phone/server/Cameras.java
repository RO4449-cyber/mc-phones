package com.isacc.phone.server;

import com.isacc.phone.net.CuePacket;
import com.isacc.phone.net.Net;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class Cameras {
    public static final int OFF = 0;
    public static final int AIM = 1;
    public static final int SELFIE = 2;
    public static final int VIDEO = 3;
    public static final int SHUTTER = 8;
    public static final int FLASH = 9;
    public static final int REACT = 16;
    private static final double RANGE = 24.0;
    private static final long SHUTTER_GAP = 250L;
    private static final Map<UUID, Integer> POSES = new HashMap<>();
    private static final Map<UUID, Long> SHOTS = new HashMap<>();

    public static void pose(ServerPlayer player, int pose) {
        if (pose >= 0 && pose <= 3) {
            UUID id = player.getUUID();
            Integer old = pose == 0 ? POSES.remove(id) : POSES.put(id, pose);
            if (old == null ? pose != 0 : old != pose) {
                Net.toTrackers(player, new CuePacket(player.getId(), pose));
            }
        }
    }

    public static void shutter(ServerPlayer player, boolean flash) {
        long now = System.currentTimeMillis();
        Long last = SHOTS.get(player.getUUID());
        if (last == null || now - last >= 250L) {
            SHOTS.put(player.getUUID(), now);
            near(player, new CuePacket(player.getId(), flash ? 9 : 8), false);
        }
    }

    static void near(ServerPlayer player, CuePacket cue, boolean self) {
        for (ServerPlayer p : player.level().players()) {
            if ((self || p != player) && p.distanceToSqr(player) <= 576.0) {
                Net.toPlayer(p, cue);
            }
        }
    }

    public static void tracking(ServerPlayer watcher, Entity target) {
        Integer pose = POSES.get(target.getUUID());
        if (pose != null) {
            Net.toPlayer(watcher, new CuePacket(target.getId(), pose));
        }
    }

    public static void forget(UUID id) {
        POSES.remove(id);
        SHOTS.remove(id);
    }

    public static void reset() {
        POSES.clear();
        SHOTS.clear();
    }

    private Cameras() {
    }
}
