package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.CallPacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.SyncPacket;
import com.isacc.phone.net.VoicemailPacket;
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

public final class Voicemails {
    private static final Map<UUID, Voicemails.Recording> RECORDING = new ConcurrentHashMap<>();

    public static boolean enabled() {
        return Voice.installed() && (Integer)PhoneConfig.VOICEMAILS.get() > 0;
    }

    public static boolean recording(UUID id) {
        return RECORDING.containsKey(id);
    }

    public static void start(ServerPlayer player, String raw) {
        UUID id = player.getUUID();
        if (enabled() && !Calls.busy(id)) {
            if (PhoneService.lacksPhone(player)) {
                PhoneService.notice(player, "isaacphone.notice.no_phone");
            } else if (!Voice.hasVoice(id)) {
                PhoneService.notice(player, "isaacphone.notice.no_voice");
            } else {
                String number = Numbers.clean(raw);
                PhoneData data = PhoneData.get(player.level().getServer());
                UUID target = data.owner(number);
                if (target != null && !target.equals(id)) {
                    data.join(player);
                    Voicemails.Recording rec = new Voicemails.Recording(target, number);
                    int limit = (Integer)PhoneConfig.VOICEMAIL_SECONDS.get() * 50 + 50;
                    RECORDING.put(id, rec);
                    Voice.tap(id, opus -> {
                        if (rec.frames.size() < limit) {
                            rec.frames.add(new Clips.Frame((int)(System.currentTimeMillis() - rec.started), opus));
                        }
                    });
                    boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
                    PhoneData.Profile me = data.profile(id);
                    UUID face = PhoneService.reveal(me, dir, number) ? target : null;
                    Net.toPlayer(
                        player,
                        new CallPacket(
                            Calls.State.RECORDING,
                            number,
                            dir ? data.nameOf(target) : null,
                            face,
                            0L,
                            0,
                            0,
                            true,
                            true,
                            Calls.End.NONE,
                            null,
                            List.of(),
                            null,
                            -1,
                            0,
                            null,
                            0
                        )
                    );
                } else {
                    PhoneService.notice(player, "isaacphone.notice.no_number");
                }
            }
        }
    }

    public static void finish(ServerPlayer player, boolean send) {
        UUID id = player.getUUID();
        Voicemails.Recording rec = RECORDING.remove(id);
        if (rec != null) {
            Voice.tap(id, null);
            List<Clips.Frame> frames;
            synchronized (rec.frames) {
                frames = new ArrayList<>(rec.frames);
            }

            boolean sent = send && !frames.isEmpty();
            if (sent) {
                store(player.level().getServer(), id, rec, frames);
            }

            Net.toPlayer(player, CallPacket.ended(rec.number, sent ? Calls.End.SENT : Calls.End.HUNG_UP));
        }
    }

    public static void tick(MinecraftServer server) {
        if (!RECORDING.isEmpty()) {
            long limit = ((Integer)PhoneConfig.VOICEMAIL_SECONDS.get()).intValue() * 1000L;
            long now = System.currentTimeMillis();

            for (Entry<UUID, Voicemails.Recording> entry : new ArrayList<>(RECORDING.entrySet())) {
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

        Clips.stop(id);
    }

    private static void store(MinecraftServer server, UUID from, Voicemails.Recording rec, List<Clips.Frame> frames) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Profile me = data.profile(from);
        if (!data.profile(rec.target).blocked.contains(me.number)) {
            int millis = frames.get(frames.size() - 1).at() + 20;
            List<Integer> dropped = new ArrayList<>();
            PhoneData.Voicemail vm = data.addVoicemail(rec.target, from, me.hidden ? "" : me.number, millis, (Integer)PhoneConfig.VOICEMAILS.get(), dropped);

            try {
                Clips.write(file(server, rec.target, vm.id), frames);
            } catch (IOException var11) {
                IsaacPhone.LOG.warn("Couldn't save a voicemail for {}", rec.target, var11);
                data.removeVoicemail(rec.target, vm.id);
                return;
            }

            for (int old : dropped) {
                Clips.delete(file(server, rec.target, old));
            }

            ServerPlayer target = server.getPlayerList().getPlayer(rec.target);
            if (target != null) {
                Net.toPlayer(target, new VoicemailPacket(entry(data, data.profile(rec.target), vm)));
            }
        }
    }

    public static SyncPacket.Voicemail entry(PhoneData data, PhoneData.Profile viewer, PhoneData.Voicemail vm) {
        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
        boolean hidden = vm.number.isEmpty();
        String now = hidden ? "" : data.numberOf(vm.from);
        String number = now.isEmpty() ? vm.number : now;
        UUID face = !hidden && PhoneService.reveal(viewer, dir, number) ? vm.from : null;
        return new SyncPacket.Voicemail(vm.id, number, !hidden && dir ? data.nameOf(vm.from) : null, face, vm.time, vm.millis, vm.heard);
    }

    public static void play(ServerPlayer player, int id) {
        UUID listener = player.getUUID();
        Clips.stop(listener);
        PhoneData data = PhoneData.get(player.level().getServer());
        if (data.voicemail(listener, id) != null) {
            List<Clips.Frame> frames;
            try {
                frames = Clips.read(file(player.level().getServer(), listener, id));
            } catch (IOException var6) {
                PhoneService.notice(player, "isaacphone.notice.vm_missing");
                return;
            }

            data.heard(listener, id);
            Clips.play(listener, frames);
        }
    }

    public static void delete(ServerPlayer player, int id) {
        UUID owner = player.getUUID();
        Clips.stop(owner);
        if (PhoneData.get(player.level().getServer()).removeVoicemail(owner, id)) {
            Clips.delete(file(player.level().getServer(), owner, id));
        }
    }

    private static Path file(MinecraftServer server, UUID owner, int id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("isaacphone_voicemail").resolve(owner.toString()).resolve(id + ".bin");
    }

    public static void reset() {
        Clips.reset();

        for (UUID id : new ArrayList<>(RECORDING.keySet())) {
            forget(id);
        }
    }

    private Voicemails() {
    }

    private static final class Recording {
        final UUID target;
        final String number;
        final long started = System.currentTimeMillis();
        final List<Clips.Frame> frames = Collections.synchronizedList(new ArrayList<>());

        Recording(UUID target, String number) {
            this.target = target;
            this.number = number;
        }
    }
}
