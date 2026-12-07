package com.isacc.phone.server;

import com.isacc.phone.PhoneConfig;
import com.isacc.phone.net.CuePacket;
import com.isacc.phone.net.FeedPacket;
import com.isacc.phone.net.FramePacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.PeerPacket;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public final class Videos {
    public static final int OFF = 0;
    public static final int FRONT = 1;
    public static final int BACK = 2;
    public static final int FRAME = 0;
    public static final int BACKDROP = 1;
    public static final int REACTIONS = 6;
    public static final int WIDEST = 320;
    public static final int TALLEST = 240;
    private static final long BACKDROP_GAP = 900L;
    private static final long REACT_GAP = 350L;

    public static boolean enabled() {
        return (Boolean)PhoneConfig.VIDEO.get();
    }

    public static void mode(ServerPlayer player, int mode) {
        Calls.Call call = Calls.callOf(player.getUUID());
        Calls.Leg leg = call == null ? null : call.legs.get(player.getUUID());
        if (leg != null && mode >= 0 && mode <= 2) {
            if (mode != 0 && !enabled()) {
                PhoneService.notice(player, "isaacphone.notice.video_off");
                mode = 0;
            }

            if (leg.video != mode) {
                leg.video = mode;
                leg.pose = -1;
                Calls.send(player.level().getServer(), call);
            }
        }
    }

    public static void frame(ServerPlayer player, FramePacket msg) {
        Calls.Call call = Calls.callOf(player.getUUID());
        Calls.Leg leg = call == null ? null : call.legs.get(player.getUUID());
        byte[] data = msg.data();
        if (leg != null && enabled() && data.length >= 4 && data.length <= (Integer)PhoneConfig.VIDEO_KB.get() * 1024) {
            long now = System.currentTimeMillis();
            boolean frame = msg.kind() == 0;
            if (frame
                ? leg.video == 2 && now - leg.frameAt >= 750L / ((Integer)PhoneConfig.VIDEO_FPS.get()).intValue()
                : msg.kind() == 1 && leg.video == 1 && now - leg.backdropAt >= 900L) {
                if (jpeg(data)) {
                    if (frame) {
                        leg.frameAt = now;
                    } else {
                        leg.backdropAt = now;
                    }

                    FeedPacket feed = new FeedPacket(leg.slot, msg.kind(), data);

                    for (UUID id : Calls.audience(call, player.getUUID())) {
                        ServerPlayer p = player.level().getServer().getPlayerList().getPlayer(id);
                        if (p != null) {
                            Net.toPlayer(p, feed);
                        }
                    }
                }
            }
        }
    }

    static boolean jpeg(byte[] data) {
        if ((data[0] & 255) == 255 && (data[1] & 255) == 216) {
            try {
                boolean var6;
                try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                    if (in == null) {
                        return false;
                    }

                    Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                    if (!readers.hasNext()) {
                        return false;
                    }

                    ImageReader reader = readers.next();

                    try {
                        reader.setInput(in, true, true);
                        int w = reader.getWidth(0);
                        int h = reader.getHeight(0);
                        var6 = w > 0 && h > 0 && w <= 320 && h <= 240;
                    } finally {
                        reader.dispose();
                    }
                }

                return var6;
            } catch (RuntimeException | IOException var15) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void react(ServerPlayer player, int kind) {
        Calls.Call call = Calls.callOf(player.getUUID());
        Calls.Leg leg = call == null ? null : call.legs.get(player.getUUID());
        long now = System.currentTimeMillis();
        if (leg != null && call.live && kind >= 0 && kind < 6 && now - leg.reactAt >= 350L) {
            leg.reactAt = now;
            PeerPacket packet = new PeerPacket(leg.slot, 1, kind);

            for (Calls.Leg other : call.legs.values()) {
                if (other != leg) {
                    ServerPlayer p = player.level().getServer().getPlayerList().getPlayer(other.id);
                    if (p != null) {
                        Net.toPlayer(p, packet);
                    }
                }
            }

            Cameras.near(player, new CuePacket(player.getId(), 16 + kind), true);
        }
    }

    static void poses(MinecraftServer server, Calls.Call call) {
        for (Calls.Leg leg : call.legs.values()) {
            if (leg.video == 1) {
                ServerPlayer p = server.getPlayerList().getPlayer(leg.id);
                if (p != null) {
                    int flags = (p.isCrouching() ? 1 : 0) | (p.swinging ? 2 : 0) | (p.hurtTime > 0 ? 4 : 0);
                    int value = PeerPacket.pose(Mth.wrapDegrees(p.getYHeadRot() - p.yBodyRot), p.getXRot(), flags);
                    if (value != leg.pose) {
                        leg.pose = value;
                        PeerPacket packet = new PeerPacket(leg.slot, 0, value);

                        for (UUID id : Calls.audience(call, leg.id)) {
                            ServerPlayer to = server.getPlayerList().getPlayer(id);
                            if (to != null) {
                                Net.toPlayer(to, packet);
                            }
                        }
                    }
                }
            }
        }
    }

    private Videos() {
    }
}
