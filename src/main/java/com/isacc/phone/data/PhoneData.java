package com.isacc.phone.data;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

public class PhoneData extends SavedData {
    public static final int OUT = 0;
    public static final int IN = 1;
    public static final int MISSED = 2;
    public static final int DECLINED = 3;
    public static final int REACTIONS = 6;
    public static final int[] NO_REACTIONS = new int[0];
    private static final int CALL_LOG = 50;
    private static final int REPORTS = 100;
    private final Map<UUID, PhoneData.Profile> profiles = new HashMap<>();
    private final Map<String, UUID> owners = new HashMap<>();
    private final Map<String, PhoneData.Chat> chats = new HashMap<>();
    private final Map<UUID, Set<String>> chatIndex = new HashMap<>();
    private final List<PhoneData.Report> reports = new ArrayList<>();
    private final List<PhoneData.Post> posts = new ArrayList<>();
    private final Map<Integer, PhoneData.Image> images = new HashMap<>();
    private final Map<Integer, PhoneData.Account> accounts = new HashMap<>();
    private final Map<String, Integer> users = new HashMap<>();
    private final List<PhoneData.News> news = new ArrayList<>();
    private final Map<String, Set<UUID>> staff = new HashMap<>();
    private final List<PhoneData.ServerApp> apps = new ArrayList<>();
    private int appSeq;
    private int groupSeq;
    private int reportSeq;
    private int postSeq;
    private int imageSeq;
    private int accountSeq;
    private int newsSeq;

    public static final SavedDataType<PhoneData> TYPE = new SavedDataType<>(
        "isaacphone",
        PhoneData::new,
        CompoundTag.CODEC.xmap(PhoneData::load, data -> data.save(new CompoundTag())),
        null
    );

    public static PhoneData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static void putUuid(CompoundTag tag, String key, UUID id) {
        tag.putIntArray(key, UUIDUtil.uuidToIntArray(id));
    }

    private static boolean hasUuid(CompoundTag tag, String key) {
        return tag.getIntArray(key).map(a -> a.length == 4).orElse(false)
            || tag.getString(key).map(s -> !s.isEmpty()).orElse(false);
    }

    private static UUID getUuid(CompoundTag tag, String key) {
        var arr = tag.getIntArray(key);
        if (arr.isPresent() && arr.get().length == 4) {
            return UUIDUtil.uuidFromIntArray(arr.get());
        }
        return UUID.fromString(tag.getStringOr(key, ""));
    }

    public PhoneData.Profile profile(UUID id) {
        return this.profiles.computeIfAbsent(id, PhoneData.Profile::new);
    }

    public Collection<PhoneData.Profile> profiles() {
        return this.profiles.values();
    }

    public PhoneData.Profile join(ServerPlayer player) {
        PhoneData.Profile p = this.profile(player.getUUID());
        String name = player.getGameProfile().name();
        if (!name.equals(p.name)) {
            p.name = name;
            this.setDirty();
        }

        if (p.number.isEmpty()) {
            String number;
            do {
                number = Numbers.random(player.getRandom());
            } while (this.owners.containsKey(number));

            p.number = number;
            this.owners.put(number, p.id);
            this.setDirty();
        }

        return p;
    }

    @Nullable
    public UUID owner(String number) {
        return this.owners.get(number);
    }

    public String numberOf(UUID id) {
        PhoneData.Profile p = this.profiles.get(id);
        return p == null ? "" : p.number;
    }

    public String nameOf(UUID id) {
        PhoneData.Profile p = this.profiles.get(id);
        return p == null ? "" : p.name;
    }

    public int photoOf(UUID id) {
        PhoneData.Profile p = this.profiles.get(id);
        return p == null ? 0 : p.photo;
    }

    public int faceOf(UUID id) {
        PhoneData.Profile p = this.profiles.get(id);
        return p == null ? 0 : p.face;
    }

    public int setFace(UUID owner, int image) {
        PhoneData.Profile p = this.profile(owner);
        int old = p.face;
        p.face = image;
        this.setDirty();
        return old;
    }

    public void seen(UUID id) {
        this.profile(id).seen = System.currentTimeMillis();
        this.setDirty();
    }

    public Set<UUID> staff(String duty) {
        return this.staff.getOrDefault(duty, Set.of());
    }

    public boolean setStaff(String duty, UUID id, boolean on) {
        Set<UUID> members = this.staff.computeIfAbsent(duty, k -> new LinkedHashSet<>());
        boolean changed = on ? members.add(id) : members.remove(id);
        if (members.isEmpty()) {
            this.staff.remove(duty);
        }

        if (changed) {
            this.setDirty();
        }

        return changed;
    }

    public void dropStaff(String duty) {
        if (this.staff.remove(duty) != null) {
            this.setDirty();
        }
    }

    public boolean setNumber(UUID id, String number) {
        UUID taken = this.owners.get(number);
        if (taken != null && !taken.equals(id)) {
            return false;
        } else {
            PhoneData.Profile p = this.profile(id);
            if (!p.number.isEmpty()) {
                this.owners.remove(p.number);
            }

            p.number = number;
            this.owners.put(number, id);
            this.setDirty();
            return true;
        }
    }

    public void saveContact(UUID owner, String number, String name) {
        this.profile(owner).contacts.put(number, name);
        this.setDirty();
    }

    public void removeContact(UUID owner, String number) {
        PhoneData.Profile p = this.profile(owner);
        boolean changed = p.contacts.remove(number) != null;
        changed |= p.favorites.remove(number);
        if (changed) {
            this.setDirty();
        }
    }

    public void setBlocked(UUID owner, String number, boolean blocked) {
        PhoneData.Profile p = this.profile(owner);
        if (blocked ? p.blocked.add(number) : p.blocked.remove(number)) {
            this.setDirty();
        }
    }

    public void setFavorite(UUID owner, String number, boolean on) {
        PhoneData.Profile p = this.profile(owner);
        if (on ? p.favorites.add(number) : p.favorites.remove(number)) {
            this.setDirty();
        }
    }

    public void mute(UUID id, long until) {
        this.profile(id).mutedUntil = until;
        this.setDirty();
    }

    public PhoneData.Chat chat(UUID a, UUID b) {
        String key = key(a, b);
        PhoneData.Chat chat = this.chats.get(key);
        if (chat == null) {
            chat = new PhoneData.Chat(key, 0);
            chat.members.add(a);
            chat.members.add(b);
            this.index(chat);
        }

        return chat;
    }

    private void index(PhoneData.Chat chat) {
        this.chats.put(chat.key, chat);

        for (UUID id : chat.members) {
            this.chatIndex.computeIfAbsent(id, k -> new HashSet<>()).add(chat.key);
        }
    }

    @Nullable
    public PhoneData.Chat findChat(UUID a, UUID b) {
        return this.chats.get(key(a, b));
    }

    @Nullable
    public PhoneData.Chat group(int id) {
        return this.chats.get("g" + id);
    }

    @Nullable
    public PhoneData.Chat chatByKey(String key) {
        return this.chats.get(key);
    }

    @Nullable
    public PhoneData.Chat resolve(UUID viewer, String thread) {
        if (!thread.startsWith("g")) {
            UUID other = this.owners.get(Numbers.clean(thread));
            return other == null ? null : this.findChat(viewer, other);
        } else {
            PhoneData.Chat chat = this.chats.get(thread);
            return chat != null && chat.members.contains(viewer) ? chat : null;
        }
    }

    public String thread(PhoneData.Chat chat, UUID viewer) {
        return chat.isGroup() ? chat.key : this.numberOf(chat.other(viewer));
    }

    public PhoneData.Chat createGroup(UUID owner, String name, Collection<UUID> members) {
        this.groupSeq++;
        PhoneData.Chat chat = new PhoneData.Chat("g" + this.groupSeq, this.groupSeq);
        chat.name = name;
        chat.owner = owner;
        chat.members.add(owner);

        for (UUID id : members) {
            if (!chat.members.contains(id)) {
                chat.members.add(id);
            }
        }

        this.index(chat);
        this.setDirty();
        return chat;
    }

    public void addMember(PhoneData.Chat chat, UUID id) {
        if (!chat.members.contains(id)) {
            chat.members.add(id);
            if (!chat.msgs.isEmpty()) {
                chat.cleared.put(id, chat.msgs.get(chat.msgs.size() - 1).time());
            }

            this.chatIndex.computeIfAbsent(id, k -> new HashSet<>()).add(chat.key);
            this.setDirty();
        }
    }

    public void removeMember(PhoneData.Chat chat, UUID id) {
        if (chat.members.remove(id)) {
            chat.unread.remove(id);
            chat.cleared.remove(id);
            Set<String> keys = this.chatIndex.get(id);
            if (keys != null) {
                keys.remove(chat.key);
            }

            if (id.equals(chat.owner)) {
                chat.owner = chat.members.isEmpty() ? null : chat.members.get(0);
            }

            if (chat.members.isEmpty()) {
                this.chats.remove(chat.key);
            }

            this.setDirty();
        }
    }

    public void rename(PhoneData.Chat chat, String name) {
        chat.name = name;
        this.setDirty();
    }

    public List<PhoneData.Chat> chatsOf(UUID id) {
        Set<String> keys = this.chatIndex.get(id);
        if (keys == null) {
            return List.of();
        } else {
            List<PhoneData.Chat> list = new ArrayList<>(keys.size());

            for (String key : keys) {
                PhoneData.Chat chat = this.chats.get(key);
                if (chat != null) {
                    list.add(chat);
                }
            }

            return list;
        }
    }

    public PhoneData.Msg post(PhoneData.Chat chat, UUID from, int kind, String text, boolean notify, List<PhoneData.Msg> dropped) {
        long now = System.currentTimeMillis();
        if (!chat.msgs.isEmpty()) {
            now = Math.max(now, chat.msgs.get(chat.msgs.size() - 1).time() + 1L);
        }

        PhoneData.Msg msg = new PhoneData.Msg(chat.nextId(), from, now, kind, text);
        chat.msgs.add(msg);
        int limit = (Integer)PhoneConfig.CHAT_LIMIT.get();

        while (chat.msgs.size() > limit) {
            PhoneData.Msg old = chat.msgs.remove(0);
            chat.reactions.remove(old.id());
            dropped.add(old);
        }

        if (notify) {
            for (UUID id : chat.members) {
                if (!id.equals(from)) {
                    chat.unread.merge(id, 1, Integer::sum);
                }
            }
        }

        this.setDirty();
        return msg;
    }

    public int react(PhoneData.Chat chat, int msg, UUID who, int kind) {
        Map<UUID, Integer> map = chat.reactions.computeIfAbsent(msg, k -> new HashMap<>());
        Integer old = map.get(who);
        int now = kind >= 0 && kind < 6 && (old == null || old != kind) ? kind : -1;
        if (now < 0) {
            map.remove(who);
        } else {
            map.put(who, now);
        }

        if (map.isEmpty()) {
            chat.reactions.remove(msg);
        }

        this.setDirty();
        return now;
    }

    @Nullable
    public PhoneData.Msg rewrite(PhoneData.Chat chat, int id, String text) {
        for (int i = 0; i < chat.msgs.size(); i++) {
            PhoneData.Msg m = chat.msgs.get(i);
            if (m.id() == id) {
                PhoneData.Msg changed = new PhoneData.Msg(m.id(), m.from(), m.time(), m.kind(), text);
                chat.msgs.set(i, changed);
                this.setDirty();
                return changed;
            }
        }

        return null;
    }

    public PhoneData.Msg post(UUID from, UUID to, String text, boolean unread) {
        return this.post(this.chat(from, to), from, 0, text, unread, new ArrayList<>());
    }

    public void markRead(PhoneData.Chat chat, UUID me) {
        if (chat.unread.remove(me) != null) {
            this.setDirty();
        }
    }

    public void clear(PhoneData.Chat chat, UUID me) {
        long at = System.currentTimeMillis();
        if (!chat.msgs.isEmpty()) {
            at = Math.max(at, chat.msgs.get(chat.msgs.size() - 1).time());
        }

        chat.cleared.put(me, at);
        chat.unread.remove(me);
        this.setDirty();
    }

    public void log(UUID owner, UUID other, String number, int kind, int seconds) {
        this.log(owner, other, number, kind, seconds, false);
    }

    public void log(UUID owner, UUID other, String number, int kind, int seconds, boolean hidden) {
        PhoneData.Profile p = this.profile(owner);
        p.calls.addFirst(new PhoneData.CallLog(other, number, kind, System.currentTimeMillis(), seconds, hidden));

        while (p.calls.size() > 50) {
            p.calls.removeLast();
        }

        if (kind == 2) {
            p.missed++;
        }

        this.setDirty();
    }

    public void seenCalls(UUID owner) {
        PhoneData.Profile p = this.profile(owner);
        if (p.missed != 0) {
            p.missed = 0;
            this.setDirty();
        }
    }

    public void setHidden(UUID owner, boolean hidden) {
        PhoneData.Profile p = this.profile(owner);
        if (p.hidden != hidden) {
            p.hidden = hidden;
            this.setDirty();
        }
    }

    public PhoneData.Voicemail addVoicemail(UUID owner, UUID from, String number, int millis, int keep, List<Integer> dropped) {
        PhoneData.Profile p = this.profile(owner);
        PhoneData.Voicemail vm = new PhoneData.Voicemail(++p.voicemailSeq, from, number, System.currentTimeMillis(), millis);
        p.voicemails.add(0, vm);

        while (p.voicemails.size() > Math.max(1, keep)) {
            dropped.add(p.voicemails.remove(p.voicemails.size() - 1).id);
        }

        this.setDirty();
        return vm;
    }

    @Nullable
    public PhoneData.Voicemail voicemail(UUID owner, int id) {
        for (PhoneData.Voicemail vm : this.profile(owner).voicemails) {
            if (vm.id == id) {
                return vm;
            }
        }

        return null;
    }

    public boolean removeVoicemail(UUID owner, int id) {
        boolean removed = this.profile(owner).voicemails.removeIf(vm -> vm.id == id);
        if (removed) {
            this.setDirty();
        }

        return removed;
    }

    public void heard(UUID owner, int id) {
        PhoneData.Voicemail vm = this.voicemail(owner, id);
        if (vm != null && !vm.heard) {
            vm.heard = true;
            this.setDirty();
        }
    }

    public PhoneData.Report report(UUID reporter, UUID sender, String chat, int msg, String text) {
        PhoneData.Report report = new PhoneData.Report(++this.reportSeq, System.currentTimeMillis(), reporter, sender, chat, msg, text);
        this.reports.add(report);

        while (this.reports.size() > 100) {
            this.reports.remove(0);
        }

        this.setDirty();
        return report;
    }

    public boolean reported(UUID reporter, String chat, int msg) {
        for (PhoneData.Report r : this.reports) {
            if (r.reporter().equals(reporter) && r.chat().equals(chat) && r.msg() == msg) {
                return true;
            }
        }

        return false;
    }

    public List<PhoneData.Report> reports() {
        return this.reports;
    }

    public void clearReports() {
        if (!this.reports.isEmpty()) {
            this.reports.clear();
            this.setDirty();
        }
    }

    public void removeReport(int id) {
        if (this.reports.removeIf(r -> r.id() == id)) {
            this.setDirty();
        }
    }

    public PhoneData.Image addImage(UUID owner, int kind) {
        PhoneData.Image image = new PhoneData.Image(++this.imageSeq, owner, System.currentTimeMillis(), kind);
        this.images.put(image.id, image);
        this.setDirty();
        return image;
    }

    @Nullable
    public PhoneData.Image image(int id) {
        return this.images.get(id);
    }

    public Collection<PhoneData.Image> images() {
        return this.images.values();
    }

    public void use(PhoneData.Image image) {
        image.used = true;
        this.setDirty();
    }

    public void removeImage(int id) {
        if (this.images.remove(id) != null) {
            this.setDirty();
        }
    }

    public int setPhoto(UUID owner, int image) {
        PhoneData.Profile p = this.profile(owner);
        int old = p.photo;
        p.photo = image;
        this.setDirty();
        return old;
    }

    @Nullable
    public PhoneData.Account account(int id) {
        return this.accounts.get(id);
    }

    @Nullable
    public PhoneData.Account accountOf(UUID owner) {
        PhoneData.Profile p = this.profiles.get(owner);
        return p == null ? null : this.accounts.get(p.bird);
    }

    @Nullable
    public PhoneData.Account accountNamed(String user) {
        Integer id = this.users.get(user);
        return id == null ? null : this.accounts.get(id);
    }

    public Collection<PhoneData.Account> accounts() {
        return this.accounts.values();
    }

    @Nullable
    public PhoneData.Account createAccount(UUID owner, String user, String name) {
        if (!this.users.containsKey(user) && this.accountOf(owner) == null) {
            PhoneData.Account account = new PhoneData.Account(++this.accountSeq, owner, System.currentTimeMillis());
            account.user = user;
            account.name = name;
            this.accounts.put(account.id, account);
            this.users.put(user, account.id);
            this.profile(owner).bird = account.id;
            this.setDirty();
            return account;
        } else {
            return null;
        }
    }

    @Nullable
    public PhoneData.Account serviceAccount(String duty) {
        for (PhoneData.Account a : this.accounts.values()) {
            if (a.service.equals(duty)) {
                return a;
            }
        }

        return null;
    }

    @Nullable
    public PhoneData.Account createServiceAccount(String duty, String user, String name) {
        if (!duty.isEmpty() && !this.users.containsKey(user) && this.serviceAccount(duty) == null) {
            UUID owner = UUID.nameUUIDFromBytes(("isaacphone:service:" + duty).getBytes(StandardCharsets.UTF_8));
            PhoneData.Account account = new PhoneData.Account(++this.accountSeq, owner, System.currentTimeMillis());
            account.user = user;
            account.name = name;
            account.service = duty;
            this.accounts.put(account.id, account);
            this.users.put(user, account.id);
            this.setDirty();
            return account;
        } else {
            return null;
        }
    }

    public boolean renameAccount(PhoneData.Account account, String user, String name) {
        Integer taken = this.users.get(user);
        if (taken != null && taken != account.id) {
            return false;
        } else {
            this.users.remove(account.user);
            account.user = user;
            account.name = name;
            this.users.put(user, account.id);
            this.setDirty();
            return true;
        }
    }

    public int setAccountPhoto(PhoneData.Account account, int image) {
        int old = account.photo;
        account.photo = image;
        this.setDirty();
        return old;
    }

    public int postsBy(int account) {
        int n = 0;

        for (PhoneData.Post p : this.posts) {
            if (p.account == account && p.parent == 0) {
                n++;
            }
        }

        return n;
    }

    public List<PhoneData.ServerApp> apps() {
        return this.apps;
    }

    @Nullable
    public PhoneData.ServerApp app(int id) {
        for (PhoneData.ServerApp app : this.apps) {
            if (app.id() == id) {
                return app;
            }
        }

        return null;
    }

    public PhoneData.ServerApp saveApp(PhoneData.ServerApp app) {
        for (int i = 0; i < this.apps.size(); i++) {
            if (this.apps.get(i).id() == app.id()) {
                this.apps.set(i, app);
                this.setDirty();
                return app;
            }
        }

        PhoneData.ServerApp made = new PhoneData.ServerApp(++this.appSeq, app.name(), app.icon(), app.color(), app.title(), app.body(), app.buttons());
        this.apps.add(made);
        this.setDirty();
        return made;
    }

    public boolean removeApp(int id) {
        boolean removed = this.apps.removeIf(a -> a.id() == id);
        if (removed) {
            this.setDirty();
        }

        return removed;
    }

    public PhoneData.News addNews(String from, String text, int keep, List<PhoneData.News> dropped) {
        PhoneData.News item = new PhoneData.News(++this.newsSeq, System.currentTimeMillis(), from, text);
        this.news.add(item);

        while (this.news.size() > keep) {
            dropped.add(this.news.remove(0));
        }

        this.setDirty();
        return item;
    }

    public boolean removeNews(int id) {
        boolean removed = this.news.removeIf(n -> n.id() == id);
        if (removed) {
            this.setDirty();
        }

        return removed;
    }

    public List<PhoneData.News> news() {
        return this.news;
    }

    public void seenNews(UUID owner, int id) {
        PhoneData.Profile p = this.profile(owner);
        if (id > p.newsSeen) {
            p.newsSeen = Math.min(id, this.newsSeq);
            this.setDirty();
        }
    }

    public int unseenNews(UUID viewer) {
        int seen = this.profile(viewer).newsSeen;
        int n = 0;

        for (PhoneData.News item : this.news) {
            if (item.id() > seen) {
                n++;
            }
        }

        return n;
    }

    public void seenPosts(UUID owner, int id) {
        PhoneData.Profile p = this.profile(owner);
        if (id > p.birdSeen) {
            p.birdSeen = id;
            this.setDirty();
        }
    }

    public PhoneData.Post addPost(UUID author, int account, String text, int image, int parent, int keep, List<PhoneData.Post> dropped) {
        PhoneData.Post post = new PhoneData.Post(++this.postSeq, author, account, System.currentTimeMillis(), text, image, parent);
        this.posts.add(post);
        if (parent > 0) {
            PhoneData.Post top = this.post(parent);
            if (top != null) {
                top.replies++;
            }
        }

        int tops = 0;

        for (PhoneData.Post p : this.posts) {
            if (p.parent == 0 && p.pinned == 0L) {
                tops++;
            }
        }

        while (tops > keep) {
            PhoneData.Post oldest = null;

            for (PhoneData.Post px : this.posts) {
                if (px.parent == 0 && px.pinned == 0L) {
                    oldest = px;
                    break;
                }
            }

            if (oldest == null) {
                break;
            }

            dropped.addAll(this.removePost(oldest.id));
            tops--;
        }

        this.setDirty();
        return post;
    }

    @Nullable
    public PhoneData.Post post(int id) {
        for (int i = this.posts.size() - 1; i >= 0; i--) {
            if (this.posts.get(i).id == id) {
                return this.posts.get(i);
            }
        }

        return null;
    }

    public List<PhoneData.Post> removePost(int id) {
        List<PhoneData.Post> removed = new ArrayList<>();
        PhoneData.Post post = this.post(id);
        if (post == null) {
            return removed;
        } else {
            for (PhoneData.Post p : this.posts) {
                if (p.id == id || post.parent == 0 && p.parent == id) {
                    removed.add(p);
                }
            }

            this.posts.removeAll(removed);
            if (post.parent > 0) {
                PhoneData.Post top = this.post(post.parent);
                if (top != null) {
                    top.replies = Math.max(0, top.replies - 1);
                }
            }

            this.setDirty();
            return removed;
        }
    }

    public void like(PhoneData.Post post, UUID who, boolean on) {
        if (on ? post.likes.add(who) : post.likes.remove(who)) {
            this.setDirty();
        }
    }

    public List<PhoneData.Post> feed(int before, int account, int count, boolean skipPinned) {
        List<PhoneData.Post> out = new ArrayList<>();

        for (int i = this.posts.size() - 1; i >= 0 && out.size() < count; i--) {
            PhoneData.Post p = this.posts.get(i);
            if (p.parent == 0 && (before <= 0 || p.id < before) && (!skipPinned || p.pinned <= 0L) && (account <= 0 || p.account == account)) {
                out.add(p);
            }
        }

        return out;
    }

    public List<PhoneData.Post> pinned() {
        List<PhoneData.Post> out = new ArrayList<>();

        for (PhoneData.Post p : this.posts) {
            if (p.pinned > 0L && p.parent == 0) {
                out.add(p);
            }
        }

        out.sort((a, b) -> Long.compare(b.pinned, a.pinned));
        return out;
    }

    public List<PhoneData.Post> pin(PhoneData.Post post, boolean on, int most) {
        post.pinned = on ? System.currentTimeMillis() : 0L;
        List<PhoneData.Post> dropped = new ArrayList<>();
        if (on) {
            List<PhoneData.Post> all = this.pinned();

            for (int i = most; i < all.size(); i++) {
                all.get(i).pinned = 0L;
                dropped.add(all.get(i));
            }
        }

        this.setDirty();
        return dropped;
    }

    public List<PhoneData.Post> replies(int id) {
        List<PhoneData.Post> out = new ArrayList<>();

        for (PhoneData.Post p : this.posts) {
            if (p.parent == id) {
                out.add(p);
            }
        }

        return out;
    }

    public int unseenPosts(UUID viewer) {
        int seen = this.profile(viewer).birdSeen;
        int n = 0;

        for (int i = this.posts.size() - 1; i >= 0 && n < 99; i--) {
            PhoneData.Post p = this.posts.get(i);
            if (p.id <= seen) {
                break;
            }

            if (p.parent == 0 && !p.author.equals(viewer)) {
                n++;
            }
        }

        return n;
    }

    public int newestPost() {
        return this.posts.isEmpty() ? 0 : this.posts.get(this.posts.size() - 1).id;
    }

    private static String key(UUID a, UUID b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag people = new ListTag();

        for (PhoneData.Profile p : this.profiles.values()) {
            CompoundTag t = new CompoundTag();
            putUuid(t, "id", p.id);
            t.putString("name", p.name);
            t.putString("number", p.number);
            t.putInt("missed", p.missed);
            t.putBoolean("hidden", p.hidden);
            t.putInt("vmSeq", p.voicemailSeq);
            if (p.mutedUntil > 0L) {
                t.putLong("muted", p.mutedUntil);
            }

            if (p.photo > 0) {
                t.putInt("photo", p.photo);
            }

            if (p.bird > 0) {
                t.putInt("bird", p.bird);
            }

            if (p.birdSeen > 0) {
                t.putInt("birdSeen", p.birdSeen);
            }

            if (p.newsSeen > 0) {
                t.putInt("newsSeen", p.newsSeen);
            }

            if (p.seen > 0L) {
                t.putLong("seen", p.seen);
            }

            if (p.face > 0) {
                t.putInt("face", p.face);
            }

            ListTag voicemails = new ListTag();

            for (PhoneData.Voicemail vm : p.voicemails) {
                CompoundTag v = new CompoundTag();
                v.putInt("id", vm.id);
                putUuid(v, "from", vm.from);
                v.putString("n", vm.number);
                v.putLong("t", vm.time);
                v.putInt("ms", vm.millis);
                v.putBoolean("heard", vm.heard);
                voicemails.add(v);
            }

            t.put("voicemails", voicemails);
            ListTag contacts = new ListTag();
            p.contacts.forEach((number, name) -> {
                CompoundTag c = new CompoundTag();
                c.putString("n", number);
                c.putString("name", name);
                contacts.add(c);
            });
            t.put("contacts", contacts);
            ListTag blocked = new ListTag();

            for (String number : p.blocked) {
                blocked.add(StringTag.valueOf(number));
            }

            t.put("blocked", blocked);
            ListTag favorites = new ListTag();

            for (String number : p.favorites) {
                favorites.add(StringTag.valueOf(number));
            }

            t.put("favorites", favorites);
            ListTag calls = new ListTag();

            for (PhoneData.CallLog log : p.calls) {
                CompoundTag c = new CompoundTag();
                putUuid(c, "o", log.other());
                c.putString("n", log.number());
                c.putByte("k", (byte)log.kind());
                c.putLong("t", log.time());
                c.putInt("s", log.seconds());
                if (log.hidden()) {
                    c.putBoolean("h", true);
                }

                calls.add(c);
            }

            t.put("calls", calls);
            people.add(t);
        }

        tag.put("profiles", people);
        ListTag list = new ListTag();

        for (PhoneData.Chat chat : this.chats.values()) {
            if (chat.isGroup() || !chat.msgs.isEmpty()) {
                CompoundTag tx = new CompoundTag();
                tx.putString("key", chat.key);
                tx.putInt("g", chat.group);
                tx.putInt("seq", chat.seq);
                if (chat.isGroup()) {
                    tx.putString("name", chat.name);
                    if (chat.owner != null) {
                        putUuid(tx, "owner", chat.owner);
                    }
                }

                ListTag members = new ListTag();

                for (UUID id : chat.members) {
                    CompoundTag m = new CompoundTag();
                    putUuid(m, "u", id);
                    int unread = chat.unread(id);
                    if (unread > 0) {
                        m.putInt("n", unread);
                    }

                    long cleared = chat.cleared.getOrDefault(id, 0L);
                    if (cleared > 0L) {
                        m.putLong("c", cleared);
                    }

                    members.add(m);
                }

                tx.put("members", members);
                ListTag msgs = new ListTag();

                for (PhoneData.Msg mx : chat.msgs) {
                    CompoundTag mt = new CompoundTag();
                    mt.putInt("i", mx.id());
                    putUuid(mt, "f", mx.from());
                    mt.putLong("t", mx.time());
                    if (mx.kind() != 0) {
                        mt.putByte("k", (byte)mx.kind());
                    }

                    mt.putString("x", mx.text());
                    Map<UUID, Integer> reacted = chat.reactions.get(mx.id());
                    if (reacted != null && !reacted.isEmpty()) {
                        ListTag rs = new ListTag();

                        for (Entry<UUID, Integer> r : reacted.entrySet()) {
                            CompoundTag rt = new CompoundTag();
                            putUuid(rt, "u", r.getKey());
                            rt.putByte("k", r.getValue().byteValue());
                            rs.add(rt);
                        }

                        mt.put("r", rs);
                    }

                    msgs.add(mt);
                }

                tx.put("msgs", msgs);
                list.add(tx);
            }
        }

        tag.put("chats", list);
        tag.putInt("groupSeq", this.groupSeq);
        tag.putInt("reportSeq", this.reportSeq);
        ListTag filed = new ListTag();

        for (PhoneData.Report r : this.reports) {
            CompoundTag tx = new CompoundTag();
            tx.putInt("id", r.id());
            tx.putLong("t", r.time());
            putUuid(tx, "by", r.reporter());
            putUuid(tx, "of", r.sender());
            tx.putString("chat", r.chat());
            tx.putInt("msg", r.msg());
            tx.putString("x", r.text());
            filed.add(tx);
        }

        tag.put("reports", filed);
        tag.putInt("postSeq", this.postSeq);
        ListTag feed = new ListTag();

        for (PhoneData.Post p : this.posts) {
            CompoundTag tx = new CompoundTag();
            tx.putInt("i", p.id);
            putUuid(tx, "a", p.author);
            tx.putInt("acc", p.account);
            tx.putLong("t", p.time);
            tx.putString("x", p.text);
            if (p.image > 0) {
                tx.putInt("img", p.image);
            }

            if (p.parent > 0) {
                tx.putInt("p", p.parent);
            }

            if (p.pinned > 0L) {
                tx.putLong("pin", p.pinned);
            }

            ListTag likes = new ListTag();

            for (UUID id : p.likes) {
                likes.add(new IntArrayTag(UUIDUtil.uuidToIntArray(id)));
            }

            tx.put("likes", likes);
            feed.add(tx);
        }

        tag.put("posts", feed);
        tag.putInt("imageSeq", this.imageSeq);
        ListTag pictures = new ListTag();

        for (PhoneData.Image image : this.images.values()) {
            CompoundTag txx = new CompoundTag();
            txx.putInt("i", image.id);
            putUuid(txx, "o", image.owner);
            txx.putLong("t", image.time);
            txx.putByte("k", (byte)image.kind);
            txx.putBoolean("u", image.used);
            if (!image.chat.isEmpty()) {
                txx.putString("c", image.chat);
            }

            pictures.add(txx);
        }

        tag.put("images", pictures);
        tag.putInt("accountSeq", this.accountSeq);
        ListTag birds = new ListTag();

        for (PhoneData.Account a : this.accounts.values()) {
            CompoundTag txx = new CompoundTag();
            txx.putInt("i", a.id);
            putUuid(txx, "o", a.owner);
            txx.putLong("t", a.created);
            txx.putString("u", a.user);
            txx.putString("n", a.name);
            if (a.photo > 0) {
                txx.putInt("p", a.photo);
            }

            if (!a.service.isEmpty()) {
                txx.putString("svc", a.service);
            }

            birds.add(txx);
        }

        tag.put("accounts", birds);
        ListTag duty = new ListTag();
        this.staff.forEach((key, members) -> {
            CompoundTag txxx = new CompoundTag();
            txxx.putString("d", key);
            ListTag ids = new ListTag();

            for (UUID id : members) {
                ids.add(new IntArrayTag(UUIDUtil.uuidToIntArray(id)));
            }

            txxx.put("m", ids);
            duty.add(txxx);
        });
        tag.put("staff", duty);
        tag.putInt("newsSeq", this.newsSeq);
        ListTag board = new ListTag();

        for (PhoneData.News item : this.news) {
            CompoundTag txxx = new CompoundTag();
            txxx.putInt("i", item.id());
            txxx.putLong("t", item.time());
            txxx.putString("f", item.from());
            txxx.putString("x", item.text());
            board.add(txxx);
        }

        tag.put("news", board);
        tag.putInt("appSeq", this.appSeq);
        ListTag shelf = new ListTag();

        for (PhoneData.ServerApp app : this.apps) {
            CompoundTag txxx = new CompoundTag();
            txxx.putInt("i", app.id());
            txxx.putString("n", app.name());
            txxx.putInt("g", app.icon());
            txxx.putInt("c", app.color());
            txxx.putString("h", app.title());
            txxx.putString("b", app.body());
            ListTag buttons = new ListTag();

            for (PhoneData.AppButton button : app.buttons()) {
                CompoundTag bt = new CompoundTag();
                bt.putString("l", button.label());
                bt.putByte("k", (byte)button.kind());
                bt.putString("v", button.value());
                buttons.add(bt);
            }

            txxx.put("a", buttons);
            shelf.add(txxx);
        }

        tag.put("apps", shelf);
        return tag;
    }

    public static PhoneData load(CompoundTag tag) {
        PhoneData data = new PhoneData();
        Map<UUID, String> handles = new HashMap<>();

        for (Tag e : tag.getListOrEmpty("profiles")) {
            CompoundTag t = (CompoundTag)e;
            PhoneData.Profile p = data.profile(getUuid(t, "id"));
            p.name = t.getStringOr("name", "");
            p.number = t.getStringOr("number", "");
            p.missed = t.getIntOr("missed", 0);
            p.hidden = t.getBooleanOr("hidden", false);
            p.voicemailSeq = t.getIntOr("vmSeq", 0);
            p.mutedUntil = t.getLongOr("muted", 0L);
            p.photo = t.getIntOr("photo", 0);
            p.bird = t.getIntOr("bird", 0);
            p.birdSeen = t.getIntOr("birdSeen", 0);
            p.newsSeen = t.getIntOr("newsSeen", 0);
            p.seen = t.getLongOr("seen", 0L);
            p.face = t.getIntOr("face", 0);
            if (!t.getStringOr("handle", "").isEmpty()) {
                handles.put(p.id, t.getStringOr("handle", ""));
            }

            for (Tag v : t.getListOrEmpty("voicemails")) {
                CompoundTag vt = (CompoundTag)v;
                PhoneData.Voicemail vm = new PhoneData.Voicemail(
                    vt.getIntOr("id", 0), getUuid(vt, "from"), vt.getStringOr("n", ""), vt.getLongOr("t", 0L), vt.getIntOr("ms", 0)
                );
                vm.heard = vt.getBooleanOr("heard", false);
                p.voicemails.add(vm);
            }

            for (Tag c : t.getListOrEmpty("contacts")) {
                CompoundTag ct = (CompoundTag)c;
                p.contacts.put(ct.getStringOr("n", ""), ct.getStringOr("name", ""));
            }

            for (Tag b : t.getListOrEmpty("blocked")) {
                p.blocked.add(b.asString().orElse(""));
            }

            for (Tag f : t.getListOrEmpty("favorites")) {
                p.favorites.add(f.asString().orElse(""));
            }

            for (Tag c : t.getListOrEmpty("calls")) {
                CompoundTag ct = (CompoundTag)c;
                p.calls
                    .add(
                        new PhoneData.CallLog(getUuid(ct, "o"), ct.getStringOr("n", ""), ct.getByteOr("k", (byte)0), ct.getLongOr("t", 0L), ct.getIntOr("s", 0), ct.getBooleanOr("h", false))
                    );
            }

            if (!p.number.isEmpty()) {
                data.owners.put(p.number, p.id);
            }
        }

        for (Tag e : tag.getListOrEmpty("chats")) {
            CompoundTag tx = (CompoundTag)e;
            if (hasUuid(tx, "a")) {
                data.legacy(tx);
            } else {
                PhoneData.Chat chat = new PhoneData.Chat(tx.getStringOr("key", ""), tx.getIntOr("g", 0));
                chat.seq = tx.getIntOr("seq", 0);
                chat.name = tx.getStringOr("name", "");
                if (hasUuid(tx, "owner")) {
                    chat.owner = getUuid(tx, "owner");
                }

                for (Tag m : tx.getListOrEmpty("members")) {
                    CompoundTag mt = (CompoundTag)m;
                    UUID id = getUuid(mt, "u");
                    chat.members.add(id);
                    if (mt.getIntOr("n", 0) > 0) {
                        chat.unread.put(id, mt.getIntOr("n", 0));
                    }

                    if (mt.getLongOr("c", 0L) > 0L) {
                        chat.cleared.put(id, mt.getLongOr("c", 0L));
                    }
                }

                for (Tag m : tx.getListOrEmpty("msgs")) {
                    CompoundTag mtx = (CompoundTag)m;
                    chat.msgs.add(new PhoneData.Msg(mtx.getIntOr("i", 0), getUuid(mtx, "f"), mtx.getLongOr("t", 0L), mtx.getByteOr("k", (byte)0), mtx.getStringOr("x", "")));

                    for (Tag r : mtx.getListOrEmpty("r")) {
                        CompoundTag rt = (CompoundTag)r;
                        chat.reactions.computeIfAbsent(mtx.getIntOr("i", 0), k -> new HashMap<>()).put(getUuid(rt, "u"), Integer.valueOf(rt.getByteOr("k", (byte)0)));
                    }
                }

                if (!chat.key.isEmpty() && !chat.members.isEmpty()) {
                    data.index(chat);
                }
            }
        }

        data.groupSeq = tag.getIntOr("groupSeq", 0);
        data.reportSeq = tag.getIntOr("reportSeq", 0);

        for (Tag ex : tag.getListOrEmpty("reports")) {
            CompoundTag tx = (CompoundTag)ex;
            data.reports
                .add(
                    new PhoneData.Report(
                        tx.getIntOr("id", 0),
                        tx.getLongOr("t", 0L),
                        getUuid(tx, "by"),
                        getUuid(tx, "of"),
                        tx.getStringOr("chat", ""),
                        tx.getIntOr("msg", 0),
                        tx.getStringOr("x", "")
                    )
                );
        }

        data.accountSeq = tag.getIntOr("accountSeq", 0);

        for (Tag ex : tag.getListOrEmpty("accounts")) {
            CompoundTag tx = (CompoundTag)ex;
            PhoneData.Account a = new PhoneData.Account(tx.getIntOr("i", 0), getUuid(tx, "o"), tx.getLongOr("t", 0L));
            a.user = tx.getStringOr("u", "");
            a.name = tx.getStringOr("n", "");
            a.photo = tx.getIntOr("p", 0);
            a.service = tx.getStringOr("svc", "");
            if (!a.user.isEmpty() && !data.users.containsKey(a.user)) {
                data.accounts.put(a.id, a);
                data.users.put(a.user, a.id);
            }
        }

        data.postSeq = tag.getIntOr("postSeq", 0);

        for (Tag exx : tag.getListOrEmpty("posts")) {
            CompoundTag tx = (CompoundTag)exx;
            PhoneData.Post post = new PhoneData.Post(
                tx.getIntOr("i", 0), getUuid(tx, "a"), tx.getIntOr("acc", 0), tx.getLongOr("t", 0L), tx.getStringOr("x", ""), tx.getIntOr("img", 0), tx.getIntOr("p", 0)
            );

            for (Tag like : tx.getListOrEmpty("likes")) {
                post.likes.add(UUIDUtil.uuidFromIntArray(((IntArrayTag)like).getAsIntArray()));
            }

            post.pinned = tx.getLongOr("pin", 0L);
            if (post.account == 0 || !data.accounts.containsKey(post.account)) {
                post.account = data.settle(post.author, handles).id;
            }

            data.posts.add(post);
        }

        for (PhoneData.Post post : data.posts) {
            if (post.parent != 0) {
                PhoneData.Post top = data.post(post.parent);
                if (top != null) {
                    top.replies++;
                }
            }
        }

        data.imageSeq = tag.getIntOr("imageSeq", 0);

        for (Tag exx : tag.getListOrEmpty("images")) {
            CompoundTag tx = (CompoundTag)exx;
            PhoneData.Image image = new PhoneData.Image(tx.getIntOr("i", 0), getUuid(tx, "o"), tx.getLongOr("t", 0L), tx.getByteOr("k", (byte)0));
            image.used = tx.getBooleanOr("u", false);
            image.chat = tx.getStringOr("c", "");
            data.images.put(image.id, image);
        }

        data.newsSeq = tag.getIntOr("newsSeq", 0);

        for (Tag exx : tag.getListOrEmpty("news")) {
            CompoundTag tx = (CompoundTag)exx;
            data.news.add(new PhoneData.News(tx.getIntOr("i", 0), tx.getLongOr("t", 0L), tx.getStringOr("f", ""), tx.getStringOr("x", "")));
        }

        for (Tag exx : tag.getListOrEmpty("staff")) {
            CompoundTag tx = (CompoundTag)exx;
            Set<UUID> members = new LinkedHashSet<>();

            for (Tag idx : tx.getListOrEmpty("m")) {
                members.add(UUIDUtil.uuidFromIntArray(((IntArrayTag)idx).getAsIntArray()));
            }

            if (!tx.getStringOr("d", "").isEmpty() && !members.isEmpty()) {
                data.staff.put(tx.getStringOr("d", ""), members);
            }
        }

        data.appSeq = tag.getIntOr("appSeq", 0);

        for (Tag exx : tag.getListOrEmpty("apps")) {
            CompoundTag tx = (CompoundTag)exx;
            List<PhoneData.AppButton> buttons = new ArrayList<>();

            for (Tag b : tx.getListOrEmpty("a")) {
                CompoundTag bt = (CompoundTag)b;
                buttons.add(new PhoneData.AppButton(bt.getStringOr("l", ""), bt.getByteOr("k", (byte)0), bt.getStringOr("v", "")));
            }

            data.apps
                .add(
                    new PhoneData.ServerApp(
                        tx.getIntOr("i", 0), tx.getStringOr("n", ""), tx.getIntOr("g", 0), tx.getIntOr("c", 0), tx.getStringOr("h", ""), tx.getStringOr("b", ""), buttons
                    )
                );
        }

        return data;
    }

    private PhoneData.Account settle(UUID author, Map<UUID, String> handles) {
        PhoneData.Account mine = this.accountOf(author);
        if (mine != null) {
            return mine;
        } else {
            PhoneData.Profile p = this.profile(author);
            String base = p.name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
            if (base.length() > 12) {
                base = base.substring(0, 12);
            }

            if (base.length() < 3) {
                base = "bird" + base;
            }

            String user = base;

            for (int n = 2; this.users.containsKey(user); n++) {
                user = base + n;
            }

            String handle = handles.getOrDefault(author, p.name);
            PhoneData.Account made = this.createAccount(author, user, handle.isEmpty() ? user : handle);
            return made != null ? made : this.accounts.get(p.bird);
        }
    }

    private void legacy(CompoundTag t) {
        UUID a = getUuid(t, "a");
        UUID b = getUuid(t, "b");
        PhoneData.Chat chat = this.chat(a, b);
        if (t.getIntOr("ua", 0) > 0) {
            chat.unread.put(a, t.getIntOr("ua", 0));
        }

        if (t.getIntOr("ub", 0) > 0) {
            chat.unread.put(b, t.getIntOr("ub", 0));
        }

        if (t.getLongOr("ca", 0L) > 0L) {
            chat.cleared.put(a, t.getLongOr("ca", 0L));
        }

        if (t.getLongOr("cb", 0L) > 0L) {
            chat.cleared.put(b, t.getLongOr("cb", 0L));
        }

        for (Tag m : t.getListOrEmpty("msgs")) {
            CompoundTag mt = (CompoundTag)m;
            chat.msgs.add(new PhoneData.Msg(chat.nextId(), mt.getBooleanOr("a", false) ? a : b, mt.getLongOr("t", 0L), 0, mt.getStringOr("x", "")));
        }
    }

    public static final class Account {
        public final int id;
        public final UUID owner;
        public final long created;
        public String user = "";
        public String name = "";
        public int photo;
        public String service = "";

        Account(int id, UUID owner, long created) {
            this.id = id;
            this.owner = owner;
            this.created = created;
        }
    }

    public record AppButton(String label, int kind, String value) {
        public static final int COMMAND = 0;
        public static final int COMMAND_OP = 1;
        public static final int LINK = 2;
    }

    public record CallLog(UUID other, String number, int kind, long time, int seconds, boolean hidden) {
        public CallLog(UUID other, String number, int kind, long time, int seconds) {
            this(other, number, kind, time, seconds, false);
        }
    }

    public static final class Chat {
        public final String key;
        public final int group;
        public String name = "";
        @Nullable
        public UUID owner;
        public final List<UUID> members = new ArrayList<>();
        public final List<PhoneData.Msg> msgs = new ArrayList<>();
        private final Map<UUID, Integer> unread = new HashMap<>();
        private final Map<UUID, Long> cleared = new HashMap<>();
        private final Map<Integer, Map<UUID, Integer>> reactions = new HashMap<>();
        private int seq;

        Chat(String key, int group) {
            this.key = key;
            this.group = group;
        }

        public boolean isGroup() {
            return this.group > 0;
        }

        public UUID other(UUID me) {
            for (UUID id : this.members) {
                if (!id.equals(me)) {
                    return id;
                }
            }

            return me;
        }

        public int unread(UUID me) {
            return this.unread.getOrDefault(me, 0);
        }

        public int nextId() {
            return ++this.seq;
        }

        public int peekId() {
            return this.seq + 1;
        }

        public String folder() {
            return this.key.replace('|', '_');
        }

        public boolean sees(UUID me, PhoneData.Msg msg) {
            return this.members.contains(me) && msg.time() > this.cleared.getOrDefault(me, 0L);
        }

        public List<PhoneData.Msg> visible(UUID me) {
            long from = this.cleared.getOrDefault(me, 0L);
            if (from == 0L) {
                return this.msgs;
            } else {
                List<PhoneData.Msg> out = new ArrayList<>();

                for (PhoneData.Msg m : this.msgs) {
                    if (m.time() > from) {
                        out.add(m);
                    }
                }

                return out;
            }
        }

        @Nullable
        public PhoneData.Msg last(UUID me) {
            List<PhoneData.Msg> list = this.visible(me);
            return list.isEmpty() ? null : list.get(list.size() - 1);
        }

        @Nullable
        public PhoneData.Msg find(int id) {
            for (int i = this.msgs.size() - 1; i >= 0; i--) {
                if (this.msgs.get(i).id() == id) {
                    return this.msgs.get(i);
                }
            }

            return null;
        }

        public int[] counts(int msg) {
            Map<UUID, Integer> who = this.reactions.get(msg);
            if (who != null && !who.isEmpty()) {
                int[] out = new int[6];

                for (int kind : who.values()) {
                    if (kind >= 0 && kind < 6) {
                        out[kind]++;
                    }
                }

                return out;
            } else {
                return PhoneData.NO_REACTIONS;
            }
        }

        public int reaction(int msg, UUID me) {
            Map<UUID, Integer> who = this.reactions.get(msg);
            return who == null ? -1 : who.getOrDefault(me, -1);
        }
    }

    public static final class Image {
        public static final int PHOTO = 0;
        public static final int POST = 1;
        public static final int AVATAR = 2;
        public static final int FACE = 3;
        public static final int CHAT = 4;
        public final int id;
        public final UUID owner;
        public final long time;
        public final int kind;
        public boolean used;
        public String chat = "";

        Image(int id, UUID owner, long time, int kind) {
            this.id = id;
            this.owner = owner;
            this.time = time;
            this.kind = kind;
        }
    }

    public record Msg(int id, UUID from, long time, int kind, String text) {
        public static final int TEXT = 0;
        public static final int VOICE = 1;
        public static final int PLACE = 2;
        public static final int CARD = 3;
        public static final int EVENT = 4;
        public static final int PHOTO = 5;
        public static final int LIVE = 6;
    }

    public record News(int id, long time, String from, String text) {
    }

    public static final class Post {
        public final int id;
        public final UUID author;
        public int account;
        public final long time;
        public final String text;
        public final int image;
        public final int parent;
        public final Set<UUID> likes = new LinkedHashSet<>();
        public int replies;
        public long pinned;

        Post(int id, UUID author, int account, long time, String text, int image, int parent) {
            this.id = id;
            this.author = author;
            this.account = account;
            this.time = time;
            this.text = text;
            this.image = image;
            this.parent = parent;
        }
    }

    public static final class Profile {
        public final UUID id;
        public String name = "";
        public String number = "";
        public int missed;
        public boolean hidden;
        public long mutedUntil;
        public int photo;
        public int bird;
        public int birdSeen;
        public int newsSeen;
        public long seen;
        public int face;
        int voicemailSeq;
        public final List<PhoneData.Voicemail> voicemails = new ArrayList<>();
        public final Map<String, String> contacts = new LinkedHashMap<>();
        public final Set<String> blocked = new LinkedHashSet<>();
        public final Set<String> favorites = new LinkedHashSet<>();
        public final Deque<PhoneData.CallLog> calls = new ArrayDeque<>();

        Profile(UUID id) {
            this.id = id;
        }

        public boolean muted() {
            return this.mutedUntil > System.currentTimeMillis();
        }
    }

    public record Report(int id, long time, UUID reporter, UUID sender, String chat, int msg, String text) {
    }

    public record ServerApp(int id, String name, int icon, int color, String title, String body, List<PhoneData.AppButton> buttons) {
    }

    public static final class Voicemail {
        public final int id;
        public final UUID from;
        public final String number;
        public final long time;
        public final int millis;
        public boolean heard;

        Voicemail(int id, UUID from, String number, long time, int millis) {
            this.id = id;
            this.from = from;
            this.number = number;
            this.time = time;
            this.millis = millis;
        }
    }
}
