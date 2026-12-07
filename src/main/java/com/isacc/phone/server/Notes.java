package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.NotePacket;
import com.isacc.phone.voice.Voice;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

public final class Notes {
    private static final int SHORTEST = 10;
    private static final Map<UUID, Notes.Recording> RECORDING = new ConcurrentHashMap<>();

    public static boolean enabled() {
        return Voice.installed() && (Integer)PhoneConfig.NOTE_SECONDS.get() > 0;
    }

    public static boolean recording(UUID id) {
        return RECORDING.containsKey(id);
    }

    public static void start(ServerPlayer player, String thread) {
        UUID id = player.getUUID();
        if (enabled() && !recording(id)) {
            if (Calls.busy(id)) {
                PhoneService.notice(player, "isaacphone.notice.in_call");
            } else if (Messaging.allowed(player)) {
                if (!Voice.hasVoice(id)) {
                    PhoneService.notice(player, "isaacphone.notice.no_voice_note");
                } else if (Messaging.target(player, thread) != null) {
                    Notes.Recording rec = new Notes.Recording(thread);
                    int limit = (Integer)PhoneConfig.NOTE_SECONDS.get() * 50 + 50;
                    RECORDING.put(id, rec);
                    Voice.tap(id, opus -> {
                        if (rec.frames.size() < limit) {
                            rec.frames.add(new Clips.Frame((int)(System.currentTimeMillis() - rec.started), opus));
                        }
                    });
                    Net.toPlayer(player, new NotePacket(thread, true));
                }
            }
        }
    }

    public static void finish(ServerPlayer player, boolean send) {
        UUID id = player.getUUID();
        Notes.Recording rec = RECORDING.remove(id);
        if (rec != null) {
            Voice.tap(id, null);
            Net.toPlayer(player, new NotePacket(rec.thread, false));
            if (send) {
                List<Clips.Frame> frames;
                synchronized (rec.frames) {
                    frames = new ArrayList<>(rec.frames);
                }

                if (frames.size() < 10) {
                    PhoneService.notice(player, "isaacphone.notice.note_short");
                } else if (Messaging.flooding(id)) {
                    PhoneService.notice(player, "isaacphone.notice.slow");
                } else {
                    PhoneData.Chat chat = Messaging.target(player, rec.thread);
                    if (chat != null) {
                        save(player.level().getServer(), chat, id, frames);
                    }
                }
            }
        }
    }

    @Nullable
    public static PhoneData.Msg save(MinecraftServer server, PhoneData.Chat chat, UUID from, List<Clips.Frame> frames) {
        int millis = frames.get(frames.size() - 1).at() + 20;
        int id = chat.peekId();

        try {
            Clips.write(file(server, chat, id), frames);
        } catch (IOException var7) {
            IsaacPhone.LOG.warn("Couldn't save a voice message in {}", chat.key, var7);
            return null;
        }

        return Messaging.post(server, chat, from, 1, String.valueOf(millis));
    }

    public static void play(ServerPlayer player, String thread, String raw) {
        UUID id = player.getUUID();
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Chat chat = data.resolve(id, thread);
        int msgId = PhoneService.id(raw);
        PhoneData.Msg msg = chat == null ? null : chat.find(msgId);
        if (msg != null && msg.kind() == 1 && chat.sees(id, msg)) {
            List<Clips.Frame> frames;
            try {
                frames = Clips.read(file(player.level().getServer(), chat, msgId));
            } catch (IOException var10) {
                PhoneService.notice(player, "isaacphone.notice.note_missing");
                return;
            }

            Clips.play(id, frames);
        }
    }

    public static void tick(MinecraftServer server) {
        if (!RECORDING.isEmpty()) {
            long limit = ((Integer)PhoneConfig.NOTE_SECONDS.get()).intValue() * 1000L;
            long now = System.currentTimeMillis();

            for (Entry<UUID, Notes.Recording> entry : new ArrayList<>(RECORDING.entrySet())) {
                if (now - entry.getValue().started >= limit) {
                    ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                    if (player != null) {
                        finish(player, true);
                    } else {
                        RECORDING.remove(entry.getKey());
                        Voice.tap(entry.getKey(), null);
                    }
                }
            }
        }
    }

    public static void forget(UUID id) {
        if (RECORDING.remove(id) != null) {
            Voice.tap(id, null);
        }
    }

    static void delete(MinecraftServer server, PhoneData.Chat chat, int id) {
        Clips.delete(file(server, chat, id));
    }

    static void deleteAll(MinecraftServer server, PhoneData.Chat chat) {
        Clips.deleteAll(folder(server, chat));
    }

    private static Path folder(MinecraftServer server, PhoneData.Chat chat) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("isaacphone_notes").resolve(chat.folder());
    }

    public static Path file(MinecraftServer server, PhoneData.Chat chat, int id) {
        return folder(server, chat).resolve(id + ".bin");
    }

    public static void reset() {
        for (UUID id : new ArrayList<>(RECORDING.keySet())) {
            forget(id);
        }
    }

    private Notes() {
    }

    private static final class Recording {
        final String thread;
        final long started = System.currentTimeMillis();
        final List<Clips.Frame> frames = Collections.synchronizedList(new ArrayList<>());

        Recording(String thread) {
            this.thread = thread;
        }
    }
}
