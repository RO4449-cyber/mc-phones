package com.isacc.phone.server;

import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.PinsPacket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

public final class MapPins {
    private static final long KEEP_MS = 86400000L;
    private static final int LOOK_BACK = 60;

    public static void send(ServerPlayer player) {
        Net.toPlayer(player, new PinsPacket(pins(player)));
    }

    public static List<PinsPacket.Pin> pins(ServerPlayer player) {
        List<PinsPacket.Pin> out = new ArrayList<>();
        ServerPlayer.RespawnConfig respawn = player.getRespawnConfig();
        if (respawn != null) {
            BlockPos home = respawn.respawnData().pos();
            out.add(new PinsPacket.Pin(2, "", "", 0, home.getX(), home.getY(), home.getZ(), respawn.respawnData().dimension().identifier().toString(), 0L));
        }

        if (!(Boolean)PhoneConfig.PLACES.get()) {
            return out;
        } else {
            PhoneData data = PhoneData.get(player.level().getServer());
            UUID me = player.getUUID();
            long now = System.currentTimeMillis();

            for (PhoneData.Chat chat : data.chatsOf(me)) {
                String thread = data.thread(chat, me);
                Set<UUID> placed = new HashSet<>();
                List<PhoneData.Msg> msgs = chat.visible(me);
                int i = msgs.size() - 1;

                for (int seen = 0; i >= 0 && seen < 60; seen++) {
                    PhoneData.Msg m = msgs.get(i);
                    if (!m.from().equals(me) && now - m.time() <= 86400000L) {
                        if (m.kind() == 6) {
                            ServerPlayer owner = Live.liveIn(player.level().getServer(), chat.key, m.id());
                            if (owner != null) {
                                BlockPos pos = owner.blockPosition();
                                out.add(
                                    new PinsPacket.Pin(
                                        1,
                                        data.numberOf(m.from()),
                                        thread,
                                        m.id(),
                                        pos.getX(),
                                        pos.getY(),
                                        pos.getZ(),
                                        owner.level().dimension().identifier().toString(),
                                        m.time()
                                    )
                                );
                                placed.add(m.from());
                            }
                        } else if (m.kind() == 2 && placed.add(m.from())) {
                            PinsPacket.Pin pin = place(m, data.numberOf(m.from()), thread);
                            if (pin != null) {
                                out.add(pin);
                            }
                        }
                    }

                    i--;
                }
            }

            return out;
        }
    }

    static PinsPacket.Pin place(PhoneData.Msg m, String number, String thread) {
        String[] parts = m.text().split("\\|");
        if (parts.length < 2) {
            return null;
        } else {
            String[] xyz = parts[0].split(",");
            if (xyz.length != 3) {
                return null;
            } else {
                try {
                    return new PinsPacket.Pin(
                        0,
                        number,
                        thread,
                        m.id(),
                        Integer.parseInt(xyz[0].trim()),
                        Integer.parseInt(xyz[1].trim()),
                        Integer.parseInt(xyz[2].trim()),
                        parts[1],
                        m.time()
                    );
                } catch (NumberFormatException var6) {
                    return null;
                }
            }
        }
    }

    private MapPins() {
    }
}
