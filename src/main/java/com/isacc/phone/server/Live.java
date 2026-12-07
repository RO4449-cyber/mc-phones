package com.isacc.phone.server;

import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.LivePacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Live {
    public static final int[] MINUTES = new int[]{15, 60};
    private static final Map<UUID, Live.Share> SHARES = new HashMap<>();
    private static final Map<UUID, UUID> WATCHING = new HashMap<>();
    private static int clock;

    public static void start(ServerPlayer player, String thread, int choice) {
        if (Messaging.allowed(player)) {
            if (!(Boolean)PhoneConfig.PLACES.get()) {
                PhoneService.notice(player, "isaacphone.notice.no_places");
            } else if (choice >= 0 && choice < MINUTES.length) {
                if (Messaging.flooding(player.getUUID())) {
                    PhoneService.notice(player, "isaacphone.notice.slow");
                } else {
                    PhoneData.Chat chat = Messaging.target(player, thread);
                    if (chat != null) {
                        stopQuietly(player.level().getServer(), player.getUUID());
                        int seconds = MINUTES[choice] * 60;
                        PhoneData.Msg msg = Messaging.post(player.level().getServer(), chat, player.getUUID(), 6, String.valueOf(seconds));
                        SHARES.put(player.getUUID(), new Live.Share(player.getUUID(), chat.key, msg.id(), msg.time() + seconds * 1000L));
                    }
                }
            }
        }
    }

    public static void stop(ServerPlayer player) {
        if (stopQuietly(player.level().getServer(), player.getUUID())) {
            PhoneService.notice(player, "isaacphone.notice.live_stopped");
        }
    }

    private static boolean stopQuietly(MinecraftServer server, UUID owner) {
        Live.Share share = SHARES.remove(owner);
        if (share == null) {
            return false;
        } else {
            PhoneData data = PhoneData.get(server);
            PhoneData.Chat chat = data.chatByKey(share.chat());
            PhoneData.Msg msg = chat == null ? null : chat.find(share.msg());
            if (msg != null) {
                long elapsed = Math.max(0L, (System.currentTimeMillis() - msg.time()) / 1000L);
                PhoneData.Msg changed = data.rewrite(chat, msg.id(), String.valueOf(elapsed));
                if (changed != null) {
                    Messaging.patch(server, chat, changed, -1, null);
                }
            }

            release(server, share);
            return true;
        }
    }

    public static boolean sharing(UUID owner) {
        return SHARES.containsKey(owner);
    }

    @Nullable
    public static ServerPlayer liveIn(MinecraftServer server, String chat, int msg) {
        for (Live.Share share : SHARES.values()) {
            if (share.chat().equals(chat) && share.msg() == msg) {
                return server.getPlayerList().getPlayer(share.owner());
            }
        }

        return null;
    }

    public static void watch(ServerPlayer viewer, String thread, int msg) {
        PhoneData data = PhoneData.get(viewer.level().getServer());
        PhoneData.Chat chat = data.resolve(viewer.getUUID(), thread);
        if (chat != null && chat.members.contains(viewer.getUUID())) {
            for (Live.Share share : SHARES.values()) {
                if (share.chat().equals(chat.key) && share.msg() == msg && !share.owner().equals(viewer.getUUID())) {
                    WATCHING.put(viewer.getUUID(), share.owner());
                    send(viewer.level().getServer(), viewer, share);
                    return;
                }
            }

            PhoneService.notice(viewer, "isaacphone.notice.live_over");
        }
    }

    public static void unwatch(ServerPlayer viewer) {
        WATCHING.remove(viewer.getUUID());
    }

    @Nullable
    public static UUID watching(UUID viewer) {
        return WATCHING.get(viewer);
    }

    public static void tick(MinecraftServer server) {
        if (!SHARES.isEmpty() && ++clock % 20 == 0) {
            long now = System.currentTimeMillis();

            for (Live.Share share : new ArrayList<>(SHARES.values())) {
                if (share.until() <= now) {
                    SHARES.remove(share.owner());
                    release(server, share);
                }
            }

            for (Entry<UUID, UUID> e : new ArrayList<>(WATCHING.entrySet())) {
                ServerPlayer viewer = server.getPlayerList().getPlayer(e.getKey());
                Live.Share sharex = SHARES.get(e.getValue());
                if (viewer != null && sharex != null) {
                    send(server, viewer, sharex);
                } else {
                    WATCHING.remove(e.getKey());
                }
            }
        }
    }

    private static void send(MinecraftServer server, ServerPlayer viewer, Live.Share share) {
        ServerPlayer owner = server.getPlayerList().getPlayer(share.owner());
        PhoneData data = PhoneData.get(server);
        PhoneData.Chat chat = data.chatByKey(share.chat());
        if (owner != null && chat != null) {
            BlockPos pos = owner.blockPosition();
            String key = key(data.thread(chat, viewer.getUUID()), share.msg());
            Net.toPlayer(
                viewer, new LivePacket(key, pos.getX(), pos.getY(), pos.getZ(), owner.level().dimension().identifier().toString(), false)
            );
        }
    }

    private static void release(MinecraftServer server, Live.Share share) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Chat chat = data.chatByKey(share.chat());

        for (Entry<UUID, UUID> e : new ArrayList<>(WATCHING.entrySet())) {
            if (e.getValue().equals(share.owner())) {
                WATCHING.remove(e.getKey());
                ServerPlayer viewer = server.getPlayerList().getPlayer(e.getKey());
                if (viewer != null && chat != null) {
                    Net.toPlayer(viewer, new LivePacket(key(data.thread(chat, viewer.getUUID()), share.msg()), 0, 0, 0, "", true));
                }
            }
        }
    }

    public static String key(String thread, int msg) {
        return thread + "#" + msg;
    }

    public static void forget(UUID id) {
        WATCHING.remove(id);
    }

    public static void reset() {
        SHARES.clear();
        WATCHING.clear();
        clock = 0;
    }

    private Live() {
    }

    record Share(UUID owner, String chat, int msg, long until) {
    }
}
