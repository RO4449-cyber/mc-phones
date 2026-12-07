package com.isacc.phone.voice;

import com.isacc.phone.PhoneConfig;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

public final class Voice {
    public static final int CALL = 1;
    public static final int AROUND = 2;
    public static final int CLIP = 3;
    public static final int STEPS = 20;
    private static final long TALK_MS = 350L;
    private static final double CLEAR = 0.7;
    private static final Map<UUID, Set<UUID>> GROUP = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> REACH = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<UUID, Float>> GAINS = new ConcurrentHashMap<>();
    private static final Set<UUID> MUTED = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> ROOM = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> LOUD = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> DEAF = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> SPOKE = new ConcurrentHashMap<>();
    private static final Map<UUID, ServerPlayer> PLAYERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Consumer<byte[]>> TAPS = new ConcurrentHashMap<>();
    private static final List<Voice.Backend> BACKENDS = new CopyOnWriteArrayList<>();
    @Nullable
    private static volatile MinecraftServer server;

    public static void backend(Voice.Backend backend) {
        BACKENDS.add(backend);
    }

    public static void remove(Voice.Backend backend) {
        BACKENDS.remove(backend);
    }

    public static void server(@Nullable MinecraftServer running) {
        server = running;
    }

    public static boolean installed() {
        return !BACKENDS.isEmpty() || FabricLoader.getInstance().isModLoaded("plasmovoice") || FabricLoader.getInstance().isModLoaded("voicechat");
    }

    public static boolean hasVoice(UUID id) {
        for (Voice.Backend backend : BACKENDS) {
            if (backend.ready(id)) {
                return true;
            }
        }

        return false;
    }

    public static void link(Collection<ServerPlayer> legs, Voice.Line line) {
        Set<UUID> group = new HashSet<>();

        for (ServerPlayer p : legs) {
            group.add(p.getUUID());
        }

        Set<UUID> frozen = Set.copyOf(group);

        for (ServerPlayer p : legs) {
            UUID id = p.getUUID();
            Set<UUID> before = GROUP.put(id, frozen);
            PLAYERS.put(id, p);
            flag(MUTED, id, line.muted().contains(id));
            flag(ROOM, id, line.room().contains(id));
            flag(LOUD, id, line.loud().contains(id));
            flag(DEAF, id, line.deaf().contains(id));
            if (before != null && !before.equals(frozen)) {
                drop(id);
            }
        }

        for (UUID id : line.muted()) {
            SPOKE.remove(id);
            drop(id);
        }
    }

    private static void flag(Set<UUID> set, UUID id, boolean on) {
        if (on) {
            set.add(id);
        } else {
            set.remove(id);
        }
    }

    public static void unlink(UUID id) {
        GROUP.remove(id);
        MUTED.remove(id);
        ROOM.remove(id);
        LOUD.remove(id);
        DEAF.remove(id);
        SPOKE.remove(id);
        PLAYERS.remove(id);
        GAINS.remove(id);
        REACH.remove(id);
        drop(id);
    }

    public static void reset() {
        for (UUID id : GROUP.keySet()) {
            drop(id);
        }

        GROUP.clear();
        MUTED.clear();
        ROOM.clear();
        LOUD.clear();
        DEAF.clear();
        SPOKE.clear();
        PLAYERS.clear();
        TAPS.clear();
        GAINS.clear();
        REACH.clear();
    }

    public static double fade(ServerPlayer speaker, ServerPlayer listener, double reach, double full) {
        if (!(reach <= 0.0) && speaker.level() == listener.level()) {
            double d = speaker.distanceTo(listener) / reach;
            return Math.max(0.0, Math.min(1.0, (1.0 - d) / (1.0 - full)));
        } else {
            return 0.0;
        }
    }

    @Nullable
    private static Voice.Backend backendOf(UUID listener) {
        for (Voice.Backend backend : BACKENDS) {
            if (backend.ready(listener)) {
                return backend;
            }
        }

        return null;
    }

    static float measure(UUID speaker, UUID listener) {
        ServerPlayer a = player(speaker);
        ServerPlayer b = player(listener);
        Voice.Backend backend = backendOf(listener);
        if (a != null && b != null && backend != null) {
            return backend.grouped(a, b) ? 0.0F : 1.0F;
        } else {
            return 1.0F;
        }
    }

    public static boolean close(UUID speaker, UUID listener) {
        ServerPlayer a = player(speaker);
        ServerPlayer b = player(listener);
        Voice.Backend backend = backendOf(listener);
        return a != null && b != null && backend != null ? backend.heard(a, b, REACH.getOrDefault(speaker, backend.reach())) >= 0.7 : false;
    }

    public static float gain(UUID speaker, UUID listener) {
        float now = measure(speaker, listener);
        GAINS.computeIfAbsent(listener, k -> new ConcurrentHashMap<>()).put(speaker, now);
        return now;
    }

    public static boolean hears(UUID speaker, UUID listener) {
        return measure(speaker, listener) <= 0.0F;
    }

    public static Map<UUID, Float> keyed(UUID listener) {
        Map<UUID, Float> row = GAINS.get(listener);
        Voice.Backend backend = backendOf(listener);
        if (row != null && backend != null) {
            Map<UUID, Float> out = new HashMap<>();
            row.forEach((speaker, level) -> out.put(backend.key(speaker), level));
            return out;
        } else {
            return Map.of();
        }
    }

    public static void tick() {
        Map<UUID, Map<UUID, Float>> fresh = new HashMap<>();
        GROUP.forEach((listenerx, legsx) -> {
            Map<UUID, Float> row = fresh.computeIfAbsent(listenerx, k -> new HashMap<>());

            for (UUID speakerx : legsx) {
                if (!speakerx.equals(listenerx)) {
                    row.put(speakerx, measure(speakerx, listenerx));
                }
            }
        });
        double range = ((Integer)PhoneConfig.ROOM_RANGE.get()).intValue();

        for (UUID phone : ROOM) {
            ServerPlayer holder = PLAYERS.get(phone);
            Set<UUID> legs = GROUP.get(phone);
            if (holder != null && legs != null && !MUTED.contains(phone)) {
                for (ServerPlayer nearby : holder.level().players()) {
                    if (nearby != holder && !(nearby.distanceToSqr(holder) > range * range)) {
                        UUID speaker = nearby.getUUID();

                        for (UUID listener : legs) {
                            if (!listener.equals(phone) && !listener.equals(speaker)) {
                                fresh.computeIfAbsent(listener, k -> new HashMap<>()).putIfAbsent(speaker, measure(speaker, listener));
                            }
                        }
                    }
                }
            }
        }

        Set<UUID> speakers = new HashSet<>();
        fresh.values().forEach(row -> speakers.addAll(row.keySet()));
        REACH.keySet().retainAll(speakers);
        GAINS.keySet().retainAll(fresh.keySet());
        fresh.forEach((listenerx, row) -> GAINS.put(listenerx, new ConcurrentHashMap<>((Map<? extends UUID, ? extends Float>)row)));
    }

    public static Voice.Route route(UUID speaker, double distance) {
        Set<UUID> direct = new HashSet<>();
        Set<UUID> around = new HashSet<>();
        Set<UUID> group = GROUP.get(speaker);
        if (group != null) {
            REACH.put(speaker, distance);
            if (MUTED.contains(speaker)) {
                return new Voice.Route(direct, around);
            } else {
                SPOKE.put(speaker, System.currentTimeMillis());
                spread(speaker, speaker, group, direct, around);
                return new Voice.Route(direct, around);
            }
        } else if (ROOM.isEmpty()) {
            return new Voice.Route(direct, around);
        } else {
            ServerPlayer source = player(speaker);
            if (source == null) {
                return new Voice.Route(direct, around);
            } else {
                double range = ((Integer)PhoneConfig.ROOM_RANGE.get()).intValue();

                for (UUID phone : ROOM) {
                    ServerPlayer holder = PLAYERS.get(phone);
                    Set<UUID> legs = GROUP.get(phone);
                    if (holder != null
                        && legs != null
                        && !MUTED.contains(phone)
                        && holder.level() == source.level()
                        && !(holder.distanceToSqr(source) > range * range)) {
                        REACH.put(speaker, distance);
                        SPOKE.put(phone, System.currentTimeMillis());
                        spread(speaker, phone, legs, direct, around);
                    }
                }

                return new Voice.Route(direct, around);
            }
        }
    }

    private static void spread(UUID speaker, UUID from, Set<UUID> legs, Set<UUID> direct, Set<UUID> around) {
        for (UUID listener : legs) {
            if (!listener.equals(from) && !listener.equals(speaker) && !DEAF.contains(listener) && !(gain(speaker, listener) <= 0.0F)) {
                direct.add(listener);
                if (LOUD.contains(listener)) {
                    around.add(listener);
                }
            }
        }
    }

    public static boolean talking(UUID id, long now) {
        Long at = SPOKE.get(id);
        return at != null && now - at < 350L;
    }

    public static Set<UUID> callOf(UUID id) {
        Set<UUID> group = GROUP.get(id);
        return group == null ? Set.of() : group;
    }

    public static void tap(UUID speaker, @Nullable Consumer<byte[]> sink) {
        if (sink == null) {
            TAPS.remove(speaker);
        } else {
            TAPS.put(speaker, sink);
        }
    }

    public static void heard(UUID speaker, byte[] opus) {
        Consumer<byte[]> sink = TAPS.get(speaker);
        if (sink != null) {
            sink.accept(opus);
        }
    }

    public static boolean play(UUID listener, byte[] opus, long sequence) {
        for (Voice.Backend backend : BACKENDS) {
            if (backend.ready(listener)) {
                return backend.play(listener, opus, sequence);
            }
        }

        return false;
    }

    public static void stop(UUID listener, long sequence) {
        for (Voice.Backend backend : BACKENDS) {
            backend.stop(listener, sequence);
        }
    }

    private static void drop(UUID id) {
        for (Voice.Backend backend : BACKENDS) {
            backend.drop(id);
        }
    }

    @Nullable
    static ServerPlayer player(UUID id) {
        ServerPlayer tracked = PLAYERS.get(id);
        if (tracked != null) {
            return tracked;
        } else {
            MinecraftServer running = server;
            return running == null ? null : running.getPlayerList().getPlayer(id);
        }
    }

    private Voice() {
    }

    public interface Backend {
        boolean ready(UUID var1);

        void drop(UUID var1);

        boolean play(UUID var1, byte[] var2, long var3);

        void stop(UUID var1, long var2);

        default double reach() {
            return 16.0;
        }

        default double heard(ServerPlayer speaker, ServerPlayer listener, double reach) {
            return Voice.fade(speaker, listener, reach, 0.0);
        }

        default boolean grouped(ServerPlayer speaker, ServerPlayer listener) {
            return false;
        }

        default UUID key(UUID speaker) {
            return speaker;
        }
    }

    public record Line(Set<UUID> muted, Set<UUID> room, Set<UUID> loud, Set<UUID> deaf) {
    }

    public record Route(Set<UUID> direct, Set<UUID> around) {
        public boolean isEmpty() {
            return this.direct.isEmpty() && this.around.isEmpty();
        }
    }
}
