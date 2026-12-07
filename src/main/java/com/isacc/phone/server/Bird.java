package com.isacc.phone.server;

import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.BirdPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Bird {
    public static final int MAX_TEXT = 200;
    public static final int MAX_NAME = 24;
    public static final int MAX_USER = 15;
    public static final int PINS = 3;
    private static final int PAGE = 15;
    private static final String CHAT = "bird";
    private static final Pattern USER = Pattern.compile("[a-z0-9_]{3,15}");

    public static boolean enabled() {
        return (Boolean)PhoneConfig.BIRD.get();
    }

    @Nullable
    private static PhoneData.Account account(ServerPlayer player) {
        PhoneData.Account account = PhoneData.get(player.level().getServer()).accountOf(player.getUUID());
        if (account == null) {
            PhoneService.notice(player, "isaacphone.notice.bird_account");
        }

        return account;
    }

    @Nullable
    static PhoneData.Account serviceAccount(MinecraftServer server, Services.Service service) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Account account = data.serviceAccount(service.duty());
        if (account != null) {
            return account;
        } else {
            String base = service.duty().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
            if (base.length() > 12) {
                base = base.substring(0, 12);
            }

            if (base.length() < 3 || base.equals("service" + service.number())) {
                base = service.number();
            }

            String user = base;

            for (int n = 2; data.accountNamed(user) != null; n++) {
                user = base + n;
            }

            return data.createServiceAccount(service.duty(), user, service.name());
        }
    }

    static void rename(MinecraftServer server, Services.Service service) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Account account = data.serviceAccount(service.duty());
        if (account != null && !account.name.equals(service.name())) {
            data.renameAccount(account, account.user, service.name());
            changed(server, account);
        }
    }

    @Nullable
    private static Services.Service serviceOf(@Nullable PhoneData.Account account) {
        return account != null && !account.service.isEmpty() ? Services.byDuty(account.service) : null;
    }

    private static boolean manages(MinecraftServer server, UUID viewer, @Nullable PhoneData.Account account) {
        Services.Service service = serviceOf(account);
        ServerPlayer player = service == null ? null : server.getPlayerList().getPlayer(viewer);
        return player != null && Services.onDuty(player, service);
    }

    public static void post(ServerPlayer player, String head, String raw) {
        if (enabled() && Messaging.allowed(player)) {
            MinecraftServer server = player.level().getServer();
            String[] parts = head.split(":", -1);
            String as = parts.length > 2 ? parts[2] : "";
            PhoneData.Account account;
            if (as.isEmpty()) {
                account = account(player);
            } else {
                Services.Service service = Services.as(player, as);
                if (service == null) {
                    PhoneService.notice(player, "isaacphone.notice.not_staff");
                    return;
                }

                account = serviceAccount(server, service);
            }

            if (account != null) {
                UUID me = player.getUUID();
                int parent = Math.max(0, PhoneService.id(parts[0]));
                int image = parts.length > 1 ? Math.max(0, PhoneService.id(parts[1])) : 0;
                String text = Messaging.clean(
                    PhoneService.tidy(raw, 200), (List<? extends String>)PhoneConfig.BANNED_WORDS.get(), (Boolean)PhoneConfig.BLOCK_LINKS.get()
                );
                PhoneData data = PhoneData.get(server);
                PhoneData.Image picture = null;
                if (image > 0 && parent == 0) {
                    picture = data.image(image);
                    if (!Images.enabled() || picture == null || !picture.owner.equals(me) || picture.kind != 1 || picture.used) {
                        PhoneService.notice(player, "isaacphone.notice.image_bad");
                        return;
                    }
                }

                if (!text.isEmpty() || picture != null) {
                    PhoneData.Post top = parent > 0 ? data.post(parent) : null;
                    if (parent > 0 && (top == null || top.parent != 0)) {
                        PhoneService.notice(player, "isaacphone.notice.post_gone");
                    } else if (Messaging.flooding(me)) {
                        PhoneService.notice(player, "isaacphone.notice.slow");
                    } else {
                        if (picture != null) {
                            data.use(picture);
                        }

                        List<PhoneData.Post> dropped = new ArrayList<>();
                        PhoneData.Post post = data.addPost(
                            me, account.id, text, picture == null ? 0 : picture.id, parent, (Integer)PhoneConfig.POSTS.get(), dropped
                        );

                        for (PhoneData.Post old : dropped) {
                            Images.delete(server, old.image);
                            if (old.parent == 0) {
                                everyone(server, viewer -> new BirdPacket(5, old.id, false, null, List.of()));
                            }
                        }

                        if (top == null) {
                            everyone(server, viewer -> new BirdPacket(3, post.id, false, null, List.of(view(server, data, post, viewer))));
                        } else {
                            everyone(server, viewer -> new BirdPacket(4, top.id, false, null, List.of(view(server, data, top, viewer))));
                            thread(player, String.valueOf(top.id));
                            ServerPlayer author = server.getPlayerList().getPlayer(top.author);
                            if (author != null && !top.author.equals(me)) {
                                Net.toPlayer(author, new BirdPacket(6, top.id, false, null, List.of(view(server, data, post, top.author))));
                            }
                        }
                    }
                }
            }
        }
    }

    public static void feed(ServerPlayer player, String raw) {
        if (enabled()) {
            PhoneData data = PhoneData.get(player.level().getServer());
            int before = Math.max(0, PhoneService.id(raw));
            List<PhoneData.Post> page = data.feed(before, 0, 16, true);
            boolean more = page.size() > 15;
            if (more) {
                page = page.subList(0, 15);
            }

            List<PhoneData.Post> shown = new ArrayList<>();
            if (before == 0) {
                shown.addAll(data.pinned());
                data.seenPosts(player.getUUID(), data.newestPost());
            }

            shown.addAll(page);
            Net.toPlayer(player, new BirdPacket(0, before, more, null, views(player.level().getServer(), data, shown, player.getUUID())));
        }
    }

    public static void author(ServerPlayer player, String rawAccount, String rawBefore) {
        if (enabled()) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Account who = data.account(PhoneService.id(rawAccount));
            if (who != null) {
                int before = Math.max(0, PhoneService.id(rawBefore));
                List<PhoneData.Post> page = data.feed(before, who.id, 16, false);
                boolean more = page.size() > 15;
                if (more) {
                    page = page.subList(0, 15);
                }

                Net.toPlayer(player, new BirdPacket(1, before, more, card(data, who), views(player.level().getServer(), data, page, player.getUUID())));
            }
        }
    }

    public static void thread(ServerPlayer player, String raw) {
        if (enabled()) {
            PhoneData data = PhoneData.get(player.level().getServer());
            int id = PhoneService.id(raw);
            PhoneData.Post post = data.post(id);
            if (post != null && post.parent != 0) {
                post = data.post(post.parent);
            }

            if (post == null) {
                Net.toPlayer(player, new BirdPacket(5, id, false, null, List.of()));
            } else {
                List<PhoneData.Post> all = new ArrayList<>();
                all.add(post);
                all.addAll(data.replies(post.id));
                Net.toPlayer(player, new BirdPacket(2, post.id, false, null, views(player.level().getServer(), data, all, player.getUUID())));
            }
        }
    }

    public static void like(ServerPlayer player, String raw, boolean on) {
        if (enabled() && !PhoneService.lacksPhone(player) && account(player) != null) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Post post = data.post(PhoneService.id(raw));
            if (post != null) {
                data.like(post, player.getUUID(), on);
                updated(player.level().getServer(), post);
            }
        }
    }

    public static void delete(ServerPlayer player, String raw) {
        PhoneData data = PhoneData.get(player.level().getServer());
        PhoneData.Post post = data.post(PhoneService.id(raw));
        if (post != null) {
            boolean allowed = post.author.equals(player.getUUID())
                || Commands.LEVEL_GAMEMASTERS.check(player.permissions())
                || Admin.allowed(player)
                || manages(player.level().getServer(), player.getUUID(), data.account(post.account));
            if (!allowed) {
                PhoneService.notice(player, "isaacphone.notice.not_yours");
            } else {
                remove(player.level().getServer(), post.id);
            }
        }
    }

    public static void pin(ServerPlayer player, String raw, boolean on) {
        if (enabled()) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Post post = data.post(PhoneService.id(raw));
            if (post != null && post.parent == 0) {
                PhoneData.Account account = data.account(post.account);
                if (serviceOf(account) == null) {
                    PhoneService.notice(player, "isaacphone.notice.pin_official");
                } else if (!manages(player.level().getServer(), player.getUUID(), account) && !Commands.LEVEL_GAMEMASTERS.check(player.permissions()) && !Admin.allowed(player)) {
                    PhoneService.notice(player, "isaacphone.notice.not_yours");
                } else if (post.pinned > 0L != on) {
                    for (PhoneData.Post off : data.pin(post, on, 3)) {
                        updated(player.level().getServer(), off);
                    }

                    updated(player.level().getServer(), post);
                    PhoneService.notice(player, on ? "isaacphone.notice.pinned" : "isaacphone.notice.unpinned");
                }
            }
        }
    }

    public static boolean remove(MinecraftServer server, int id) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Post post = data.post(id);
        if (post == null) {
            return false;
        } else {
            for (PhoneData.Post gone : data.removePost(id)) {
                Images.delete(server, gone.image);
            }

            everyone(server, viewer -> new BirdPacket(5, id, false, null, List.of()));
            PhoneData.Post top = post.parent > 0 ? data.post(post.parent) : null;
            if (top != null) {
                updated(server, top);
            }

            return true;
        }
    }

    private static void updated(MinecraftServer server, PhoneData.Post post) {
        PhoneData data = PhoneData.get(server);
        everyone(server, viewer -> new BirdPacket(4, post.id, false, null, List.of(view(server, data, post, viewer))));
    }

    public static void signup(ServerPlayer player, String rawUser, String rawName) {
        if (enabled() && Messaging.allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            data.join(player);
            if (data.accountOf(player.getUUID()) == null) {
                String user = user(rawUser);
                if (user == null) {
                    PhoneService.notice(player, "isaacphone.notice.bird_user_bad");
                    return;
                }

                if (data.createAccount(player.getUUID(), user, name(rawName, user)) == null) {
                    PhoneService.notice(player, "isaacphone.notice.bird_user_taken");
                    return;
                }
            }

            PhoneService.sync(player);
        }
    }

    public static void profile(ServerPlayer player, String rawUser, String rawName) {
        if (Messaging.allowed(player)) {
            PhoneData.Account account = account(player);
            if (account != null) {
                String user = user(rawUser);
                if (user == null) {
                    PhoneService.notice(player, "isaacphone.notice.bird_user_bad");
                } else {
                    PhoneData data = PhoneData.get(player.level().getServer());
                    if (!data.renameAccount(account, user, name(rawName, user))) {
                        PhoneService.notice(player, "isaacphone.notice.bird_user_taken");
                    } else {
                        PhoneService.sync(player);
                        changed(player.level().getServer(), account);
                    }
                }
            }
        }
    }

    @Nullable
    static String user(String raw) {
        String user = raw.trim().toLowerCase(Locale.ROOT);
        if (user.startsWith("@")) {
            user = user.substring(1);
        }

        if (!USER.matcher(user).matches()) {
            return null;
        } else {
            return !Messaging.clean(user, (List<? extends String>)PhoneConfig.BANNED_WORDS.get(), false).equals(user) ? null : user;
        }
    }

    static String name(String raw, String user) {
        String name = Messaging.label(raw);
        if (name.length() > 24) {
            name = name.substring(0, 24).trim();
        }

        return name.isEmpty() ? user : name;
    }

    public static void setPhoto(MinecraftServer server, UUID owner, int image) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Account account = data.accountOf(owner);
        if (account == null) {
            Images.delete(server, image);
        } else {
            PhoneData.Image meta = data.image(image);
            if (meta != null) {
                data.use(meta);
            }

            int old = data.setAccountPhoto(account, image);
            if (old > 0 && old != image) {
                Images.delete(server, old);
            }

            changed(server, account);
        }
    }

    public static void clearPhoto(MinecraftServer server, UUID owner) {
        PhoneData data = PhoneData.get(server);
        PhoneData.Account account = data.accountOf(owner);
        if (account != null && account.photo != 0) {
            Images.delete(server, data.setAccountPhoto(account, 0));
            changed(server, account);
        }
    }

    private static void changed(MinecraftServer server, PhoneData.Account account) {
        BirdPacket packet = new BirdPacket(7, account.id, false, card(PhoneData.get(server), account), List.of());

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Net.toPlayer(p, packet);
        }
    }

    public static void seen(ServerPlayer player, String raw) {
        PhoneData.get(player.level().getServer()).seenPosts(player.getUUID(), PhoneService.id(raw));
    }

    public static void report(ServerPlayer player, String raw) {
        PhoneData data = PhoneData.get(player.level().getServer());
        UUID me = player.getUUID();
        PhoneData.Post post = data.post(PhoneService.id(raw));
        if (post != null && !post.author.equals(me)) {
            if (data.reported(me, "bird", post.id)) {
                PhoneService.notice(player, "isaacphone.notice.already_reported");
            } else {
                PhoneData.Account who = data.account(post.account);
                String text = "[post #" + post.id + (who == null ? "" : " @" + who.user) + "] " + post.text + (post.image > 0 ? " [photo]" : "");
                data.report(me, post.author, "bird", post.id, text);
                PhoneService.notice(player, "isaacphone.notice.reported");
                Messaging.alert(player.level().getServer(), data.nameOf(me), data.nameOf(post.author), text);
            }
        }
    }

    public static boolean isPost(PhoneData.Report report) {
        return "bird".equals(report.chat());
    }

    @Nullable
    public static BirdPacket.Account card(PhoneData data, @Nullable PhoneData.Account account) {
        return account == null
            ? null
            : new BirdPacket.Account(
                account.id, account.user, account.name, account.photo, account.created, data.postsBy(account.id), serviceOf(account) != null
            );
    }

    private static List<BirdPacket.Post> views(MinecraftServer server, PhoneData data, List<PhoneData.Post> posts, UUID viewer) {
        List<BirdPacket.Post> out = new ArrayList<>();

        for (PhoneData.Post p : posts) {
            out.add(view(server, data, p, viewer));
        }

        return out;
    }

    static BirdPacket.Post view(MinecraftServer server, PhoneData data, PhoneData.Post post, UUID viewer) {
        PhoneData.Account who = data.account(post.account);
        String user = who == null ? "" : who.user;
        String name = who == null ? "" : who.name;
        int photo = who == null ? 0 : who.photo;
        boolean official = serviceOf(who) != null;
        boolean mine = post.author.equals(viewer) || official && manages(server, viewer, who);
        return new BirdPacket.Post(
            post.id,
            post.parent,
            post.account,
            user,
            name,
            photo,
            post.time,
            post.text,
            post.image,
            post.likes.size(),
            post.likes.contains(viewer),
            post.replies,
            mine,
            official,
            post.pinned > 0L
        );
    }

    private static void everyone(MinecraftServer server, Bird.Packet packet) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Net.toPlayer(p, packet.build(p.getUUID()));
        }
    }

    private Bird() {
    }

    private interface Packet {
        BirdPacket build(UUID var1);
    }
}
