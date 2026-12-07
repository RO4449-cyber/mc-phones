package com.isacc.phone.server;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.CallEventPacket;
import com.isacc.phone.net.CallPacket;
import com.isacc.phone.net.LinePacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.NoticePacket;
import com.isacc.phone.net.RingPacket;
import com.isacc.phone.net.TalkPacket;
import com.isacc.phone.voice.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Calls {
    public static final int MIC_PHONE = 0;
    public static final int MIC_MUTED = 1;
    public static final int MIC_ROOM = 2;
    public static final int OUT_EAR = 0;
    public static final int OUT_OFF = 1;
    public static final int OUT_LOUD = 2;
    private static final double RING_RANGE = 16.0;
    private static final Map<UUID, Calls.Call> CALLS = new HashMap<>();
    private static int clock;

    public static Calls.State stateOf(UUID id) {
        Calls.Call call = CALLS.get(id);
        if (call == null) {
            return Voicemails.recording(id) ? Calls.State.RECORDING : Calls.State.IDLE;
        } else if (call.invites.containsKey(id)) {
            return Calls.State.INCOMING;
        } else {
            return call.live ? Calls.State.LIVE : Calls.State.OUTGOING;
        }
    }

    public static boolean busy(UUID id) {
        return CALLS.containsKey(id) || Voicemails.recording(id) || Notes.recording(id);
    }

    public static boolean muted(UUID id) {
        Calls.Leg leg = leg(id);
        return leg != null && leg.mic == 1;
    }

    public static int mic(UUID id) {
        Calls.Leg leg = leg(id);
        return leg == null ? 0 : leg.mic;
    }

    public static int output(UUID id) {
        Calls.Leg leg = leg(id);
        return leg == null ? 0 : leg.out;
    }

    public static int size(UUID id) {
        Calls.Call call = CALLS.get(id);
        return call == null ? 0 : call.legs.size() + call.invites.size();
    }

    @Nullable
    private static Calls.Leg leg(UUID id) {
        Calls.Call call = CALLS.get(id);
        return call == null ? null : call.legs.get(id);
    }

    @Nullable
    static Calls.Call callOf(UUID id) {
        return CALLS.get(id);
    }

    static List<UUID> audience(Calls.Call call, UUID except) {
        List<UUID> out = new ArrayList<>();

        for (UUID id : call.legs.keySet()) {
            if (!id.equals(except)) {
                out.add(id);
            }
        }

        for (UUID idx : call.invites.keySet()) {
            if (!idx.equals(except)) {
                out.add(idx);
            }
        }

        return out;
    }

    public static void dial(ServerPlayer caller, String raw) {
        dial(caller, raw, "");
    }

    public static void dial(ServerPlayer caller, String raw, String as) {
        MinecraftServer server = caller.level().getServer();
        boolean group = raw.startsWith("g");
        String number = group ? raw : Numbers.clean(raw);
        if (busy(caller.getUUID())) {
            Net.toPlayer(caller, new NoticePacket("isaacphone.notice.in_call"));
        } else if (PhoneService.lacksPhone(caller)) {
            Net.toPlayer(caller, CallPacket.ended(number, Calls.End.NO_PHONE));
        } else {
            PhoneData data = PhoneData.get(server);
            PhoneData.Profile me = data.join(caller);
            Services.Service via = group ? null : Services.as(caller, as);
            if (!group && !as.isEmpty() && via == null) {
                Net.toPlayer(caller, CallPacket.ended(number, Calls.End.HUNG_UP));
                PhoneService.notice(caller, "isaacphone.notice.not_staff");
            } else {
                String shown = via != null ? via.number() : me.number;
                boolean hidden = via == null && me.hidden;
                Services.Service service = group ? null : Services.find(number);
                if (service != null) {
                    dialService(caller, me, service, via);
                } else if (me.muted()) {
                    Net.toPlayer(caller, CallPacket.ended(number, Calls.End.HUNG_UP));
                    PhoneService.notice(caller, "isaacphone.notice.muted");
                } else if (group) {
                    dialGroup(caller, me, number);
                } else {
                    UUID target = data.owner(number);
                    if (target == null) {
                        Net.toPlayer(caller, CallPacket.ended(number, Calls.End.NO_NUMBER));
                    } else if (target.equals(caller.getUUID())) {
                        Net.toPlayer(caller, CallPacket.ended(number, Calls.End.SELF));
                    } else {
                        boolean blocked = data.profile(target).blocked.contains(shown);
                        ServerPlayer callee = server.getPlayerList().getPlayer(target);
                        Calls.End fail = null;
                        if (!blocked && callee != null && PhoneService.lacksPhone(callee) && Lost.ring(server, callee, (Integer)PhoneConfig.RING_SECONDS.get())
                            )
                         {
                            fail = Calls.End.LEFT_BEHIND;
                        } else if (blocked || callee == null || PhoneService.lacksPhone(callee)) {
                            fail = Calls.End.UNREACHABLE;
                        } else if (busy(target)) {
                            fail = Calls.End.BUSY;
                        }

                        if (fail != null) {
                            PhoneService.log(server, caller.getUUID(), target, number, 0, 0, false);
                            if (!blocked) {
                                PhoneService.log(server, target, caller.getUUID(), shown, 2, 0, hidden);
                            }

                            Net.toPlayer(caller, CallPacket.ended(number, fail));
                        } else {
                            Calls.Call call = new Calls.Call(caller.getUUID(), shown, hidden, number, target, null);
                            call.via = via;
                            call.legs.put(caller.getUUID(), new Calls.Leg(call, caller.getUUID(), shown, hidden, via));
                            call.invites.put(target, new Calls.Invite(target, caller.getUUID(), shown, hidden));
                            CALLS.put(caller.getUUID(), call);
                            CALLS.put(target, call);
                            refresh(server, call);
                            send(server, call);
                        }
                    }
                }
            }
        }
    }

    private static void dialService(ServerPlayer caller, PhoneData.Profile me, Services.Service service, @Nullable Services.Service via) {
        MinecraftServer server = caller.level().getServer();
        PhoneData data = PhoneData.get(server);
        List<ServerPlayer> duty = new ArrayList<>();

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p != caller && Services.onDuty(p, service) && !PhoneService.lacksPhone(p) && !busy(p.getUUID())) {
                duty.add(p);
            }
        }

        if (duty.isEmpty()) {
            PhoneService.log(server, caller.getUUID(), caller.getUUID(), service.number(), 0, 0, false);
            Net.toPlayer(caller, CallPacket.ended(service.number(), Calls.End.NO_SERVICE));
        } else {
            String shown = via != null ? via.number() : me.number;
            boolean hidden = via == null && me.hidden;
            Calls.Call call = new Calls.Call(caller.getUUID(), shown, hidden, service.number(), null, service);
            call.via = via;
            call.legs.put(caller.getUUID(), new Calls.Leg(call, caller.getUUID(), shown, hidden, via));
            CALLS.put(caller.getUUID(), call);

            for (ServerPlayer px : duty) {
                data.join(px);
                call.invites.put(px.getUUID(), new Calls.Invite(px.getUUID(), caller.getUUID(), shown, false));
                CALLS.put(px.getUUID(), call);
            }

            refresh(server, call);
            send(server, call);
        }
    }

    private static void dialGroup(ServerPlayer caller, PhoneData.Profile me, String thread) {
        MinecraftServer server = caller.level().getServer();
        PhoneData data = PhoneData.get(server);
        PhoneData.Chat chat = data.resolve(caller.getUUID(), thread);
        if (chat != null && chat.isGroup()) {
            Calls.Call ongoing = ongoing(thread);
            if (ongoing != null) {
                rejoin(server, ongoing, caller, me);
            } else {
                List<ServerPlayer> reach = new ArrayList<>();
                int room = (Integer)PhoneConfig.MAX_CALL.get() - 1;

                for (UUID id : chat.members) {
                    if (!id.equals(caller.getUUID()) && reach.size() < room) {
                        ServerPlayer p = server.getPlayerList().getPlayer(id);
                        if (p != null && !PhoneService.lacksPhone(p) && !busy(id) && !data.profile(id).blocked.contains(me.number)) {
                            reach.add(p);
                        }
                    }
                }

                if (reach.isEmpty()) {
                    PhoneService.log(server, caller.getUUID(), caller.getUUID(), thread, 0, 0, false);
                    Net.toPlayer(caller, CallPacket.ended(thread, Calls.End.UNREACHABLE));
                } else {
                    Calls.Call call = new Calls.Call(caller.getUUID(), me.number, false, thread, null, null);
                    call.thread = thread;
                    call.title = chat.name;
                    call.legs.put(caller.getUUID(), new Calls.Leg(call, caller.getUUID(), me.number, false));
                    CALLS.put(caller.getUUID(), call);

                    for (ServerPlayer p : reach) {
                        data.join(p);
                        call.invites.put(p.getUUID(), new Calls.Invite(p.getUUID(), caller.getUUID(), me.number, false));
                        CALLS.put(p.getUUID(), call);
                    }

                    refresh(server, call);
                    send(server, call);
                }
            }
        } else {
            Net.toPlayer(caller, CallPacket.ended(thread, Calls.End.NO_NUMBER));
        }
    }

    @Nullable
    private static Calls.Call ongoing(String thread) {
        for (Calls.Call call : CALLS.values()) {
            if (thread.equals(call.thread) && !call.legs.isEmpty()) {
                return call;
            }
        }

        return null;
    }

    private static void rejoin(MinecraftServer server, Calls.Call call, ServerPlayer player, PhoneData.Profile me) {
        if (call.legs.size() + call.invites.size() >= (Integer)PhoneConfig.MAX_CALL.get()) {
            Net.toPlayer(player, CallPacket.ended(call.dialed, Calls.End.BUSY));
            PhoneService.notice(player, "isaacphone.notice.call_full");
        } else {
            UUID id = player.getUUID();
            Calls.Leg leg = new Calls.Leg(call, id, me.number, false);
            long now = System.currentTimeMillis();
            leg.joined = now;
            call.legs.put(id, leg);
            CALLS.put(id, call);
            boolean joining = call.live;
            if (!call.live) {
                call.live = true;
                call.started = now;

                for (Calls.Leg l : call.legs.values()) {
                    if (l.joined == 0L) {
                        l.joined = now;
                    }
                }
            }

            refresh(server, call);
            send(server, call);
            if (joining) {
                announce(server, call, leg, 0);
            }
        }
    }

    public static void add(ServerPlayer player, String raw) {
        MinecraftServer server = player.level().getServer();
        UUID id = player.getUUID();
        Calls.Call call = CALLS.get(id);
        Calls.Leg me = call == null ? null : call.legs.get(id);
        if (me != null && call.live) {
            if (PhoneData.get(server).profile(id).muted()) {
                PhoneService.notice(player, "isaacphone.notice.muted");
            } else if (call.service == null && call.via == null) {
                if (call.legs.size() + call.invites.size() >= (Integer)PhoneConfig.MAX_CALL.get()) {
                    PhoneService.notice(player, "isaacphone.notice.call_full");
                } else {
                    String number = Numbers.clean(raw);
                    PhoneData data = PhoneData.get(server);
                    UUID target = data.owner(number);
                    if (target == null) {
                        PhoneService.notice(player, "isaacphone.notice.no_number");
                    } else if (!call.legs.containsKey(target) && !call.invites.containsKey(target)) {
                        ServerPlayer other = server.getPlayerList().getPlayer(target);
                        if (other == null || PhoneService.lacksPhone(other) || data.profile(target).blocked.contains(me.number)) {
                            PhoneService.notice(player, "isaacphone.notice.unreachable");
                        } else if (busy(target)) {
                            PhoneService.notice(player, "isaacphone.notice.busy");
                        } else {
                            call.invites.put(target, new Calls.Invite(target, id, me.number, me.hidden));
                            CALLS.put(target, call);
                            refresh(server, call);
                            send(server, call);
                        }
                    } else {
                        PhoneService.notice(player, "isaacphone.notice.already_in");
                    }
                }
            } else {
                PhoneService.notice(player, "isaacphone.notice.no_add");
            }
        }
    }

    public static void answer(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        UUID id = player.getUUID();
        Calls.Call call = CALLS.get(id);
        if (call != null && call.invites.containsKey(id)) {
            if (PhoneService.lacksPhone(player)) {
                Net.toPlayer(player, new NoticePacket("isaacphone.notice.no_phone"));
            } else {
                call.invites.remove(id);
                PhoneData.Profile me = PhoneData.get(server).join(player);
                Calls.Leg leg = new Calls.Leg(call, id, me.number, me.hidden);
                call.legs.put(id, leg);
                long now = System.currentTimeMillis();
                leg.joined = now;
                if (call.service != null) {
                    for (UUID other : new ArrayList<>(call.invites.keySet())) {
                        cancel(server, call, other, Calls.End.TAKEN, false);
                    }
                }

                boolean joining = call.live;
                if (!call.live) {
                    call.live = true;
                    call.started = now;

                    for (Calls.Leg l : call.legs.values()) {
                        if (l.joined == 0L) {
                            l.joined = now;
                        }
                    }
                }

                refresh(server, call);
                send(server, call);
                if (joining) {
                    announce(server, call, leg, 0);
                }
            }
        }
    }

    public static void decline(ServerPlayer player) {
        Calls.Call call = CALLS.get(player.getUUID());
        if (call != null && call.invites.containsKey(player.getUUID())) {
            cancel(player.level().getServer(), call, player.getUUID(), Calls.End.HUNG_UP, true);
            settle(player.level().getServer(), call, Calls.End.DECLINED);
        }
    }

    public static void hangUp(ServerPlayer player) {
        UUID id = player.getUUID();
        Calls.Call call = CALLS.get(id);
        if (call != null) {
            if (call.invites.containsKey(id)) {
                decline(player);
            } else {
                drop(player.level().getServer(), call, id, Calls.End.HUNG_UP, Calls.End.HUNG_UP);
            }
        }
    }

    public static void mic(ServerPlayer player, int mode) {
        Calls.Call call = CALLS.get(player.getUUID());
        Calls.Leg leg = call == null ? null : call.legs.get(player.getUUID());
        if (leg != null && mode >= 0 && mode <= 2) {
            leg.mic = mode;
            refresh(player.level().getServer(), call);
            send(player.level().getServer(), call);
        }
    }

    public static void output(ServerPlayer player, int mode) {
        Calls.Call call = CALLS.get(player.getUUID());
        Calls.Leg leg = call == null ? null : call.legs.get(player.getUUID());
        if (leg != null && mode >= 0 && mode <= 2) {
            leg.out = mode;
            refresh(player.level().getServer(), call);
            send(player.level().getServer(), call);
        }
    }

    public static void leave(ServerPlayer player) {
        UUID id = player.getUUID();
        Calls.Call call = CALLS.get(id);
        if (call != null) {
            if (call.invites.containsKey(id)) {
                cancel(player.level().getServer(), call, id, Calls.End.NONE, true);
                settle(player.level().getServer(), call, Calls.End.UNREACHABLE);
            } else {
                drop(player.level().getServer(), call, id, Calls.End.NONE, Calls.End.LOST);
            }
        }
    }

    public static void tick(MinecraftServer server) {
        if (!CALLS.isEmpty()) {
            clock++;
            int ring = (Integer)PhoneConfig.RING_SECONDS.get() * 20;
            long now = System.currentTimeMillis();
            if (clock % 2 == 0) {
                Voice.tick();
            }

            for (Calls.Call call : new LinkedHashSet<>(CALLS.values())) {
                boolean expired = false;

                for (Calls.Invite invite : new ArrayList<>(call.invites.values())) {
                    if (++invite.ticks >= ring) {
                        cancel(server, call, invite.id, Calls.End.MISSED, true);
                        expired = true;
                    }
                }

                if (!expired || !settle(server, call, Calls.End.NO_ANSWER)) {
                    if (clock % 2 == 0) {
                        if (call.live) {
                            talk(server, call, now);
                            lines(server, call);
                        }

                        Videos.poses(server, call);
                    }

                    if (clock % 10 == 0) {
                        boolean changed = false;

                        for (UUID id : new ArrayList<>(call.invites.keySet())) {
                            ServerPlayer p = server.getPlayerList().getPlayer(id);
                            if (p == null || PhoneService.lacksPhone(p)) {
                                cancel(server, call, id, Calls.End.NONE, true);
                                changed = true;
                            }
                        }

                        if (!changed || !settle(server, call, Calls.End.UNREACHABLE)) {
                            for (Calls.Leg leg : new ArrayList<>(call.legs.values())) {
                                ServerPlayer p = server.getPlayerList().getPlayer(leg.id);
                                if (p == null || PhoneService.lacksPhone(p)) {
                                    drop(server, call, leg.id, Calls.End.LOST, Calls.End.LOST);
                                }
                            }

                            if (CALLS.containsValue(call)) {
                                boolean voice = false;

                                for (Calls.Leg legx : call.legs.values()) {
                                    boolean ready = Voice.hasVoice(legx.id);
                                    voice |= ready != legx.voice;
                                    legx.voice = ready;
                                }

                                if (call.live) {
                                    refresh(server, call);
                                }

                                if (voice) {
                                    send(server, call);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static void reset() {
        CALLS.clear();
        Voice.reset();
    }

    private static boolean settle(MinecraftServer server, Calls.Call call, Calls.End reason) {
        if (call.live) {
            send(server, call);
            return false;
        } else if (!call.invites.isEmpty()) {
            send(server, call);
            return false;
        } else {
            drop(server, call, call.owner, call.service != null && reason == Calls.End.DECLINED ? Calls.End.NO_ANSWER : reason, Calls.End.NONE);
            return true;
        }
    }

    private static void cancel(MinecraftServer server, Calls.Call call, UUID id, Calls.End end, boolean log) {
        Calls.Invite invite = call.invites.remove(id);
        if (invite != null) {
            CALLS.remove(id, call);
            if (log) {
                int kind = end == Calls.End.HUNG_UP ? 3 : 2;
                String number = call.thread != null ? call.thread : (call.service != null ? call.ownerNumber : (invite.byHidden ? "" : invite.byNumber));
                PhoneService.log(server, id, invite.by, number, kind, 0, call.thread == null && call.service == null && invite.byHidden);
            }

            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && end != Calls.End.NONE) {
                String shown = call.thread != null ? call.thread : (call.service != null ? call.service.number() : invite.byNumber);
                Net.toPlayer(p, CallPacket.ended(shown, end));
            }
        }
    }

    private static void drop(MinecraftServer server, Calls.Call call, UUID id, Calls.End mine, Calls.End others) {
        Calls.Leg leg = call.legs.remove(id);
        if (leg != null) {
            CALLS.remove(id, call);
            Voice.unlink(id);
            record(server, call, leg);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && mine != Calls.End.NONE) {
                Net.toPlayer(p, CallPacket.ended(shownNumber(call, id), mine));
            }

            if (call.live && call.legs.size() >= 2) {
                refresh(server, call);
                send(server, call);
                announce(server, call, leg, 1);
            } else {
                for (UUID invite : new ArrayList<>(call.invites.keySet())) {
                    cancel(server, call, invite, Calls.End.MISSED, true);
                }

                for (Calls.Leg rest : new ArrayList<>(call.legs.values())) {
                    drop(server, call, rest.id, others == Calls.End.LOST ? Calls.End.LOST : Calls.End.HUNG_UP, Calls.End.NONE);
                }
            }
        }
    }

    private static String shownNumber(Calls.Call call, UUID viewer) {
        if (call.thread != null) {
            return call.thread;
        } else if (call.service != null) {
            return call.service.number();
        } else if (viewer.equals(call.owner)) {
            return call.dialed;
        } else {
            return call.ownerHidden ? "" : call.ownerNumber;
        }
    }

    private static void record(MinecraftServer server, Calls.Call call, Calls.Leg leg) {
        int seconds = call.live && leg.joined > 0L ? (int)((System.currentTimeMillis() - leg.joined) / 1000L) : 0;
        if (leg.id.equals(call.owner)) {
            UUID other = call.target != null ? call.target : call.owner;
            PhoneService.log(server, leg.id, other, call.dialed, 0, seconds, false);
        } else if (call.thread != null) {
            PhoneService.log(server, leg.id, call.owner, call.thread, 1, seconds, false);
        } else {
            boolean hidden = call.service == null && call.ownerHidden;
            PhoneService.log(server, leg.id, call.owner, hidden ? "" : call.ownerNumber, 1, seconds, hidden);
        }
    }

    private static void refresh(MinecraftServer server, Calls.Call call) {
        if (call.live) {
            List<ServerPlayer> online = new ArrayList<>();
            Voice.Line line = new Voice.Line(new HashSet<>(), new HashSet<>(), new HashSet<>(), new HashSet<>());

            for (Calls.Leg leg : call.legs.values()) {
                ServerPlayer p = server.getPlayerList().getPlayer(leg.id);
                if (p != null) {
                    online.add(p);
                    if (leg.mic == 1) {
                        line.muted().add(leg.id);
                    }

                    if (leg.mic == 2) {
                        line.room().add(leg.id);
                    }

                    if (leg.out == 2) {
                        line.loud().add(leg.id);
                    }

                    if (leg.out == 1) {
                        line.deaf().add(leg.id);
                    }
                }
            }

            Voice.link(online, line);
        }
    }

    private static void talk(MinecraftServer server, Calls.Call call, long now) {
        int mask = 0;

        for (Calls.Leg leg : call.legs.values()) {
            if (Voice.talking(leg.id, now)) {
                mask |= 1 << leg.slot;
            }
        }

        if (mask != call.talking) {
            call.talking = mask;
            TalkPacket packet = new TalkPacket(mask);

            for (Calls.Leg legx : call.legs.values()) {
                ServerPlayer p = server.getPlayerList().getPlayer(legx.id);
                if (p != null) {
                    Net.toPlayer(p, packet);
                }
            }
        }
    }

    public static void ringing(ServerPlayer player, int tone) {
        Calls.Call call = CALLS.get(player.getUUID());
        Calls.Invite invite = call == null ? null : call.invites.get(player.getUUID());
        if (invite != null && tone >= 0 && tone <= 15 && invite.ticks - invite.rang >= 20) {
            invite.rang = invite.ticks;
            RingPacket packet = new RingPacket(player.getId(), tone);

            for (ServerPlayer p : player.level().players()) {
                if (p != player && p.distanceToSqr(player) <= 256.0) {
                    Net.toPlayer(p, packet);
                }
            }
        }
    }

    private static void lines(MinecraftServer server, Calls.Call call) {
        for (Calls.Leg leg : call.legs.values()) {
            ServerPlayer p = server.getPlayerList().getPlayer(leg.id);
            if (p != null) {
                int near = 0;

                for (Calls.Leg other : call.legs.values()) {
                    if (other != leg && other.voice && Voice.close(other.id, leg.id)) {
                        near |= 1 << other.slot;
                    }
                }

                List<LinePacket.Level> changed = new ArrayList<>();
                Voice.keyed(leg.id).forEach((key, level) -> {
                    if (!level.equals(leg.levels.put(key, level))) {
                        changed.add(new LinePacket.Level(key, level));
                    }
                });
                if (near != leg.near || !changed.isEmpty()) {
                    leg.near = near;
                    Net.toPlayer(p, new LinePacket(near, changed));
                }
            }
        }
    }

    private static void announce(MinecraftServer server, Calls.Call call, Calls.Leg who, int kind) {
        PhoneData data = PhoneData.get(server);
        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();

        for (Calls.Leg leg : call.legs.values()) {
            if (!leg.id.equals(who.id)) {
                ServerPlayer p = server.getPlayerList().getPlayer(leg.id);
                if (p != null) {
                    CallPacket.Member member = member(
                        data, data.profile(leg.id), dir, call, who.id, who.number, who.hidden, false, who.voice, who.slot, who.via, 0
                    );
                    Net.toPlayer(p, new CallEventPacket(kind, member));
                }
            }
        }
    }

    static void send(MinecraftServer server, Calls.Call call) {
        Set<UUID> everyone = new LinkedHashSet<>(call.legs.keySet());
        everyone.addAll(call.invites.keySet());

        for (UUID id : everyone) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                Net.toPlayer(player, packetFor(server, call, id));
            }
        }
    }

    static void resend(ServerPlayer player) {
        Calls.Call call = CALLS.get(player.getUUID());
        if (call != null) {
            Net.toPlayer(player, packetFor(player.level().getServer(), call, player.getUUID()));
        }
    }

    private static CallPacket.Member member(
        PhoneData data,
        PhoneData.Profile viewer,
        boolean dir,
        Calls.Call call,
        UUID id,
        String number,
        boolean hidden,
        boolean ringing,
        boolean voice,
        int slot,
        @Nullable Services.Service via,
        int video
    ) {
        if (via != null) {
            return new CallPacket.Member(via.number(), via.name(), null, ringing, voice, slot, video);
        } else {
            boolean reveal = !hidden || call.service != null && id.equals(call.owner);
            String shown = reveal ? number : "";
            UUID face = reveal && PhoneService.reveal(viewer, dir, number) ? id : null;
            return new CallPacket.Member(shown, reveal && dir ? data.nameOf(id) : null, face, ringing, voice, slot, video);
        }
    }

    private static CallPacket packetFor(MinecraftServer server, Calls.Call call, UUID viewer) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Profile me = data.profile(viewer);
        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
        List<CallPacket.Member> members = new ArrayList<>();

        for (Calls.Leg leg : call.legs.values()) {
            if (!leg.id.equals(viewer)) {
                members.add(member(data, me, dir, call, leg.id, leg.number, leg.hidden, false, leg.voice, leg.slot, leg.via, leg.video));
            }
        }

        for (Calls.Invite invite : call.invites.values()) {
            if (!invite.id.equals(viewer)) {
                members.add(member(data, me, dir, call, invite.id, data.numberOf(invite.id), false, true, false, -1, null, 0));
            }
        }

        Calls.State state = call.invites.containsKey(viewer) ? Calls.State.INCOMING : (call.live ? Calls.State.LIVE : Calls.State.OUTGOING);
        Calls.Leg mine = call.legs.get(viewer);
        String service = call.service == null ? null : call.service.name();
        CallPacket.Member primary;
        if (call.thread != null) {
            primary = new CallPacket.Member(call.thread, call.title, null, false, true, -1, 0);
        } else if (call.service != null && viewer.equals(call.owner)) {
            primary = new CallPacket.Member(call.service.number(), call.service.name(), null, false, true, -1, 0);
        } else if (state == Calls.State.INCOMING) {
            Calls.Invite invitex = call.invites.get(viewer);
            Calls.Leg by = call.legs.get(invitex.by);
            primary = by != null
                ? member(data, me, dir, call, by.id, by.number, by.hidden, false, by.voice, by.slot, by.via, by.video)
                : member(
                    data, me, dir, call, invitex.by, invitex.byNumber, invitex.byHidden, false, false, -1, invitex.by.equals(call.owner) ? call.via : null, 0
                );
        } else if (call.target != null && members.size() == 1) {
            primary = members.get(0);
        } else {
            primary = members.isEmpty() ? new CallPacket.Member("", null, null, false, false, -1, 0) : members.get(0);
        }

        boolean peerVoice = true;

        for (Calls.Leg legx : call.legs.values()) {
            if (!legx.id.equals(viewer) && !legx.voice) {
                peerVoice = false;
            }
        }

        long elapsed = call.live && mine != null && mine.joined > 0L ? System.currentTimeMillis() - call.started : 0L;
        String via = call.via == null ? null : call.via.name();
        return new CallPacket(
            state,
            primary.number(),
            primary.label(),
            primary.id(),
            elapsed,
            mine != null ? mine.mic : 0,
            mine != null ? mine.out : 0,
            mine != null ? mine.voice || Voice.hasVoice(viewer) : Voice.hasVoice(viewer),
            peerVoice,
            Calls.End.NONE,
            service,
            members,
            call.title,
            mine != null ? mine.slot : -1,
            call.talking,
            via,
            mine != null ? mine.video : 0
        );
    }

    private Calls() {
    }

    static final class Call {
        final UUID owner;
        final String ownerNumber;
        final boolean ownerHidden;
        final String dialed;
        @Nullable
        final UUID target;
        @Nullable
        final Services.Service service;
        @Nullable
        Services.Service via;
        final Map<UUID, Calls.Leg> legs = new LinkedHashMap<>();
        final Map<UUID, Calls.Invite> invites = new LinkedHashMap<>();
        @Nullable
        String thread;
        @Nullable
        String title;
        boolean live;
        long started;
        int talking;

        Call(UUID owner, String ownerNumber, boolean ownerHidden, String dialed, @Nullable UUID target, @Nullable Services.Service service) {
            this.owner = owner;
            this.ownerNumber = ownerNumber;
            this.ownerHidden = ownerHidden;
            this.dialed = dialed;
            this.target = target;
            this.service = service;
        }
    }

    public static enum End {
        NONE,
        HUNG_UP,
        DECLINED,
        NO_ANSWER,
        MISSED,
        BUSY,
        UNREACHABLE,
        NO_NUMBER,
        SELF,
        NO_PHONE,
        LOST,
        NO_SERVICE,
        TAKEN,
        SENT,
        LEFT_BEHIND;
    }

    static final class Invite {
        final UUID id;
        final UUID by;
        final String byNumber;
        final boolean byHidden;
        int ticks;
        int rang = -100;

        Invite(UUID id, UUID by, String byNumber, boolean byHidden) {
            this.id = id;
            this.by = by;
            this.byNumber = byNumber;
            this.byHidden = byHidden;
        }
    }

    static final class Leg {
        final UUID id;
        final String number;
        final boolean hidden;
        @Nullable
        final Services.Service via;
        final int slot;
        long joined;
        int mic;
        int out;
        boolean voice;
        int near;
        int video;
        int pose = -1;
        long frameAt;
        long backdropAt;
        long reactAt;
        final Map<UUID, Float> levels = new HashMap<>();

        Leg(Calls.Call call, UUID id, String number, boolean hidden) {
            this(call, id, number, hidden, null);
        }

        Leg(Calls.Call call, UUID id, String number, boolean hidden, @Nullable Services.Service via) {
            this.id = id;
            this.number = number;
            this.hidden = hidden;
            this.via = via;
            this.slot = free(call);
            this.voice = Voice.hasVoice(id);
        }

        private static int free(Calls.Call call) {
            int used = 0;

            for (Calls.Leg leg : call.legs.values()) {
                used |= 1 << leg.slot;
            }

            for (int i = 0; i < 31; i++) {
                if ((used & 1 << i) == 0) {
                    return i;
                }
            }

            return 31;
        }
    }

    public static enum State {
        IDLE,
        OUTGOING,
        INCOMING,
        LIVE,
        ENDED,
        RECORDING;
    }
}
