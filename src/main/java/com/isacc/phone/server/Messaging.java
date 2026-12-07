package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.ChatPacket;
import com.isacc.phone.net.MessagePacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.PatchPacket;
import com.isacc.phone.net.SyncPacket;
import com.isacc.phone.net.TypingPacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Messaging {
    public static final int MAX_TEXT = 200;
    private static final Map<UUID, long[]> FLOOD = new HashMap<>();
    private static final Map<UUID, Long> TYPED = new HashMap<>();
    private static final Pattern LINK = Pattern.compile(
        "(?i)\\b(?:https?://|www\\.)\\S+|\\b[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.(?:com|net|org|gg|io|me|xyz|co|th|ly|tv|app|dev|link|site)\\b(?:/\\S*)?"
    );

    public static boolean allowed(ServerPlayer player) {
        if (PhoneService.lacksPhone(player)) {
            PhoneService.notice(player, "isaacphone.notice.no_phone");
            return false;
        } else if (PhoneData.get(player.level().getServer()).profile(player.getUUID()).muted()) {
            PhoneService.notice(player, "isaacphone.notice.muted");
            return false;
        } else {
            return true;
        }
    }

    @Nullable
    static PhoneData.Chat target(ServerPlayer player, String thread) {
        PhoneData data = PhoneData.get(player.level().getServer());
        UUID id = player.getUUID();
        if (thread.startsWith("g")) {
            PhoneData.Chat chat = data.resolve(id, thread);
            if (chat == null) {
                PhoneService.notice(player, "isaacphone.notice.no_group");
            }

            return chat;
        } else {
            UUID other = data.owner(Numbers.clean(thread));
            if (other == null) {
                PhoneService.notice(player, "isaacphone.notice.no_number");
                return null;
            } else if (other.equals(id)) {
                PhoneService.notice(player, "isaacphone.notice.self");
                return null;
            } else {
                data.join(player);
                return data.chat(id, other);
            }
        }
    }

    public static void open(ServerPlayer player, String thread) {
        PhoneData data = PhoneData.get(player.level().getServer());
        UUID id = player.getUUID();
        PhoneData.Chat chat = data.resolve(id, thread);
        if (chat == null) {
            Net.toPlayer(player, new ChatPacket(thread, null, false, List.of(), List.of()));
        } else {
            boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
            PhoneData.Profile me = data.profile(id);
            List<UUID> order = new ArrayList<>();
            if (chat.isGroup()) {
                for (UUID m : chat.members) {
                    if (!m.equals(id)) {
                        order.add(m);
                    }
                }
            } else {
                order.add(chat.other(id));
            }

            List<ChatPacket.Line> lines = new ArrayList<>();

            for (PhoneData.Msg mx : chat.visible(id)) {
                int sender = -1;
                if (!mx.from().equals(id)) {
                    sender = order.indexOf(mx.from());
                    if (sender < 0) {
                        order.add(mx.from());
                        sender = order.size() - 1;
                    }
                }

                lines.add(new ChatPacket.Line(mx.id(), sender, mx.time(), mx.kind(), render(data, dir, mx), chat.counts(mx.id()), chat.reaction(mx.id(), id)));
            }

            List<ChatPacket.Person> people = new ArrayList<>();

            for (UUID p : order) {
                people.add(person(data, me, dir, chat, p));
            }

            data.markRead(chat, id);
            Net.toPlayer(player, new ChatPacket(thread, chat.isGroup() ? chat.name : null, id.equals(chat.owner), people, lines));
        }
    }

    public static void send(ServerPlayer player, String thread, String raw) {
        if (allowed(player)) {
            String body = clean(PhoneService.tidy(raw, 200), (List<? extends String>)PhoneConfig.BANNED_WORDS.get(), (Boolean)PhoneConfig.BLOCK_LINKS.get());
            if (!body.isEmpty()) {
                if (flooding(player.getUUID())) {
                    PhoneService.notice(player, "isaacphone.notice.slow");
                } else {
                    PhoneData.Chat chat = target(player, thread);
                    if (chat != null) {
                        post(player.level().getServer(), chat, player.getUUID(), 0, body);
                    }
                }
            }
        }
    }

    public static void place(ServerPlayer player, String thread) {
        if (allowed(player)) {
            if (!(Boolean)PhoneConfig.PLACES.get()) {
                PhoneService.notice(player, "isaacphone.notice.no_places");
            } else if (flooding(player.getUUID())) {
                PhoneService.notice(player, "isaacphone.notice.slow");
            } else {
                PhoneData.Chat chat = target(player, thread);
                if (chat != null) {
                    BlockPos pos = player.blockPosition();
                    String dimension = player.level().dimension().identifier().toString();
                    String biome = player.level().getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("");
                    post(
                        player.level().getServer(),
                        chat,
                        player.getUUID(),
                        2,
                        pos.getX() + "," + pos.getY() + "," + pos.getZ() + "|" + dimension + "|" + biome
                    );
                }
            }
        }
    }

    public static void card(ServerPlayer player, String thread, String raw) {
        if (allowed(player)) {
            String number = Numbers.clean(raw);
            if (!Numbers.valid(number)) {
                PhoneService.notice(player, "isaacphone.notice.bad_number");
            } else if (flooding(player.getUUID())) {
                PhoneService.notice(player, "isaacphone.notice.slow");
            } else {
                PhoneData.Chat chat = target(player, thread);
                if (chat != null) {
                    PhoneData data = PhoneData.get(player.level().getServer());
                    PhoneData.Profile me = data.profile(player.getUUID());
                    UUID owner = data.owner(number);
                    boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
                    boolean self = number.equals(me.number);
                    String name = self ? me.name : me.contacts.getOrDefault(number, owner != null && dir ? data.nameOf(owner) : "");
                    boolean face = owner != null && (dir || self || me.contacts.containsKey(number));
                    post(player.level().getServer(), chat, player.getUUID(), 3, number + "|" + label(name) + "|" + (face ? owner.toString() : ""));
                }
            }
        }
    }

    public static void photo(ServerPlayer player, String thread, String raw) {
        if (allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Image image = data.image(PhoneService.id(raw));
            if (!Images.enabled() || image == null || !image.owner.equals(player.getUUID()) || image.kind != 4 || image.used) {
                PhoneService.notice(player, "isaacphone.notice.image_bad");
            } else if (flooding(player.getUUID())) {
                PhoneService.notice(player, "isaacphone.notice.slow");
            } else {
                PhoneData.Chat chat = target(player, thread);
                if (chat != null) {
                    image.chat = chat.key;
                    data.use(image);
                    post(player.level().getServer(), chat, player.getUUID(), 5, String.valueOf(image.id));
                }
            }
        }
    }

    public static void react(ServerPlayer player, String thread, String raw) {
        if (allowed(player)) {
            String[] parts = raw.split(":", 2);
            if (parts.length == 2) {
                int kind = PhoneService.id(parts[1]);
                if (kind >= 0 && kind < 6) {
                    PhoneData data = PhoneData.get(player.level().getServer());
                    UUID id = player.getUUID();
                    PhoneData.Chat chat = data.resolve(id, thread);
                    PhoneData.Msg msg = chat == null ? null : chat.find(PhoneService.id(parts[0]));
                    if (msg != null && msg.kind() != 4 && chat.sees(id, msg)) {
                        if (flooding(id)) {
                            PhoneService.notice(player, "isaacphone.notice.slow");
                        } else {
                            int now = data.react(chat, msg.id(), id, kind);
                            patch(player.level().getServer(), chat, msg, now, id);
                        }
                    }
                }
            }
        }
    }

    static void patch(MinecraftServer server, PhoneData.Chat chat, PhoneData.Msg msg, int react, @Nullable UUID by) {
        PhoneData data = PhoneData.get(server);
        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();
        int[] counts = chat.counts(msg.id());
        String text = render(data, dir, msg);
        String byNumber = by == null ? "" : data.numberOf(by);
        String byLabel = by != null && dir ? data.nameOf(by) : null;

        for (UUID member : chat.members) {
            ServerPlayer p = server.getPlayerList().getPlayer(member);
            if (p != null && chat.sees(member, msg)) {
                boolean toMine = by != null && msg.from().equals(member) && !by.equals(member);
                Net.toPlayer(
                    p,
                    new PatchPacket(
                        data.thread(chat, member), msg.id(), text, counts, chat.reaction(msg.id(), member), toMine ? react : -1, byNumber, byLabel, toMine
                    )
                );
            }
        }
    }

    public static void typing(ServerPlayer player, String thread) {
        UUID id = player.getUUID();
        long now = System.currentTimeMillis();
        Long last = TYPED.get(id);
        if (last == null || now - last >= 1000L) {
            TYPED.put(id, now);
            if (!PhoneService.lacksPhone(player)) {
                PhoneData data = PhoneData.get(player.level().getServer());
                PhoneData.Profile me = data.join(player);
                List<UUID> targets = new ArrayList<>();
                String shown;
                if (thread.startsWith("g")) {
                    PhoneData.Chat chat = data.resolve(id, thread);
                    if (chat == null) {
                        return;
                    }

                    for (UUID m : chat.members) {
                        if (!m.equals(id)) {
                            targets.add(m);
                        }
                    }

                    shown = thread;
                } else {
                    UUID other = data.owner(Numbers.clean(thread));
                    if (other == null || other.equals(id) || data.profile(other).blocked.contains(me.number)) {
                        return;
                    }

                    targets.add(other);
                    shown = me.number;
                }

                boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();

                for (UUID t : targets) {
                    ServerPlayer p = player.level().getServer().getPlayerList().getPlayer(t);
                    if (p != null) {
                        Net.toPlayer(p, new TypingPacket(shown, me.number, dir ? me.name : null));
                    }
                }
            }
        }
    }

    public static void read(ServerPlayer player, String thread) {
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Chat chat = data.resolve(player.getUUID(), thread);
        if (chat != null) {
            data.markRead(chat, player.getUUID());
        }
    }

    public static void clear(ServerPlayer player, String thread) {
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Chat chat = data.resolve(player.getUUID(), thread);
        if (chat != null) {
            data.clear(chat, player.getUUID());
        }

        PhoneService.sync(player);
    }

    public static void report(ServerPlayer player, String thread, String raw) {
        PhoneData data = PhoneData.get(player.level().getServer());
        UUID id = player.getUUID();
        PhoneData.Chat chat = data.resolve(id, thread);
        int msgId = PhoneService.id(raw);
        PhoneData.Msg msg = chat == null ? null : chat.find(msgId);
        if (msg != null && !msg.from().equals(id) && msg.kind() != 4 && chat.sees(id, msg)) {
            if (data.reported(id, chat.key, msgId)) {
                PhoneService.notice(player, "isaacphone.notice.already_reported");
            } else {
                String text = switch (msg.kind()) {
                    case 1 -> "[voice message]";
                    case 2 -> "[location]";
                    case 3 -> "[contact " + msg.text().split("\\|", 2)[0] + "]";
                    default -> msg.text();
                    case 5 -> "[photo #" + msg.text() + "]";
                    case 6 -> "[live location]";
                };
                data.report(id, msg.from(), chat.key, msgId, text);
                PhoneService.notice(player, "isaacphone.notice.reported");
                alert(player.level().getServer(), data.nameOf(id), data.nameOf(msg.from()), text);
            }
        }
    }

    static void alert(MinecraftServer server, String by, String of, String text) {
        IsaacPhone.LOG.info("[phone] {} reported {}: {}", new Object[]{by, of, text});
        Component alert = Component.translatable("isaacphone.report.alert", new Object[]{by, of, text});

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (Commands.LEVEL_GAMEMASTERS.check(p.permissions()) || Admin.allowed(p)) {
                p.sendSystemMessage(alert);
            }
        }
    }

    public static PhoneData.Msg post(MinecraftServer server, PhoneData.Chat chat, UUID from, int kind, String text) {
        PhoneData data = PhoneData.get(server);
        boolean blocked = !chat.isGroup() && data.profile(chat.other(from)).blocked.contains(data.numberOf(from));
        List<PhoneData.Msg> dropped = new ArrayList<>();
        PhoneData.Msg msg = data.post(chat, from, kind, text, kind != 4 && !blocked, dropped);

        for (PhoneData.Msg old : dropped) {
            if (old.kind() == 1) {
                Notes.delete(server, chat, old.id());
            } else if (old.kind() == 5) {
                Images.delete(server, PhoneService.id(old.text()));
            }
        }

        boolean dir = (Boolean)PhoneConfig.DIRECTORY.get();

        for (UUID member : chat.members) {
            if (!blocked || member.equals(from)) {
                ServerPlayer p = server.getPlayerList().getPlayer(member);
                if (p != null) {
                    Net.toPlayer(p, packet(data, dir, chat, member, msg));
                }
            }
        }

        if ((Boolean)PhoneConfig.LOG_MESSAGES.get() && kind == 0) {
            String to = chat.isGroup() ? chat.name : data.nameOf(chat.other(from));
            IsaacPhone.LOG.info("[phone] {} -> {}: {}", new Object[]{data.nameOf(from), to, text});
        }

        return msg;
    }

    static void event(MinecraftServer server, PhoneData.Chat chat, UUID actor, String event, @Nullable UUID target, String extra) {
        post(server, chat, actor, 4, event + "|" + actor + "|" + (target == null ? "" : target) + "|" + extra);
    }

    private static MessagePacket packet(PhoneData data, boolean dir, PhoneData.Chat chat, UUID viewer, PhoneData.Msg msg) {
        PhoneData.Profile me = data.profile(viewer);
        boolean mine = msg.from().equals(viewer);
        String thread = data.thread(chat, viewer);
        ChatPacket.Line line = new ChatPacket.Line(msg.id(), mine ? -1 : 0, msg.time(), msg.kind(), render(data, dir, msg));
        if (chat.isGroup()) {
            return new MessagePacket(thread, chat.name, null, mine ? null : person(data, me, dir, chat, msg.from()), mine, line);
        } else {
            UUID other = chat.other(viewer);
            String number = data.numberOf(other);
            return new MessagePacket(thread, dir ? data.nameOf(other) : null, PhoneService.reveal(me, dir, number) ? other : null, null, mine, line);
        }
    }

    static ChatPacket.Person person(PhoneData data, PhoneData.Profile viewer, boolean dir, PhoneData.Chat chat, UUID id) {
        String number = data.numberOf(id);
        return new ChatPacket.Person(
            number, dir ? data.nameOf(id) : null, PhoneService.reveal(viewer, dir, number) ? id : null, chat.members.contains(id), id.equals(chat.owner)
        );
    }

    static String render(PhoneData data, boolean dir, PhoneData.Msg m) {
        if (m.kind() != 4) {
            return m.text();
        } else {
            String[] parts = m.text().split("\\|", 4);
            StringBuilder sb = new StringBuilder(parts[0]);

            for (int i = 1; i <= 2; i++) {
                UUID who = i < parts.length ? uuid(parts[i]) : null;
                sb.append('|').append(who == null ? "" : data.numberOf(who));
                sb.append('|').append(who != null && dir ? data.nameOf(who) : "");
            }

            return sb.append('|').append(parts.length > 3 ? parts[3] : "").toString();
        }
    }

    static List<SyncPacket.Convo> convos(PhoneData data, PhoneData.Profile me, boolean dir) {
        List<SyncPacket.Convo> out = new ArrayList<>();
        UUID id = me.id;

        for (PhoneData.Chat chat : data.chatsOf(id)) {
            PhoneData.Msg last = chat.last(id);
            if (last != null) {
                boolean mine = last.from().equals(id);
                String text = render(data, dir, last);
                if (chat.isGroup()) {
                    String fromNumber = mine ? "" : data.numberOf(last.from());
                    String fromLabel = !mine && dir ? data.nameOf(last.from()) : null;
                    out.add(new SyncPacket.Convo(chat.key, chat.name, null, text, last.kind(), fromNumber, fromLabel, last.time(), mine, chat.unread(id)));
                } else {
                    UUID other = chat.other(id);
                    String number = data.numberOf(other);
                    out.add(
                        new SyncPacket.Convo(
                            number,
                            dir ? data.nameOf(other) : null,
                            PhoneService.reveal(me, dir, number) ? other : null,
                            text,
                            last.kind(),
                            "",
                            null,
                            last.time(),
                            mine,
                            chat.unread(id)
                        )
                    );
                }
            }
        }

        out.sort(Comparator.comparingLong(SyncPacket.Convo::time).reversed());
        return out;
    }

    public static String clean(String text, List<? extends String> words, boolean links) {
        String out = links ? LINK.matcher(text).replaceAll("***") : text;

        for (String word : words) {
            String w = word.trim();
            if (!w.isEmpty()) {
                Matcher m = Pattern.compile(Pattern.quote(w), 66).matcher(out);
                StringBuilder sb = new StringBuilder();

                while (m.find()) {
                    m.appendReplacement(sb, "*".repeat(m.group().length()));
                }

                m.appendTail(sb);
                out = sb.toString();
            }
        }

        return out;
    }

    static String label(String raw) {
        return clean(PhoneService.tidy(raw, 32), (List<? extends String>)PhoneConfig.BANNED_WORDS.get(), false).replace('|', '/');
    }

    static boolean flooding(UUID id) {
        long now = System.currentTimeMillis();
        int burst = (Integer)PhoneConfig.BURST.get();
        long refill = 60000L / ((Integer)PhoneConfig.PER_MINUTE.get()).intValue();
        long[] bucket = FLOOD.computeIfAbsent(id, k -> new long[]{burst, now});
        bucket[0] = Math.min((long)burst, bucket[0] + (now - bucket[1]) / refill);
        bucket[1] = now - (now - bucket[1]) % refill;
        if (bucket[0] <= 0L) {
            return true;
        } else {
            bucket[0]--;
            return false;
        }
    }

    @Nullable
    private static UUID uuid(String raw) {
        if (raw.isEmpty()) {
            return null;
        } else {
            try {
                return UUID.fromString(raw);
            } catch (IllegalArgumentException var2) {
                return null;
            }
        }
    }

    public static void forget(UUID id) {
        FLOOD.remove(id);
        TYPED.remove(id);
    }

    private Messaging() {
    }
}
