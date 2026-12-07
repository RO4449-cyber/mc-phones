package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.AdminPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import com.isacc.phone.SimpleConfig.BooleanValue;
import com.isacc.phone.SimpleConfig.ConfigValue;
import com.isacc.phone.SimpleConfig.IntValue;
import org.jetbrains.annotations.Nullable;

public final class Admin {
    private static final long SAVE_DELAY = 1000L;
    private static final int PLAYERS = 300;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static long changedAt;
    private static final Pattern UUID_TEXT = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final List<Admin.Entry> ENTRIES = List.of(
        new Admin.Entry("requirePhoneItem", 0, PhoneConfig.NEED_PHONE, 0),
        new Admin.Entry("onlinePlayerList", 0, PhoneConfig.DIRECTORY, 0),
        new Admin.Entry("ringSeconds", 0, PhoneConfig.RING_SECONDS, 0),
        new Admin.Entry("allowGames", 0, PhoneConfig.GAMES, 0),
        new Admin.Entry("maxCallSize", 1, PhoneConfig.MAX_CALL, 0),
        new Admin.Entry("roomMicRange", 1, PhoneConfig.ROOM_RANGE, 0),
        new Admin.Entry("voicemailSeconds", 1, PhoneConfig.VOICEMAIL_SECONDS, 0),
        new Admin.Entry("voicemailsPerPlayer", 1, PhoneConfig.VOICEMAILS, 0),
        new Admin.Entry("allowVideo", 1, PhoneConfig.VIDEO, 0),
        new Admin.Entry("videoFps", 1, PhoneConfig.VIDEO_FPS, 0),
        new Admin.Entry("videoFrameKB", 1, PhoneConfig.VIDEO_KB, 0),
        new Admin.Entry("messagesPerChat", 2, PhoneConfig.CHAT_LIMIT, 0),
        new Admin.Entry("maxGroupSize", 2, PhoneConfig.GROUP_SIZE, 0),
        new Admin.Entry("voiceMessageSeconds", 2, PhoneConfig.NOTE_SECONDS, 0),
        new Admin.Entry("shareLocation", 2, PhoneConfig.PLACES, 0),
        new Admin.Entry("logMessages", 2, PhoneConfig.LOG_MESSAGES, 0),
        new Admin.Entry("messageBurst", 3, PhoneConfig.BURST, 0),
        new Admin.Entry("messagesPerMinute", 3, PhoneConfig.PER_MINUTE, 0),
        new Admin.Entry("blockLinks", 3, PhoneConfig.BLOCK_LINKS, 0),
        new Admin.Entry("bannedWords", 3, PhoneConfig.BANNED_WORDS, 200),
        new Admin.Entry("pinkBird", 4, PhoneConfig.BIRD, 0),
        new Admin.Entry("allowImages", 4, PhoneConfig.IMAGES, 0),
        new Admin.Entry("maxImageKB", 4, PhoneConfig.IMAGE_KB, 0),
        new Admin.Entry("postsKept", 4, PhoneConfig.POSTS, 0),
        new Admin.Entry("uploadsPerHour", 4, PhoneConfig.UPLOADS, 0),
        new Admin.Entry("admins", 5, PhoneConfig.ADMINS, 50)
    );

    public static boolean allowed(ServerPlayer player) {
        return listed(player.getGameProfile().name(), player.getUUID());
    }

    public static boolean listed(String name, UUID id) {
        for (String entry : PhoneConfig.ADMINS.get()) {
            String s = entry.trim();
            if (s.equalsIgnoreCase(name) || s.equalsIgnoreCase(id.toString())) {
                return true;
            }
        }

        return false;
    }

    private static boolean check(ServerPlayer player) {
        if (allowed(player)) {
            return true;
        } else {
            PhoneService.notice(player, "isaacphone.notice.not_admin");
            return false;
        }
    }

    public static void open(ServerPlayer player) {
        if (check(player)) {
            Net.toPlayer(player, snapshot(player.level().getServer()));
        }
    }

    public static AdminPacket snapshot(MinecraftServer server) {
        List<AdminPacket.Setting> settings = new ArrayList<>();

        for (Admin.Entry e : ENTRIES) {
            settings.add(setting(e));
        }

        PhoneData data = PhoneData.get(server);
        List<AdminPacket.Report> reports = new ArrayList<>();
        List<PhoneData.Report> filed = data.reports();

        for (int i = filed.size() - 1; i >= 0 && reports.size() < 50; i--) {
            PhoneData.Report r = filed.get(i);
            reports.add(
                new AdminPacket.Report(r.id(), r.time(), data.nameOf(r.reporter()), data.nameOf(r.sender()), r.sender(), Bird.isPost(r), r.msg(), r.text())
            );
        }

        Set<UUID> online = new HashSet<>();

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            data.join(p);
            online.add(p.getUUID());
        }

        List<PhoneData.Profile> known = new ArrayList<>();

        for (PhoneData.Profile profile : data.profiles()) {
            if (!profile.name.isEmpty()) {
                known.add(profile);
            }
        }

        known.sort((a, b) -> {
            boolean ao = online.contains(a.id);
            boolean bo = online.contains(b.id);
            if (ao != bo) {
                return ao ? -1 : 1;
            } else {
                return !ao && a.seen != b.seen ? Long.compare(b.seen, a.seen) : a.name.compareToIgnoreCase(b.name);
            }
        });
        List<AdminPacket.Player> players = new ArrayList<>();

        for (int i = 0; i < known.size(); i++) {
            PhoneData.Profile profilex = known.get(i);
            if (i < 300 || profilex.muted()) {
                players.add(player(data, profilex));
            }
        }

        List<AdminPacket.Service> services = new ArrayList<>();

        for (Services.Service s : Services.all()) {
            PhoneData.Account account = data.serviceAccount(s.duty());
            UUID clash = data.owner(s.number());
            services.add(
                new AdminPacket.Service(
                    s.number(),
                    s.duty(),
                    s.name(),
                    account == null ? "" : account.user,
                    new ArrayList<>(data.staff(s.duty())),
                    clash == null ? "" : data.nameOf(clash)
                )
            );
        }

        return new AdminPacket(settings, reports, players, services);
    }

    private static AdminPacket.Player player(PhoneData data, PhoneData.Profile profile) {
        PhoneData.Account account = data.accountOf(profile.id);
        boolean photo = profile.photo > 0 || account != null && account.photo > 0;
        return new AdminPacket.Player(
            profile.id, profile.name, profile.number, profile.muted() ? profile.mutedUntil : 0L, account == null ? "" : account.user, photo, profile.seen
        );
    }

    private static AdminPacket.Setting setting(Admin.Entry e) {
        if (e.value() instanceof BooleanValue toggle) {
            return new AdminPacket.Setting(e.key(), e.group(), 0, toggle.get() ? 1 : 0, 0, 1, List.of());
        } else if (e.value() instanceof IntValue number) {
            int[] range = PhoneConfig.range(number);
            return new AdminPacket.Setting(e.key(), e.group(), 1, (Integer)number.get(), range[0], range[1], List.of());
        } else {
            List<String> list = strings(e);
            return new AdminPacket.Setting(e.key(), e.group(), 2, list.size(), 0, e.most(), list);
        }
    }

    @Nullable
    private static Admin.Entry entry(String key) {
        for (Admin.Entry e : ENTRIES) {
            if (e.key().equals(key)) {
                return e;
            }
        }

        return null;
    }

    private static List<String> strings(Admin.Entry e) {
        List<String> out = new ArrayList<>();
        Object var3 = e.value().get();
        if (var3 instanceof List) {
            for (Object o : (List)var3) {
                out.add(String.valueOf(o));
            }
        }

        return out;
    }

    public static void set(ServerPlayer player, String key, String raw) {
        if (check(player)) {
            Admin.Entry e = entry(key);
            if (e != null) {
                if (e.value() instanceof BooleanValue toggle) {
                    toggle.set(Boolean.parseBoolean(raw.trim()));
                } else {
                    if (!(e.value() instanceof IntValue number)) {
                        return;
                    }

                    int[] range = PhoneConfig.range(number);
                    int value = PhoneService.id(raw);
                    if (value < 0) {
                        return;
                    }

                    number.set(Mth.clamp(value, range[0], range[1]));
                }

                saved(player, key);
            }
        }
    }

    public static void add(ServerPlayer player, String key, String raw) {
        if (check(player)) {
            Admin.Entry e = entry(key);
            if (e != null && e.most() != 0) {
                String item = item(key, raw);
                if (item == null) {
                    PhoneService.notice(player, "isaacphone.notice.admin_bad");
                } else {
                    List<String> list = strings(e);
                    if (!list.stream().anyMatch(s -> s.equalsIgnoreCase(item))) {
                        if (list.size() >= e.most()) {
                            PhoneService.notice(player, "isaacphone.notice.admin_full");
                        } else {
                            list.add(item);
                            store(e, list);
                            saved(player, key);
                        }
                    }
                }
            }
        }
    }

    public static void remove(ServerPlayer player, String key, String raw) {
        if (check(player)) {
            Admin.Entry e = entry(key);
            if (e != null && e.most() != 0) {
                String item = raw.trim();
                if (!key.equals("admins") || !item.equalsIgnoreCase(player.getGameProfile().name()) && !item.equalsIgnoreCase(player.getStringUUID())) {
                    List<String> list = strings(e);
                    if (list.removeIf(s -> s.trim().equalsIgnoreCase(item))) {
                        store(e, list);
                        saved(player, key);
                    }
                } else {
                    PhoneService.notice(player, "isaacphone.notice.admin_self");
                }
            }
        }
    }

    @Nullable
    static String item(String key, String raw) {
        String s = raw.trim();

        return switch (key) {
            case "bannedWords" -> !s.isEmpty() && s.length() <= 32 ? s : null;
            case "admins" -> !NAME.matcher(s).matches() && !UUID_TEXT.matcher(s).matches() ? null : s;
            default -> null;
        };
    }

    private static void store(Admin.Entry e, List<String> list) {
        ((ConfigValue<List<? extends String>>)e.value()).set(list);
    }

    private static void saved(ServerPlayer player, String key) {
        touch();
        IsaacPhone.LOG.info("[phone] {} changed {} from the Admin app", player.getGameProfile().name(), key);
        refresh(player.level().getServer(), key.equals("onlinePlayerList"));
        Net.toPlayer(player, snapshot(player.level().getServer()));
    }

    public static void touch() {
        changedAt = System.currentTimeMillis();
    }

    public static void tick() {
        if (changedAt != 0L && System.currentTimeMillis() - changedAt >= 1000L) {
            flush();
        }
    }

    public static void flush() {
        if (changedAt != 0L) {
            changedAt = 0L;
            PhoneConfig.SPEC.save();
        }
    }

    public static void refresh(MinecraftServer server, boolean sync) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            PhoneService.hello(p);
            if (sync) {
                PhoneService.sync(p);
            }
        }
    }

    public static void announce(ServerPlayer player, String from, String text) {
        if (check(player)) {
            if (News.post(player.level().getServer(), from, text)) {
                PhoneService.notice(player, "isaacphone.notice.announced");
            }
        }
    }

    public static void unannounce(ServerPlayer player, String raw) {
        if (check(player)) {
            News.delete(player.level().getServer(), PhoneService.id(raw));
        }
    }

    public static void mute(ServerPlayer player, String rawId, String rawMinutes) {
        if (check(player)) {
            UUID id = uuid(rawId);
            if (id != null) {
                int minutes = Mth.clamp(PhoneService.id(rawMinutes), 0, 10080);
                PhoneData data = PhoneData.get(player.level().getServer());
                data.mute(id, minutes > 0 ? System.currentTimeMillis() + minutes * 60000L : 0L);
                IsaacPhone.LOG
                    .info("[phone] {} {} {} from the Admin app", new Object[]{player.getGameProfile().name(), minutes > 0 ? "muted" : "unmuted", data.nameOf(id)});
                Net.toPlayer(player, snapshot(player.level().getServer()));
            }
        }
    }

    public static void dismiss(ServerPlayer player, String raw) {
        if (check(player)) {
            PhoneData.get(player.level().getServer()).removeReport(PhoneService.id(raw));
            Net.toPlayer(player, snapshot(player.level().getServer()));
        }
    }

    public static void clearReports(ServerPlayer player) {
        if (check(player)) {
            PhoneData.get(player.level().getServer()).clearReports();
            Net.toPlayer(player, snapshot(player.level().getServer()));
        }
    }

    public static void deletePost(ServerPlayer player, String raw) {
        if (check(player)) {
            if (!Bird.remove(player.level().getServer(), PhoneService.id(raw))) {
                PhoneService.notice(player, "isaacphone.notice.post_gone");
            }

            Net.toPlayer(player, snapshot(player.level().getServer()));
        }
    }

    public static void resetPhoto(ServerPlayer player, String raw) {
        if (check(player)) {
            UUID id = uuid(raw);
            if (id != null) {
                Images.clearPhoto(player.level().getServer(), id);
                Images.clearFace(player.level().getServer(), id);
                Bird.clearPhoto(player.level().getServer(), id);
                Net.toPlayer(player, snapshot(player.level().getServer()));
            }
        }
    }

    public static void saveService(ServerPlayer player, String rawOld, String raw) {
        if (check(player)) {
            String[] parts = raw.split("\\|", -1);
            String number = parts.length == 2 ? Numbers.clean(parts[0]) : "";
            String name = parts.length == 2 ? Messaging.label(parts[1]) : "";
            if (name.length() > 32) {
                name = name.substring(0, 32).trim();
            }

            if (Numbers.valid(number) && number.length() == parts[0].trim().replace("-", "").length() && !name.isEmpty()) {
                List<Services.Service> list = new ArrayList<>(Services.all());
                Services.Service old = rawOld.isEmpty() ? null : Services.find(Numbers.clean(rawOld));

                for (Services.Service s : list) {
                    if (s.number().equals(number) && !s.equals(old)) {
                        PhoneService.notice(player, "isaacphone.notice.service_taken");
                        return;
                    }
                }

                PhoneData data = PhoneData.get(player.level().getServer());
                if ((old == null || !old.number().equals(number)) && data.owner(number) != null) {
                    PhoneService.notice(player, "isaacphone.notice.number_player");
                } else if (old == null && list.size() >= 20) {
                    PhoneService.notice(player, "isaacphone.notice.admin_full");
                } else {
                    Services.Service made = new Services.Service(number, old != null ? old.duty() : Services.duty(name, number), name);
                    if (old != null) {
                        list.set(list.indexOf(old), made);
                    } else {
                        list.add(made);
                    }

                    Services.store(list);
                    Bird.rename(player.level().getServer(), made);
                    saved(player, "services");
                }
            } else {
                PhoneService.notice(player, "isaacphone.notice.admin_bad");
            }
        }
    }

    public static void deleteService(ServerPlayer player, String raw) {
        if (check(player)) {
            Services.Service service = Services.find(Numbers.clean(raw));
            if (service != null) {
                List<Services.Service> list = new ArrayList<>(Services.all());
                list.remove(service);
                Services.store(list);
                PhoneData.get(player.level().getServer()).dropStaff(service.duty());
                saved(player, "services");
            }
        }
    }

    public static void staff(ServerPlayer player, String rawNumber, String rawId, boolean on) {
        if (check(player)) {
            Services.Service service = Services.find(Numbers.clean(rawNumber));
            UUID id = uuid(rawId);
            PhoneData data = PhoneData.get(player.level().getServer());
            if (service != null && id != null && !data.nameOf(id).isEmpty()) {
                if (data.setStaff(service.duty(), id, on)) {
                    IsaacPhone.LOG
                        .info(
                            "[phone] {} {} {} {} from the Admin app",
                            new Object[]{player.getGameProfile().name(), on ? "put" : "took", data.nameOf(id), (on ? "on " : "off ") + service.name()}
                        );
                    ServerPlayer target = player.level().getServer().getPlayerList().getPlayer(id);
                    if (target != null) {
                        PhoneService.hello(target);
                    }
                }

                Net.toPlayer(player, snapshot(player.level().getServer()));
            }
        }
    }

    public static void number(ServerPlayer player, String rawId, String raw) {
        if (check(player)) {
            UUID id = uuid(rawId);
            String number = Numbers.clean(raw);
            if (id == null || !Numbers.valid(number) || number.length() != raw.trim().replace("-", "").length()) {
                PhoneService.notice(player, "isaacphone.notice.bad_number");
            } else if (Services.find(number) != null) {
                PhoneService.notice(player, "isaacphone.notice.number_service");
            } else if (!PhoneData.get(player.level().getServer()).setNumber(id, number)) {
                PhoneService.notice(player, "isaacphone.notice.number_taken");
            } else {
                ServerPlayer target = player.level().getServer().getPlayerList().getPlayer(id);
                if (target != null) {
                    PhoneService.hello(target);
                }

                Net.toPlayer(player, snapshot(player.level().getServer()));
            }
        }
    }

    @Nullable
    private static UUID uuid(String raw) {
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException var2) {
            return null;
        }
    }

    private Admin() {
    }

    private record Entry(String key, int group, ConfigValue<?> value, int most) {
    }
}
