package com.mcphones.paper;

import com.mcphones.paper.PaperNet.CallEnd;
import com.mcphones.paper.PaperNet.CallState;
import com.mcphones.paper.PaperNet.Op;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.Nullable;

public final class PaperPhoneService {
    private static final int[] NO_REACTIONS = new int[0];

    private final MCPhonesPlugin plugin;
    private final PaperConfig config;
    private final PhoneStore store;
    private final PaperVoice voice;
    private PaperNet net;

    // Active calls
    private final Map<UUID, CallSession> playerCall = new HashMap<>();
    private final Set<CallSession> calls = new HashSet<>();

    // Chunked image uploads in progress
    private final Map<String, UploadBuf> uploads = new HashMap<>();

    // Live locations: key -> share
    private final Map<String, LiveShare> liveShares = new HashMap<>();

    // Bump cooldowns for phone-to-phone number swaps
    private final Map<UUID, Long> bumpCooldown = new ConcurrentHashMap<>();

    // Active camera pose per player
    private final Map<UUID, Integer> cameraPoses = new HashMap<>();

    public PaperPhoneService(MCPhonesPlugin plugin, PaperConfig config, PhoneStore store, PaperVoice voice) {
        this.plugin = plugin;
        this.config = config;
        this.store = store;
        this.voice = voice;
    }

    public void setNet(PaperNet net) {
        this.net = net;
    }

    public void onJoin(Player player) {
        store.join(player);
        // Delay slightly so client finishes registering plugin channels
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                sendHello(player);
                sendNews(player, 0, 0);
                sendApps(player);
            }
        }, 10L);
    }

    public void onQuit(Player player) {
        UUID id = player.getUniqueId();
        PhoneStore.Profile p = store.profile(id);
        if (p != null) {
            p.seen = System.currentTimeMillis();
            store.markDirty();
        }
        leaveCall(player, CallEnd.LOST);
        cameraPoses.remove(id);
        liveShares.values().removeIf(s -> s.owner.equals(id));
    }

    public void onBump(Player me, Player them) {
        if (!PhoneItems.hasPhone(me, config) || !PhoneItems.hasPhone(them, config)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - bumpCooldown.getOrDefault(me.getUniqueId(), 0L) < 3000L) {
            return;
        }
        bumpCooldown.put(me.getUniqueId(), now);

        PhoneStore.Profile pm = store.join(me);
        PhoneStore.Profile pt = store.join(them);
        pm.contacts.put(pt.number, pt.name);
        pt.contacts.put(pm.number, pm.name);
        store.markDirty();

        me.playSound(me.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6F, 1.5F);
        them.playSound(them.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6F, 1.5F);
        me.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, them.getLocation().add(0, 2.1, 0), 6, 0.3, 0.2, 0.3, 0.0);
        net.sendNotice(me, "mcphones.notice.saved", pt.name);
        net.sendNotice(them, "mcphones.notice.saved", pm.name);
        sendSync(me);
        sendSync(them);
    }

    public void tick() {
        long now = System.currentTimeMillis();
        // Tick calls (ring timeout + talking mask)
        Iterator<CallSession> it = calls.iterator();
        while (it.hasNext()) {
            CallSession c = it.next();
            if (c.state == CallState.OUTGOING && now - c.startedAt > config.ringSeconds() * 1000L) {
                endCall(c, CallEnd.NO_ANSWER);
                it.remove();
                continue;
            }
            if (c.state == CallState.LIVE) {
                int mask = 0;
                for (CallLeg leg : c.legs.values()) {
                    if (!leg.ringing && voice.talking(leg.id, now)) {
                        mask |= (1 << leg.slot);
                    }
                }
                if (mask != c.lastTalkMask) {
                    c.lastTalkMask = mask;
                    for (CallLeg leg : c.legs.values()) {
                        Player p = Bukkit.getPlayer(leg.id);
                        if (p != null) {
                            net.sendTalk(p, mask);
                        }
                    }
                }
            }
        }

        // Tick live shares every ~20 ticks
        if (Bukkit.getCurrentTick() % 20 == 0 && !liveShares.isEmpty()) {
            Iterator<Map.Entry<String, LiveShare>> lit = liveShares.entrySet().iterator();
            while (lit.hasNext()) {
                Map.Entry<String, LiveShare> e = lit.next();
                LiveShare s = e.getValue();
                Player owner = Bukkit.getPlayer(s.owner);
                boolean ended = owner == null || now > s.expiresAt;
                for (UUID viewerId : s.watchers) {
                    Player v = Bukkit.getPlayer(viewerId);
                    if (v != null) {
                        if (ended) {
                            net.sendLive(v, s.key, 0, 0, 0, "minecraft:overworld", true);
                        } else {
                            Location loc = owner.getLocation();
                            net.sendLive(v, s.key, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), dimKey(owner.getWorld()), false);
                        }
                    }
                }
                if (ended) {
                    lit.remove();
                }
            }
        }

        // Periodic save every 60 seconds
        if (Bukkit.getCurrentTick() % 1200 == 0) {
            store.save();
        }
    }

    public void shutdown() {
        for (CallSession c : new ArrayList<>(calls)) {
            endCall(c, CallEnd.LOST);
        }
        calls.clear();
        playerCall.clear();
        voice.clear();
        store.forceSave();
    }

    // ==================== HELLO & SYNC ====================

    public void sendHello(Player player) {
        PhoneStore.Profile p = store.join(player);
        PacketBuf buf = new PacketBuf();
        buf.writeUtf(p.number, 32);
        buf.writeBoolean(config.requirePhoneItem());
        buf.writeBoolean(config.onlinePlayerList());
        buf.writeBoolean(voice.installed());
        buf.writeBoolean(voice.installed() && config.voicemailsPerPlayer() > 0);
        List<PaperConfig.ServiceDef> svcs = config.parsedServices();
        buf.writeCollection(svcs, (b, s) -> {
            b.writeUtf(s.number(), 32);
            b.writeUtf(s.name(), 64);
            b.writeBoolean(isOnDuty(player, s.duty()));
        });
        buf.writeVarInt(voice.installed() ? config.voiceMessageSeconds() : 0);
        buf.writeVarInt(config.maxGroupSize());
        buf.writeBoolean(config.shareLocation());
        buf.writeBoolean(config.pinkBird());
        buf.writeBoolean(config.allowImages());
        buf.writeVarInt(config.maxImageKB());
        buf.writeBoolean(config.isAdmin(player));
        buf.writeBoolean(config.allowVideo());
        buf.writeVarInt(config.videoFps());
        buf.writeVarInt(config.videoFrameKB());
        buf.writeBoolean(config.allowGames());
        net.send(player, PaperNet.S2C_HELLO, buf);
    }

    public void broadcastHello() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            sendHello(p);
        }
    }

    public void sendSync(Player player) {
        PhoneStore.Profile p = store.join(player);
        PacketBuf buf = new PacketBuf();

        // Contacts
        List<Map.Entry<String, String>> contacts = new ArrayList<>(p.contacts.entrySet());
        buf.writeCollection(contacts, (b, e) -> {
            b.writeUtf(e.getKey(), 32);
            b.writeUtf(e.getValue(), 64);
            PhoneStore.Profile peer = store.byNumber(e.getKey());
            b.writeOptUuid(peer == null ? null : peer.id);
        });

        // Blocked
        buf.writeCollection(p.blocked, (b, s) -> b.writeUtf(s, 32));

        // Convos
        List<PhoneStore.Chat> myChats = new ArrayList<>();
        for (PhoneStore.Chat c : store.state.chats.values()) {
            if (c.members.contains(p.id) && (!c.msgs.isEmpty() || c.group)) {
                myChats.add(c);
            }
        }
        buf.writeCollection(myChats, (b, c) -> writeConvo(b, p.id, c));

        // Recents
        buf.writeCollection(p.recents, (b, r) -> {
            b.writeUtf(r.hidden ? "" : r.number, 32);
            String label = r.hidden ? null : (r.other != null ? store.nameOf(r.other) : null);
            b.writeOptUtf(label, 64);
            b.writeOptUuid(r.hidden ? null : r.other);
            b.writeByte(r.kind);
            b.writeLong(r.time);
            b.writeVarInt(r.seconds);
        });

        // Directory (online players if enabled)
        List<Player> people = config.onlinePlayerList() ? new ArrayList<>(Bukkit.getOnlinePlayers()) : List.of();
        buf.writeCollection(people, (b, op) -> {
            PhoneStore.Profile pp = store.join(op);
            b.writeUtf(pp.name, 64);
            b.writeUtf(pp.number, 32);
            b.writeUUID(pp.id);
        });

        buf.writeVarInt(p.missed);
        buf.writeBoolean(p.hidden);

        // Voicemails (empty list unless recorded)
        buf.writeVarInt(0);

        // Favorites
        buf.writeCollection(p.favorites, (b, s) -> b.writeUtf(s, 32));

        // Photo
        buf.writeVarInt(p.photo);

        // Bird account
        PhoneStore.Account acc = p.birdAccount > 0 ? store.state.accounts.get(p.birdAccount) : null;
        PaperNet.writeAccount(buf, acc, store);

        // New bird posts count
        int newPosts = 0;
        for (PhoneStore.Post post : store.state.posts.values()) {
            if (post.parent == 0 && post.time > p.birdSeen) {
                newPosts++;
            }
        }
        buf.writeVarInt(newPosts);

        net.send(player, PaperNet.S2C_SYNC, buf);
    }

    private void writeConvo(PacketBuf buf, UUID viewer, PhoneStore.Chat c) {
        String thread = threadIdFor(viewer, c);
        String label = null;
        UUID peerId = null;
        if (c.group) {
            label = c.title;
        } else {
            peerId = otherInDm(viewer, c);
            if (peerId != null) {
                label = store.nameOf(peerId);
            }
        }
        PhoneStore.Msg last = c.msgs.isEmpty() ? null : c.msgs.get(c.msgs.size() - 1);
        int readId = c.readAt.getOrDefault(viewer, 0);
        int unread = 0;
        for (PhoneStore.Msg m : c.msgs) {
            if (m.id > readId && !viewer.equals(m.from)) {
                unread++;
            }
        }
        buf.writeUtf(thread, 32);
        buf.writeOptUtf(label, 64);
        buf.writeOptUuid(peerId);
        buf.writeUtf(last == null ? "" : last.text, 512);
        buf.writeByte(last == null ? 0 : last.kind);
        buf.writeUtf(last == null ? "" : store.numberOf(last.from), 32);
        buf.writeOptUtf(last == null ? null : store.nameOf(last.from), 64);
        buf.writeLong(last == null ? 0L : last.time);
        buf.writeBoolean(last != null && viewer.equals(last.from));
        buf.writeVarInt(unread);
    }

    private String threadIdFor(UUID viewer, PhoneStore.Chat c) {
        if (c.group) {
            return c.key;
        }
        UUID other = otherInDm(viewer, c);
        return other == null ? store.numberOf(viewer) : store.numberOf(other);
    }

    @Nullable
    private UUID otherInDm(UUID viewer, PhoneStore.Chat c) {
        for (UUID m : c.members) {
            if (!m.equals(viewer)) {
                return m;
            }
        }
        return viewer;
    }

    // ==================== ACTION DISPATCH ====================

    public void handleAction(Player player, Op op, String a, String b) {
        PhoneStore.Profile me = store.join(player);
        switch (op) {
            case SYNC -> {
                sendHello(player);
                sendSync(player);
                sendApps(player);
            }
            case CHAT -> openChat(player, a);
            case SEND -> sendMessage(player, a, 0, b);
            case SEND_PHOTO -> sendMessage(player, a, 4, b);
            case SHARE_PLACE -> sharePlace(player, a);
            case SHARE_CARD -> sendMessage(player, a, 2, b);
            case READ -> markRead(player, a);
            case SAVE -> {
                String num = PhoneStore.cleanNumber(a);
                String name = b.trim();
                if (!num.isEmpty() && !name.isEmpty()) {
                    me.contacts.put(num, name.substring(0, Math.min(name.length(), 48)));
                    store.markDirty();
                    sendSync(player);
                }
            }
            case DELETE -> {
                String num = PhoneStore.cleanNumber(a);
                me.contacts.remove(num);
                me.favorites.remove(num);
                store.markDirty();
                sendSync(player);
            }
            case BLOCK -> {
                String num = PhoneStore.cleanNumber(a);
                if (!num.isEmpty()) {
                    me.blocked.add(num);
                    store.markDirty();
                    sendSync(player);
                }
            }
            case UNBLOCK -> {
                me.blocked.remove(PhoneStore.cleanNumber(a));
                store.markDirty();
                sendSync(player);
            }
            case FAVORITE -> {
                String num = PhoneStore.cleanNumber(a);
                if (!num.isEmpty()) {
                    me.favorites.add(num);
                    store.markDirty();
                    sendSync(player);
                }
            }
            case UNFAVORITE -> {
                me.favorites.remove(PhoneStore.cleanNumber(a));
                store.markDirty();
                sendSync(player);
            }
            case CLEAR -> {
                me.recents.clear();
                me.missed = 0;
                store.markDirty();
                sendSync(player);
            }
            case SEEN -> {
                me.missed = 0;
                store.markDirty();
            }
            case HIDE_ON -> {
                me.hidden = true;
                store.markDirty();
                sendSync(player);
            }
            case HIDE_OFF -> {
                me.hidden = false;
                store.markDirty();
                sendSync(player);
            }
            case TYPING -> handleTyping(player, a);
            case GROUP_NEW -> handleGroupNew(player, a, b);
            case GROUP_ADD -> handleGroupAdd(player, a, b);
            case GROUP_KICK -> handleGroupKick(player, a, b);
            case GROUP_LEAVE -> handleGroupLeave(player, a);
            case GROUP_RENAME -> handleGroupRename(player, a, b);
            case REACT_MSG -> handleReactMsg(player, a, b);
            case DIAL -> handleDial(player, a);
            case ANSWER -> handleAnswer(player);
            case DECLINE -> leaveCall(player, CallEnd.DECLINED);
            case HANG_UP -> leaveCall(player, CallEnd.HUNG_UP);
            case MIC -> handleCallFlag(player, true, a);
            case OUTPUT -> handleCallFlag(player, false, a);
            case VIDEO -> handleVideoToggle(player, a);
            case REACT -> handleVideoReact(player, a);
            case CAMERA -> handleCameraPose(player, a);
            case SHUTTER -> handleShutter(player, a);
            case BIRD_FEED -> sendBirdFeed(player, a);
            case BIRD_AUTHOR -> sendBirdAuthor(player, a);
            case BIRD_THREAD -> sendBirdThread(player, a);
            case BIRD_SIGNUP -> handleBirdSignup(player, a, b);
            case BIRD_PROFILE -> handleBirdProfile(player, a, b);
            case BIRD_POST -> handleBirdPost(player, a, b);
            case BIRD_LIKE -> handleBirdLike(player, a, true);
            case BIRD_UNLIKE -> handleBirdLike(player, a, false);
            case BIRD_DELETE -> handleBirdDelete(player, a);
            case BIRD_SEEN -> {
                me.birdSeen = System.currentTimeMillis();
                store.markDirty();
            }
            case BIRD_PIN -> handleBirdPin(player, a, true);
            case BIRD_UNPIN -> handleBirdPin(player, a, false);
            case BIRD_PHOTO_CLEAR -> {
                PhoneStore.Account acc = me.birdAccount > 0 ? store.state.accounts.get(me.birdAccount) : null;
                if (acc != null) {
                    acc.photo = 0;
                    store.markDirty();
                    sendSync(player);
                }
            }
            case PHOTO_CLEAR -> {
                me.photo = 0;
                store.markDirty();
                sendSync(player);
            }
            case NEWS_SEEN -> {
                me.newsSeen = System.currentTimeMillis();
                store.markDirty();
                sendNews(player, 0, 0);
            }
            case REPORT -> handleReport(player, false, a, b);
            case BIRD_REPORT -> handleReport(player, true, a, b);
            case WEATHER -> sendWeather(player);
            case PINS -> sendPins(player);
            case LIVE_START -> handleLiveStart(player, a, b);
            case LIVE_STOP -> handleLiveStop(player, a);
            case LIVE_WATCH -> handleLiveWatch(player, a, true);
            case LIVE_UNWATCH -> handleLiveWatch(player, a, false);
            case APP_RUN -> handleAppRun(player, a, b);
            case APP_DELETE -> handleAppDelete(player, a);
            case ADMIN_OPEN -> sendAdminSnapshot(player);
            case ADMIN_SET -> handleAdminSet(player, a, b);
            case ADMIN_ADD -> handleAdminList(player, a, b, true);
            case ADMIN_REMOVE -> handleAdminList(player, a, b, false);
            case ADMIN_ANNOUNCE -> handleAdminAnnounce(player, a, b);
            case ADMIN_NEWS_DELETE -> handleAdminNewsDelete(player, a);
            case ADMIN_MUTE -> handleAdminMute(player, a, b);
            case ADMIN_DISMISS -> handleAdminDismiss(player, a);
            case ADMIN_CLEAR_REPORTS -> handleAdminClearReports(player);
            case ADMIN_POST_DELETE -> handleBirdDelete(player, a);
            case ADMIN_PHOTO_RESET -> handleAdminPhotoReset(player, a);
            case ADMIN_NUMBER -> handleAdminNumber(player, a, b);
            case ADMIN_SERVICE -> handleAdminService(player, a, b);
            case ADMIN_SERVICE_DELETE -> handleAdminServiceDelete(player, a);
            case GAMES -> sendEmptyGames(player);
            default -> {
            }
        }
    }

    // ==================== MESSAGING & GROUPS ====================

    private void openChat(Player player, String thread) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null) {
            return;
        }
        sendChat(player, c);
    }

    private void sendChat(Player player, PhoneStore.Chat c) {
        UUID viewer = player.getUniqueId();
        List<UUID> ordered = new ArrayList<>(c.members);
        Map<UUID, Integer> idx = new HashMap<>();
        for (int i = 0; i < ordered.size(); i++) {
            idx.put(ordered.get(i), i);
        }

        PacketBuf buf = new PacketBuf();
        buf.writeUtf(threadIdFor(viewer, c), 32);
        buf.writeOptUtf(c.group ? c.title : null, 64);
        buf.writeBoolean(c.group && viewer.equals(c.owner));

        buf.writeCollection(ordered, (b, uid) -> {
            b.writeUtf(store.numberOf(uid), 32);
            b.writeOptUtf(store.nameOf(uid), 64);
            b.writeOptUuid(uid);
            b.writeBoolean(c.members.contains(uid));
            b.writeBoolean(uid.equals(c.owner));
        });

        buf.writeCollection(c.msgs, (b, m) -> writeLine(b, viewer, m, c, idx));
        net.send(player, PaperNet.S2C_CHAT, buf);
    }

    private void writeLine(PacketBuf buf, UUID viewer, PhoneStore.Msg m, PhoneStore.Chat c, Map<UUID, Integer> idx) {
        int senderIdx = viewer.equals(m.from) ? -1 : idx.getOrDefault(m.from, 0);
        Map<UUID, Integer> reacts = c.reactions.get(m.id);
        int[] counts = NO_REACTIONS;
        int reacted = -1;
        if (reacts != null && !reacts.isEmpty()) {
            counts = new int[6];
            for (Map.Entry<UUID, Integer> re : reacts.entrySet()) {
                int k = re.getValue();
                if (k >= 0 && k < 6) {
                    counts[k]++;
                    if (re.getKey().equals(viewer)) {
                        reacted = k;
                    }
                }
            }
        }
        buf.writeVarInt(m.id);
        buf.writeVarInt(senderIdx);
        buf.writeLong(m.time);
        buf.writeByte(m.kind);
        buf.writeUtf(m.text, 512);
        buf.writeVarIntArray(counts);
        buf.writeByte(reacted);
    }

    private void sendMessage(Player player, String thread, int kind, String rawText) {
        if (!PhoneItems.hasPhone(player, config)) {
            net.sendNotice(player, "mcphones.notice.no_phone");
            return;
        }
        PhoneStore.Profile me = store.join(player);
        if (me.mutedUntil > System.currentTimeMillis()) {
            net.sendNotice(player, "mcphones.notice.muted");
            return;
        }
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null) {
            return;
        }
        String text = filterText(rawText == null ? "" : rawText.trim());
        if (text.isEmpty()) {
            return;
        }
        if (kind == 0 && config.logMessages()) {
            plugin.getLogger().info("[Phone] " + player.getName() + " -> " + thread + ": " + text);
        }

        PhoneStore.Msg msg = new PhoneStore.Msg();
        msg.id = ++store.state.nextMsg;
        msg.from = player.getUniqueId();
        msg.time = System.currentTimeMillis();
        msg.kind = kind;
        msg.text = text;
        c.msgs.add(msg);
        int limit = config.messagesPerChat();
        while (c.msgs.size() > limit) {
            c.msgs.remove(0);
        }
        c.readAt.put(player.getUniqueId(), msg.id);
        store.markDirty();

        for (UUID memberId : c.members) {
            Player member = Bukkit.getPlayer(memberId);
            if (member == null || !PhoneItems.hasPhone(member, config)) {
                continue;
            }
            PhoneStore.Profile mp = store.profile(memberId);
            if (!memberId.equals(player.getUniqueId()) && mp != null && mp.blocked.contains(me.number)) {
                continue;
            }
            PacketBuf buf = new PacketBuf();
            buf.writeUtf(threadIdFor(memberId, c), 32);
            buf.writeOptUtf(c.group ? c.title : me.name, 64);
            buf.writeOptUuid(c.group ? null : me.id);
            buf.writeBoolean(true);
            buf.writeUtf(me.number, 32);
            buf.writeOptUtf(me.name, 64);
            buf.writeOptUuid(me.id);
            buf.writeBoolean(true);
            buf.writeBoolean(me.id.equals(c.owner));
            buf.writeBoolean(memberId.equals(me.id));
            writeLine(buf, memberId, msg, c, Map.of(me.id, 0));
            net.send(member, PaperNet.S2C_MESSAGE, buf);
        }
    }

    private void sharePlace(Player player, String thread) {
        if (!config.shareLocation()) {
            return;
        }
        Location loc = player.getLocation();
        String dim = dimKey(player.getWorld());
        String payload = loc.getBlockX() + "|" + loc.getBlockY() + "|" + loc.getBlockZ() + "|" + dim + "|";
        sendMessage(player, thread, 1, payload);
    }

    private void markRead(Player player, String thread) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c != null && !c.msgs.isEmpty()) {
            c.readAt.put(player.getUniqueId(), c.msgs.get(c.msgs.size() - 1).id);
            store.markDirty();
        }
    }

    private void handleTyping(Player player, String thread) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null) {
            return;
        }
        PhoneStore.Profile me = store.join(player);
        for (UUID memberId : c.members) {
            if (!memberId.equals(me.id)) {
                Player target = Bukkit.getPlayer(memberId);
                if (target != null) {
                    net.sendTyping(target, threadIdFor(memberId, c), me.number, me.name);
                }
            }
        }
    }

    private void handleGroupNew(Player player, String title, String numbersCsv) {
        String cleanTitle = filterText(title == null ? "" : title.trim());
        if (cleanTitle.isEmpty()) {
            cleanTitle = "Group";
        }
        List<UUID> members = new ArrayList<>();
        for (String part : numbersCsv.split(",")) {
            PhoneStore.Profile p = store.byNumber(part.trim());
            if (p != null && !p.id.equals(player.getUniqueId()) && !members.contains(p.id)) {
                if (members.size() + 1 < config.maxGroupSize()) {
                    members.add(p.id);
                }
            }
        }
        if (members.isEmpty()) {
            return;
        }
        PhoneStore.Chat group = store.createGroup(player.getUniqueId(), cleanTitle, members);
        for (UUID mid : group.members) {
            Player mp = Bukkit.getPlayer(mid);
            if (mp != null) {
                sendSync(mp);
            }
        }
        sendChat(player, group);
    }

    private void handleGroupAdd(Player player, String thread, String number) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        PhoneStore.Profile target = store.byNumber(number);
        if (c == null || !c.group || !player.getUniqueId().equals(c.owner) || target == null) {
            return;
        }
        if (c.members.size() >= config.maxGroupSize() || c.members.contains(target.id)) {
            return;
        }
        c.members.add(target.id);
        store.markDirty();
        for (UUID mid : c.members) {
            Player mp = Bukkit.getPlayer(mid);
            if (mp != null) {
                sendSync(mp);
                sendChat(mp, c);
            }
        }
    }

    private void handleGroupKick(Player player, String thread, String number) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        PhoneStore.Profile target = store.byNumber(number);
        if (c == null || !c.group || !player.getUniqueId().equals(c.owner) || target == null || target.id.equals(c.owner)) {
            return;
        }
        c.members.remove(target.id);
        store.markDirty();
        Player kicked = Bukkit.getPlayer(target.id);
        if (kicked != null) {
            net.sendThreadClosed(kicked, c.key);
            sendSync(kicked);
        }
        sendChat(player, c);
    }

    private void handleGroupLeave(Player player, String thread) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null || !c.group) {
            return;
        }
        c.members.remove(player.getUniqueId());
        if (c.members.isEmpty()) {
            store.state.chats.remove(c.key);
        } else if (player.getUniqueId().equals(c.owner)) {
            c.owner = c.members.get(0);
        }
        store.markDirty();
        net.sendThreadClosed(player, c.key);
        sendSync(player);
    }

    private void handleGroupRename(Player player, String thread, String newTitle) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null || !c.group || !player.getUniqueId().equals(c.owner)) {
            return;
        }
        String clean = filterText(newTitle.trim());
        if (!clean.isEmpty()) {
            c.title = clean;
            store.markDirty();
            for (UUID mid : c.members) {
                Player mp = Bukkit.getPlayer(mid);
                if (mp != null) {
                    sendSync(mp);
                    sendChat(mp, c);
                }
            }
        }
    }

    private void handleReactMsg(Player player, String thread, String arg) {
        PhoneStore.Chat c = store.resolveChat(player.getUniqueId(), thread);
        if (c == null) {
            return;
        }
        String[] parts = arg.split(":", 2);
        if (parts.length != 2) {
            return;
        }
        int msgId = parseInt(parts[0], -1);
        int react = parseInt(parts[1], -1);
        if (msgId <= 0 || react < 0 || react >= 6) {
            return;
        }
        PhoneStore.Msg found = null;
        for (PhoneStore.Msg m : c.msgs) {
            if (m.id == msgId) {
                found = m;
                break;
            }
        }
        if (found == null) {
            return;
        }
        Map<UUID, Integer> reacts = c.reactions.computeIfAbsent(msgId, k -> new HashMap<>());
        Integer prev = reacts.get(player.getUniqueId());
        int applied;
        if (prev != null && prev == react) {
            reacts.remove(player.getUniqueId());
            applied = -1;
        } else {
            reacts.put(player.getUniqueId(), react);
            applied = react;
        }
        store.markDirty();

        int[] counts = new int[6];
        for (int k : reacts.values()) {
            if (k >= 0 && k < 6) counts[k]++;
        }
        PhoneStore.Profile me = store.join(player);
        for (UUID mid : c.members) {
            Player mp = Bukkit.getPlayer(mid);
            if (mp == null) continue;
            int myReact = reacts.getOrDefault(mid, -1);
            PacketBuf buf = new PacketBuf();
            buf.writeUtf(threadIdFor(mid, c), 32);
            buf.writeVarInt(msgId);
            buf.writeUtf(found.text, 512);
            buf.writeVarIntArray(counts);
            buf.writeByte(myReact);
            buf.writeByte(applied);
            buf.writeUtf(me.number, 32);
            buf.writeOptUtf(me.name, 64);
            buf.writeBoolean(mid.equals(found.from));
            net.send(mp, PaperNet.S2C_PATCH, buf);
        }
    }

    // ==================== CALLS & VIDEO ====================

    private void handleDial(Player caller, String rawNumber) {
        if (!PhoneItems.hasPhone(caller, config)) {
            sendCallEnded(caller, rawNumber, CallEnd.NO_PHONE);
            return;
        }
        if (playerCall.containsKey(caller.getUniqueId())) {
            return;
        }
        String num = PhoneStore.cleanNumber(rawNumber);
        if (num.isEmpty()) {
            sendCallEnded(caller, rawNumber, CallEnd.NO_NUMBER);
            return;
        }

        // Check service numbers first
        for (PaperConfig.ServiceDef svc : config.parsedServices()) {
            if (svc.number().equals(num)) {
                dialService(caller, svc);
                return;
            }
        }

        PhoneStore.Profile targetProfile = store.byNumber(num);
        if (targetProfile == null) {
            sendCallEnded(caller, num, CallEnd.NO_NUMBER);
            return;
        }
        if (targetProfile.id.equals(caller.getUniqueId())) {
            sendCallEnded(caller, num, CallEnd.SELF);
            return;
        }
        PhoneStore.Profile myProfile = store.join(caller);
        if (targetProfile.blocked.contains(myProfile.number)) {
            sendCallEnded(caller, num, CallEnd.UNREACHABLE);
            return;
        }
        Player callee = Bukkit.getPlayer(targetProfile.id);
        if (callee == null || !PhoneItems.hasPhone(callee, config)) {
            sendCallEnded(caller, num, CallEnd.UNREACHABLE);
            return;
        }
        if (playerCall.containsKey(callee.getUniqueId())) {
            sendCallEnded(caller, num, CallEnd.BUSY);
            return;
        }

        CallSession session = new CallSession();
        session.state = CallState.OUTGOING;
        session.startedAt = System.currentTimeMillis();
        CallLeg a = session.addLeg(caller.getUniqueId(), false);
        CallLeg b = session.addLeg(callee.getUniqueId(), true);
        session.callerId = caller.getUniqueId();
        playerCall.put(a.id, session);
        playerCall.put(b.id, session);
        calls.add(session);
        broadcastCall(session);
    }

    private void dialService(Player caller, PaperConfig.ServiceDef svc) {
        List<Player> responders = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.equals(caller) && !playerCall.containsKey(p.getUniqueId())
                && PhoneItems.hasPhone(p, config) && isOnDuty(p, svc.duty())) {
                responders.add(p);
            }
        }
        if (responders.isEmpty()) {
            sendCallEnded(caller, svc.number(), CallEnd.NO_SERVICE);
            return;
        }
        CallSession session = new CallSession();
        session.state = CallState.OUTGOING;
        session.startedAt = System.currentTimeMillis();
        session.serviceName = svc.name();
        session.callerId = caller.getUniqueId();
        session.addLeg(caller.getUniqueId(), false);
        playerCall.put(caller.getUniqueId(), session);
        for (Player r : responders) {
            session.addLeg(r.getUniqueId(), true);
            playerCall.put(r.getUniqueId(), session);
        }
        calls.add(session);
        broadcastCall(session);
    }

    private void handleAnswer(Player player) {
        CallSession c = playerCall.get(player.getUniqueId());
        if (c == null) {
            return;
        }
        CallLeg leg = c.legs.get(player.getUniqueId());
        if (leg == null || !leg.ringing) {
            return;
        }
        leg.ringing = false;
        if (c.state == CallState.OUTGOING) {
            c.state = CallState.LIVE;
            c.connectedAt = System.currentTimeMillis();
            // If service call, drop other ringing responders
            if (c.serviceName != null) {
                List<UUID> drop = new ArrayList<>();
                for (CallLeg other : c.legs.values()) {
                    if (other.ringing) {
                        drop.add(other.id);
                    }
                }
                for (UUID d : drop) {
                    c.legs.remove(d);
                    playerCall.remove(d);
                    Player dp = Bukkit.getPlayer(d);
                    if (dp != null) {
                        sendCallEnded(dp, store.numberOf(c.callerId), CallEnd.TAKEN);
                    }
                }
            }
        }
        syncVoice(c);
        broadcastCall(c);
    }

    private void leaveCall(Player player, CallEnd reason) {
        CallSession c = playerCall.remove(player.getUniqueId());
        if (c == null) {
            return;
        }
        c.legs.remove(player.getUniqueId());
        voice.unlink(player.getUniqueId());
        sendCallEnded(player, "", reason);

        if (c.legs.size() <= 1) {
            endCall(c, reason == CallEnd.DECLINED ? CallEnd.DECLINED : CallEnd.HUNG_UP);
            calls.remove(c);
        } else {
            syncVoice(c);
            broadcastCall(c);
        }
    }

    private void endCall(CallSession c, CallEnd reason) {
        int seconds = c.connectedAt > 0 ? (int)((System.currentTimeMillis() - c.connectedAt) / 1000L) : 0;
        for (CallLeg leg : new ArrayList<>(c.legs.values())) {
            playerCall.remove(leg.id);
            voice.unlink(leg.id);
            Player p = Bukkit.getPlayer(leg.id);
            if (p != null) {
                sendCallEnded(p, "", leg.ringing && reason == CallEnd.NO_ANSWER ? CallEnd.MISSED : reason);
            }
        }
        // Record call log for 2-party calls
        if (c.callerId != null) {
            for (CallLeg leg : c.legs.values()) {
                if (!leg.id.equals(c.callerId)) {
                    logCall(c.callerId, leg.id, 0, seconds);
                    logCall(leg.id, c.callerId, seconds > 0 ? 1 : 2, seconds);
                }
            }
        }
        c.legs.clear();
    }

    private void logCall(UUID owner, UUID other, int kind, int seconds) {
        PhoneStore.Profile p = store.profile(owner);
        if (p == null) return;
        PhoneStore.CallLog log = new PhoneStore.CallLog();
        log.other = other;
        log.number = store.numberOf(other);
        log.kind = kind;
        log.time = System.currentTimeMillis();
        log.seconds = seconds;
        p.recents.add(0, log);
        if (p.recents.size() > 50) {
            p.recents.remove(p.recents.size() - 1);
        }
        if (kind == 2) {
            p.missed++;
        }
        store.markDirty();
    }

    private void handleCallFlag(Player player, boolean isMic, String val) {
        CallSession c = playerCall.get(player.getUniqueId());
        if (c == null) return;
        CallLeg leg = c.legs.get(player.getUniqueId());
        if (leg == null) return;
        int v = parseInt(val, 0);
        if (isMic) leg.mic = v;
        else leg.out = v;
        syncVoice(c);
        broadcastCall(c);
    }

    private void handleVideoToggle(Player player, String val) {
        if (!config.allowVideo()) return;
        CallSession c = playerCall.get(player.getUniqueId());
        if (c == null) return;
        CallLeg leg = c.legs.get(player.getUniqueId());
        if (leg == null) return;
        leg.video = Math.max(0, Math.min(2, parseInt(val, 0)));
        broadcastCall(c);
    }

    private void handleVideoReact(Player player, String val) {
        CallSession c = playerCall.get(player.getUniqueId());
        if (c == null) return;
        CallLeg mine = c.legs.get(player.getUniqueId());
        if (mine == null) return;
        int kind = parseInt(val, 0);
        for (CallLeg leg : c.legs.values()) {
            Player p = Bukkit.getPlayer(leg.id);
            if (p != null) {
                net.sendPeer(p, mine.slot, 1, kind);
            }
        }
    }

    public void handleFrame(Player player, int kind, byte[] data) {
        if (!config.allowVideo() || data.length > config.videoFrameKB() * 1024) {
            return;
        }
        CallSession c = playerCall.get(player.getUniqueId());
        if (c == null || c.state != CallState.LIVE) {
            return;
        }
        CallLeg mine = c.legs.get(player.getUniqueId());
        if (mine == null) return;
        for (CallLeg other : c.legs.values()) {
            if (!other.id.equals(player.getUniqueId())) {
                Player p = Bukkit.getPlayer(other.id);
                if (p != null) {
                    net.sendFeed(p, mine.slot, kind, data);
                }
            }
        }
    }

    private void syncVoice(CallSession c) {
        Set<UUID> live = new HashSet<>();
        Set<UUID> muted = new HashSet<>();
        Set<UUID> loud = new HashSet<>();
        Set<UUID> deaf = new HashSet<>();
        for (CallLeg leg : c.legs.values()) {
            if (!leg.ringing) {
                live.add(leg.id);
                if (leg.mic == 1) muted.add(leg.id);
                if (leg.out == 1) loud.add(leg.id);
                if (leg.out == 2) deaf.add(leg.id);
            }
        }
        if (live.size() >= 2) {
            voice.link(live, muted, loud, deaf);
        }
    }

    private void broadcastCall(CallSession c) {
        long elapsed = c.connectedAt > 0 ? Math.max(0L, (System.currentTimeMillis() - c.connectedAt) / 1000L) : 0L;
        for (CallLeg viewer : c.legs.values()) {
            Player vp = Bukkit.getPlayer(viewer.id);
            if (vp == null) continue;
            CallState viewState = viewer.ringing ? CallState.INCOMING : c.state;
            CallLeg peer = null;
            List<CallLeg> others = new ArrayList<>();
            for (CallLeg l : c.legs.values()) {
                if (!l.id.equals(viewer.id)) {
                    others.add(l);
                    if (peer == null) peer = l;
                }
            }
            String peerNum = peer == null ? "" : store.numberOf(peer.id);
            String peerLabel = peer == null ? null : store.nameOf(peer.id);
            UUID peerUuid = peer == null ? null : peer.id;

            PacketBuf buf = new PacketBuf();
            buf.writeEnum(viewState);
            buf.writeUtf(peerNum, 32);
            buf.writeOptUtf(peerLabel, 64);
            buf.writeOptUuid(peerUuid);
            buf.writeVarLong(elapsed);
            buf.writeByte(viewer.mic);
            buf.writeByte(viewer.out);
            buf.writeBoolean(voice.hasVoice(viewer.id));
            buf.writeBoolean(peer != null && voice.hasVoice(peer.id));
            buf.writeEnum(CallEnd.NONE);
            buf.writeOptUtf(c.serviceName, 64);
            buf.writeCollection(others, (b, m) -> {
                b.writeUtf(store.numberOf(m.id), 32);
                b.writeOptUtf(store.nameOf(m.id), 64);
                b.writeOptUuid(m.id);
                b.writeBoolean(m.ringing);
                b.writeBoolean(voice.hasVoice(m.id));
                b.writeByte(m.slot);
                b.writeByte(m.video);
            });
            buf.writeOptUtf(null, 64);
            buf.writeByte(viewer.slot);
            buf.writeInt(c.lastTalkMask);
            buf.writeOptUtf(null, 64);
            buf.writeByte(viewer.video);
            net.send(vp, PaperNet.S2C_CALL, buf);
        }
    }

    private void sendCallEnded(Player player, String number, CallEnd end) {
        PacketBuf buf = new PacketBuf();
        buf.writeEnum(CallState.ENDED);
        buf.writeUtf(number, 32);
        buf.writeOptUtf(null, 64);
        buf.writeOptUuid(null);
        buf.writeVarLong(0L);
        buf.writeByte(0);
        buf.writeByte(0);
        buf.writeBoolean(false);
        buf.writeBoolean(false);
        buf.writeEnum(end);
        buf.writeOptUtf(null, 64);
        buf.writeVarInt(0);
        buf.writeOptUtf(null, 64);
        buf.writeByte(0);
        buf.writeInt(0);
        buf.writeOptUtf(null, 64);
        buf.writeByte(0);
        net.send(player, PaperNet.S2C_CALL, buf);
    }

    // ==================== CAMERA POSES & SHUTTER ====================

    private void handleCameraPose(Player player, String val) {
        int pose = Math.max(0, Math.min(3, parseInt(val, 0)));
        if (pose == 0) cameraPoses.remove(player.getUniqueId());
        else cameraPoses.put(player.getUniqueId(), pose);
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(player.getEntityId());
        buf.writeByte(pose);
        net.sendToNearby(player, PaperNet.S2C_CUE, buf);
    }

    /** Tell a player who just started seeing {@code target} whether target is holding a phone up. */
    public void onTrack(Player viewer, Player target) {
        Integer pose = cameraPoses.get(target.getUniqueId());
        if (pose != null && pose != 0) {
            PacketBuf buf = new PacketBuf();
            buf.writeVarInt(target.getEntityId());
            buf.writeByte(pose);
            net.send(viewer, PaperNet.S2C_CUE, buf);
        }
    }

    private void handleShutter(Player player, String flash) {
        int kind = "1".equals(flash) ? 9 : 8;
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(player.getEntityId());
        buf.writeByte(kind);
        net.sendToNearby(player, PaperNet.S2C_CUE, buf);
    }

    // ==================== IMAGES, UPLOADS & AVATARS ====================

    public void handleUpload(Player player, int token, int part, int parts, int purpose, byte[] data) {
        if (!config.allowImages() || parts <= 0 || parts > 20 || part < 0 || part >= parts) {
            net.sendUploaded(player, token, 0);
            return;
        }
        String key = player.getUniqueId() + ":" + token;
        UploadBuf ub = uploads.computeIfAbsent(key, k -> new UploadBuf(parts, purpose));
        ub.chunks[part] = data;
        ub.received++;
        if (ub.received < ub.parts) {
            return;
        }
        uploads.remove(key);
        ByteArrayOutputStream assembled = new ByteArrayOutputStream();
        for (byte[] chunk : ub.chunks) {
            if (chunk == null) {
                net.sendUploaded(player, token, 0);
                return;
            }
            assembled.writeBytes(chunk);
        }
        byte[] full = assembled.toByteArray();
        if (full.length > config.maxImageKB() * 1024) {
            net.sendUploaded(player, token, 0);
            return;
        }
        try {
            int imageId = store.saveImage(player.getUniqueId(), purpose, full);
            PhoneStore.Profile me = store.join(player);
            if (purpose == 0) { // profile photo
                me.photo = imageId;
                store.markDirty();
                sendSync(player);
            } else if (purpose == 2) { // bird account photo
                PhoneStore.Account acc = me.birdAccount > 0 ? store.state.accounts.get(me.birdAccount) : null;
                if (acc != null) {
                    acc.photo = imageId;
                    store.markDirty();
                    sendSync(player);
                }
            }
            net.sendUploaded(player, token, imageId);
        } catch (IOException e) {
            net.sendUploaded(player, token, 0);
        }
    }

    public void handleImageAsk(Player player, int imageId) {
        byte[] bytes = store.loadImage(imageId);
        if (bytes != null) {
            net.sendImage(player, imageId, bytes);
        }
    }

    public void handleAvatarAsk(Player player, List<UUID> ids) {
        PacketBuf buf = new PacketBuf();
        buf.writeCollection(ids, (b, id) -> {
            PhoneStore.Profile p = store.profile(id);
            b.writeUUID(id);
            b.writeVarInt(p == null ? 0 : p.photo);
            b.writeVarInt(p == null ? 0 : p.face);
        });
        net.send(player, PaperNet.S2C_AVATAR, buf);
    }

    public void handleFace(Player player, byte[] png) {
        if (png.length == 0 || png.length > 16384) return;
        try {
            PhoneStore.Profile me = store.join(player);
            int old = me.face;
            me.face = store.saveImage(player.getUniqueId(), 3, png);
            if (old > 0) {
                store.deleteImage(old);
            }
            store.markDirty();
        } catch (IOException ignored) {
        }
    }

    // ==================== PINK BIRD ====================

    private void sendBirdFeed(Player player, String beforeStr) {
        if (!config.pinkBird()) return;
        int before = parseInt(beforeStr, 0);
        List<PhoneStore.Post> all = new ArrayList<>();
        for (PhoneStore.Post p : store.state.posts.values()) {
            if (p.parent == 0 && (before <= 0 || p.id < before)) {
                all.add(p);
            }
        }
        all.sort(Comparator.comparingInt((PhoneStore.Post p) -> p.pinned ? 0 : 1).thenComparingInt(p -> -p.id));
        boolean more = all.size() > 25;
        List<PhoneStore.Post> slice = more ? all.subList(0, 25) : all;
        sendBirdPacket(player, 0, 0, more, null, slice);
    }

    private void sendBirdAuthor(Player player, String accStr) {
        int accId = parseInt(accStr, 0);
        PhoneStore.Account acc = store.state.accounts.get(accId);
        List<PhoneStore.Post> posts = new ArrayList<>();
        for (PhoneStore.Post p : store.state.posts.values()) {
            if (p.parent == 0 && p.account == accId) {
                posts.add(p);
            }
        }
        posts.sort((a, b) -> Integer.compare(b.id, a.id));
        sendBirdPacket(player, 1, accId, false, acc, posts);
    }

    private void sendBirdThread(Player player, String postStr) {
        int rootId = parseInt(postStr, 0);
        List<PhoneStore.Post> posts = new ArrayList<>();
        PhoneStore.Post root = store.state.posts.get(rootId);
        if (root != null) {
            posts.add(root);
            for (PhoneStore.Post p : store.state.posts.values()) {
                if (p.parent == rootId) {
                    posts.add(p);
                }
            }
        }
        sendBirdPacket(player, 2, rootId, false, null, posts);
    }

    private void sendBirdPacket(Player player, int mode, int context, boolean more, @Nullable PhoneStore.Account acc, List<PhoneStore.Post> posts) {
        UUID viewer = player.getUniqueId();
        boolean isAdmin = config.isAdmin(player) || player.isOp();
        PacketBuf buf = new PacketBuf();
        buf.writeByte(mode);
        buf.writeVarInt(context);
        buf.writeBoolean(more);
        PaperNet.writeAccount(buf, acc, store);
        buf.writeCollection(posts, (b, p) -> {
            PhoneStore.Account a = store.state.accounts.get(p.account);
            int replies = 0;
            for (PhoneStore.Post r : store.state.posts.values()) {
                if (r.parent == p.id) replies++;
            }
            b.writeVarInt(p.id);
            b.writeVarInt(p.parent);
            b.writeVarInt(p.account);
            b.writeUtf(a == null ? "user" : a.user, 32);
            b.writeUtf(a == null ? "User" : a.name, 64);
            b.writeVarInt(a == null ? 0 : a.photo);
            b.writeLong(p.time);
            b.writeUtf(p.text, 512);
            b.writeVarInt(p.image);
            b.writeVarInt(p.likes.size());
            b.writeBoolean(p.likes.contains(viewer));
            b.writeVarInt(replies);
            b.writeBoolean(isAdmin || (a != null && viewer.equals(a.owner)));
            b.writeBoolean(a != null && a.official);
            b.writeBoolean(p.pinned);
        });
        net.send(player, PaperNet.S2C_BIRD, buf);
    }

    private void handleBirdSignup(Player player, String handle, String display) {
        PhoneStore.Profile me = store.join(player);
        String cleanUser = handle.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        if (cleanUser.length() < 2) {
            net.sendNotice(player, "mcphones.bird.bad_handle");
            return;
        }
        for (PhoneStore.Account existing : store.state.accounts.values()) {
            if (existing.user.equalsIgnoreCase(cleanUser)) {
                net.sendNotice(player, "mcphones.bird.taken");
                return;
            }
        }
        PhoneStore.Account acc = new PhoneStore.Account();
        acc.id = ++store.state.nextAccount;
        acc.owner = me.id;
        acc.user = cleanUser;
        acc.name = display.trim().isEmpty() ? player.getName() : display.trim();
        acc.joined = System.currentTimeMillis();
        store.state.accounts.put(acc.id, acc);
        me.birdAccount = acc.id;
        store.markDirty();
        sendSync(player);
        sendBirdFeed(player, "0");
    }

    private void handleBirdProfile(Player player, String name, String photoStr) {
        PhoneStore.Profile me = store.join(player);
        PhoneStore.Account acc = me.birdAccount > 0 ? store.state.accounts.get(me.birdAccount) : null;
        if (acc == null) return;
        if (!name.trim().isEmpty()) {
            acc.name = name.trim();
        }
        int photo = parseInt(photoStr, -1);
        if (photo >= 0) {
            acc.photo = photo;
        }
        store.markDirty();
        sendSync(player);
    }

    private void handleBirdPost(Player player, String meta, String rawText) {
        if (!config.pinkBird()) return;
        PhoneStore.Profile me = store.join(player);
        if (me.mutedUntil > System.currentTimeMillis()) {
            net.sendNotice(player, "mcphones.notice.muted");
            return;
        }
        PhoneStore.Account acc = me.birdAccount > 0 ? store.state.accounts.get(me.birdAccount) : null;
        if (acc == null) return;
        String text = filterText(rawText.trim());
        String[] parts = meta.split(":", 3);
        int parent = parts.length >= 1 ? parseInt(parts[0], 0) : 0;
        int image = parts.length >= 2 ? parseInt(parts[1], 0) : 0;
        if (text.isEmpty() && image <= 0) return;

        PhoneStore.Post post = new PhoneStore.Post();
        post.id = ++store.state.nextPost;
        post.parent = parent;
        post.account = acc.id;
        post.time = System.currentTimeMillis();
        post.text = text;
        post.image = image;
        store.state.posts.put(post.id, post);
        store.markDirty();

        if (parent > 0) sendBirdThread(player, String.valueOf(parent));
        else sendBirdFeed(player, "0");
    }

    private void handleBirdLike(Player player, String postStr, boolean like) {
        PhoneStore.Post p = store.state.posts.get(parseInt(postStr, 0));
        if (p == null) return;
        if (like) p.likes.add(player.getUniqueId());
        else p.likes.remove(player.getUniqueId());
        store.markDirty();
    }

    private void handleBirdDelete(Player player, String postStr) {
        int id = parseInt(postStr, 0);
        PhoneStore.Post p = store.state.posts.get(id);
        if (p == null) return;
        PhoneStore.Account acc = store.state.accounts.get(p.account);
        if (!config.isAdmin(player) && !player.isOp() && (acc == null || !player.getUniqueId().equals(acc.owner))) {
            return;
        }
        store.state.posts.remove(id);
        store.state.posts.values().removeIf(r -> r.parent == id);
        store.markDirty();
        sendBirdFeed(player, "0");
    }

    private void handleBirdPin(Player player, String postStr, boolean pin) {
        if (!config.isAdmin(player) && !player.isOp()) return;
        PhoneStore.Post p = store.state.posts.get(parseInt(postStr, 0));
        if (p != null) {
            p.pinned = pin;
            store.markDirty();
            sendBirdFeed(player, "0");
        }
    }

    // ==================== NEWS, WEATHER, PINS, LIVE, APPS ====================

    public void sendNews(Player player, int mode, int context) {
        PhoneStore.Profile p = store.join(player);
        int unseen = 0;
        for (PhoneStore.NewsItem item : store.state.news) {
            if (item.time > p.newsSeen) unseen++;
        }
        PacketBuf buf = new PacketBuf();
        buf.writeByte(mode);
        buf.writeVarInt(context);
        buf.writeVarInt(unseen);
        buf.writeCollection(store.state.news, (b, i) -> {
            b.writeVarInt(i.id);
            b.writeLong(i.time);
            b.writeUtf(i.from, 64);
            b.writeUtf(i.text, 512);
        });
        net.send(player, PaperNet.S2C_NEWS, buf);
    }

    public void broadcastNews(String from, String text) {
        PhoneStore.NewsItem item = new PhoneStore.NewsItem();
        item.id = ++store.state.nextNews;
        item.time = System.currentTimeMillis();
        item.from = from;
        item.text = text;
        store.state.news.add(0, item);
        if (store.state.news.size() > 50) {
            store.state.news.remove(store.state.news.size() - 1);
        }
        store.markDirty();
        for (Player p : Bukkit.getOnlinePlayers()) {
            sendNews(p, 1, item.id);
        }
    }

    @SuppressWarnings("removal")
    private void sendWeather(Player player) {
        World w = player.getWorld();
        boolean sky = w.getEnvironment() == World.Environment.NORMAL;
        Boolean cycleVal = w.getGameRuleValue(GameRule.DO_WEATHER_CYCLE);
        boolean cycle = cycleVal == null || cycleVal;
        net.sendWeather(player, sky, cycle, w.getClearWeatherDuration(), w.getWeatherDuration(), w.getThunderDuration(), w.hasStorm(), w.isThundering());
    }

    private void sendPins(Player player) {
        PacketBuf buf = new PacketBuf();
        List<PinEntry> pins = new ArrayList<>();
        Location bed = player.getRespawnLocation();
        if (bed != null && bed.getWorld() != null) {
            pins.add(new PinEntry(2, "", "", 0, bed.getBlockX(), bed.getBlockY(), bed.getBlockZ(), dimKey(bed.getWorld()), 0L));
        }
        buf.writeCollection(pins, (b, p) -> {
            b.writeByte(p.kind);
            b.writeUtf(p.number, 32);
            b.writeUtf(p.thread, 48);
            b.writeVarInt(p.msg);
            b.writeVarInt(p.x);
            b.writeVarInt(p.y);
            b.writeVarInt(p.z);
            b.writeUtf(p.dim, 128);
            b.writeLong(p.time);
        });
        net.send(player, PaperNet.S2C_PINS, buf);
    }

    private void handleLiveStart(Player player, String thread, String minutesStr) {
        if (!config.shareLocation()) return;
        int mins = Math.max(1, Math.min(60, parseInt(minutesStr, 10)));
        String key = player.getUniqueId() + ":" + System.currentTimeMillis();
        LiveShare share = new LiveShare(key, player.getUniqueId(), System.currentTimeMillis() + mins * 60_000L);
        liveShares.put(key, share);
        sendMessage(player, thread, 5, key + "|" + mins);
    }

    private void handleLiveStop(Player player, String key) {
        LiveShare share = liveShares.get(key);
        if (share != null && share.owner.equals(player.getUniqueId())) {
            share.expiresAt = 0L;
        }
    }

    private void handleLiveWatch(Player player, String key, boolean watch) {
        LiveShare share = liveShares.get(key);
        if (share == null) return;
        if (watch) share.watchers.add(player.getUniqueId());
        else share.watchers.remove(player.getUniqueId());
    }

    public void sendApps(Player player) {
        PacketBuf buf = new PacketBuf();
        buf.writeCollection(store.state.apps, (b, app) -> {
            b.writeVarInt(app.id);
            b.writeUtf(app.name, 20);
            b.writeVarInt(app.icon);
            b.writeInt(app.color);
            b.writeUtf(app.title, 48);
            b.writeUtf(app.body, 1000);
            b.writeCollection(app.buttons, (bb, btn) -> {
                bb.writeUtf(btn.label, 24);
                bb.writeByte(btn.kind);
                bb.writeUtf(btn.value, 256);
            });
        });
        net.send(player, PaperNet.S2C_APPS, buf);
    }

    public void handleAppSave(Player player, int id, String name, int icon, int color, String title, String body, List<PhoneStore.AppButton> buttons) {
        if (!config.isAdmin(player)) {
            net.sendNotice(player, "mcphones.notice.not_admin");
            return;
        }
        PhoneStore.ServerApp app = null;
        if (id > 0) {
            for (PhoneStore.ServerApp existing : store.state.apps) {
                if (existing.id == id) {
                    app = existing;
                    break;
                }
            }
        }
        if (app == null) {
            app = new PhoneStore.ServerApp();
            app.id = ++store.state.nextApp;
            store.state.apps.add(app);
        }
        app.name = name;
        app.icon = icon;
        app.color = color;
        app.title = title;
        app.body = body;
        app.buttons = buttons;
        store.markDirty();
        for (Player p : Bukkit.getOnlinePlayers()) {
            sendApps(p);
        }
    }

    private void handleAppRun(Player player, String appIdStr, String btnIdxStr) {
        int appId = parseInt(appIdStr, 0);
        int idx = parseInt(btnIdxStr, -1);
        for (PhoneStore.ServerApp app : store.state.apps) {
            if (app.id == appId && idx >= 0 && idx < app.buttons.size()) {
                PhoneStore.AppButton btn = app.buttons.get(idx);
                String cmd = btn.value.replace("@s", player.getName()).replace("{player}", player.getName());
                if (cmd.startsWith("/")) cmd = cmd.substring(1);
                if (btn.kind == 0) {
                    player.performCommand(cmd);
                } else if (btn.kind == 1) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                }
                return;
            }
        }
    }

    private void handleAppDelete(Player player, String appIdStr) {
        if (!config.isAdmin(player)) return;
        int id = parseInt(appIdStr, 0);
        store.state.apps.removeIf(a -> a.id == id);
        store.markDirty();
        for (Player p : Bukkit.getOnlinePlayers()) {
            sendApps(p);
        }
    }

    private void sendEmptyGames(Player player) {
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(0);
        buf.writeByte(0);
        buf.writeVarInt(0);
        net.send(player, PaperNet.S2C_GAME, buf);
    }

    // ==================== ADMIN APP ====================

    private void sendAdminSnapshot(Player player) {
        if (!config.isAdmin(player)) {
            net.sendNotice(player, "mcphones.notice.not_admin");
            return;
        }
        PacketBuf buf = new PacketBuf();

        // Settings
        List<AdminSetting> settings = List.of(
            AdminSetting.bool("requirePhoneItem", 0, config.requirePhoneItem()),
            AdminSetting.bool("onlinePlayerList", 0, config.onlinePlayerList()),
            AdminSetting.num("ringSeconds", 0, config.ringSeconds(), 5, 120),
            AdminSetting.bool("allowGames", 0, config.allowGames()),
            AdminSetting.num("maxCallSize", 1, config.maxCallSize(), 2, 16),
            AdminSetting.num("roomMicRange", 1, config.roomMicRange(), 2, 32),
            AdminSetting.num("voicemailSeconds", 1, config.voicemailSeconds(), 5, 120),
            AdminSetting.num("voicemailsPerPlayer", 1, config.voicemailsPerPlayer(), 0, 50),
            AdminSetting.bool("allowVideo", 1, config.allowVideo()),
            AdminSetting.num("videoFps", 1, config.videoFps(), 1, 15),
            AdminSetting.num("videoFrameKB", 1, config.videoFrameKB(), 2, 60),
            AdminSetting.num("messagesPerChat", 2, config.messagesPerChat(), 20, 2000),
            AdminSetting.num("maxGroupSize", 2, config.maxGroupSize(), 3, 32),
            AdminSetting.num("voiceMessageSeconds", 2, config.voiceMessageSeconds(), 0, 120),
            AdminSetting.bool("shareLocation", 2, config.shareLocation()),
            AdminSetting.bool("logMessages", 2, config.logMessages()),
            AdminSetting.num("messageBurst", 3, config.messageBurst(), 1, 50),
            AdminSetting.num("messagesPerMinute", 3, config.messagesPerMinute(), 5, 600),
            AdminSetting.bool("blockLinks", 3, config.blockLinks()),
            AdminSetting.list("bannedWords", 3, config.bannedWords()),
            AdminSetting.bool("pinkBird", 4, config.pinkBird()),
            AdminSetting.bool("allowImages", 4, config.allowImages()),
            AdminSetting.num("maxImageKB", 4, config.maxImageKB(), 16, 512),
            AdminSetting.num("postsKept", 4, config.postsKept(), 20, 5000),
            AdminSetting.num("uploadsPerHour", 4, config.uploadsPerHour(), 1, 200),
            AdminSetting.list("admins", 5, config.admins())
        );
        buf.writeCollection(settings, (b, s) -> {
            b.writeUtf(s.key, 64);
            b.writeByte(s.group);
            b.writeByte(s.kind);
            b.writeVarInt(s.val);
            b.writeVarInt(s.min);
            b.writeVarInt(s.max);
            b.writeCollection(s.list, (lb, item) -> lb.writeUtf(item, 128));
        });

        // Reports
        buf.writeCollection(store.state.reports, (b, r) -> {
            b.writeVarInt(r.id);
            b.writeLong(r.time);
            b.writeUtf(store.nameOf(r.reporter), 32);
            b.writeUtf(store.nameOf(r.sender), 32);
            b.writeUUID(r.sender);
            b.writeBoolean(r.post);
            b.writeVarInt(r.msg);
            b.writeUtf(r.text, 512);
        });

        // Players
        List<PhoneStore.Profile> profiles = new ArrayList<>(store.state.profiles.values());
        buf.writeCollection(profiles, (b, p) -> {
            PhoneStore.Account acc = p.birdAccount > 0 ? store.state.accounts.get(p.birdAccount) : null;
            b.writeUUID(p.id);
            b.writeUtf(p.name, 32);
            b.writeUtf(p.number, 32);
            b.writeLong(p.mutedUntil);
            b.writeUtf(acc == null ? "" : acc.user, 32);
            b.writeBoolean(p.photo > 0);
            b.writeLong(p.seen);
        });

        // Services
        buf.writeCollection(config.parsedServices(), (b, s) -> {
            b.writeUtf(s.number(), 32);
            b.writeUtf(s.duty(), 64);
            b.writeUtf(s.name(), 64);
            b.writeUtf("", 32);
            b.writeVarInt(0);
            b.writeUtf("", 32);
        });

        net.send(player, PaperNet.S2C_ADMIN, buf);
    }

    private void handleAdminSet(Player player, String key, String val) {
        if (!config.isAdmin(player)) return;
        if ("true".equalsIgnoreCase(val) || "false".equalsIgnoreCase(val)) {
            config.setBool(key, Boolean.parseBoolean(val));
        } else {
            config.setInt(key, parseInt(val, 0));
        }
        broadcastHello();
        sendAdminSnapshot(player);
    }

    private void handleAdminList(Player player, String key, String item, boolean add) {
        if (!config.isAdmin(player)) return;
        List<String> list = "admins".equals(key) ? config.admins() : config.bannedWords();
        String trimmed = item.trim();
        if (add && !trimmed.isEmpty() && !list.contains(trimmed)) {
            list.add(trimmed);
        } else if (!add) {
            list.removeIf(s -> s.equalsIgnoreCase(trimmed));
        }
        config.setList(key, list);
        broadcastHello();
        sendAdminSnapshot(player);
    }

    private void handleAdminAnnounce(Player player, String from, String text) {
        if (!config.isAdmin(player)) return;
        String sender = from.trim().isEmpty() ? player.getName() : from.trim();
        broadcastNews(sender, text.trim());
    }

    private void handleAdminNewsDelete(Player player, String idStr) {
        if (!config.isAdmin(player)) return;
        int id = parseInt(idStr, 0);
        store.state.news.removeIf(n -> n.id == id);
        store.markDirty();
        for (Player p : Bukkit.getOnlinePlayers()) {
            sendNews(p, 0, 0);
        }
    }

    private void handleAdminMute(Player player, String uuidStr, String minsStr) {
        if (!config.isAdmin(player)) return;
        try {
            UUID id = UUID.fromString(uuidStr);
            PhoneStore.Profile p = store.profile(id);
            if (p != null) {
                int mins = parseInt(minsStr, 0);
                p.mutedUntil = mins <= 0 ? 0L : System.currentTimeMillis() + mins * 60_000L;
                store.markDirty();
                sendAdminSnapshot(player);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void handleAdminDismiss(Player player, String idStr) {
        if (!config.isAdmin(player)) return;
        int id = parseInt(idStr, 0);
        store.state.reports.removeIf(r -> r.id == id);
        store.markDirty();
        sendAdminSnapshot(player);
    }

    private void handleAdminClearReports(Player player) {
        if (!config.isAdmin(player)) return;
        store.state.reports.clear();
        store.markDirty();
        sendAdminSnapshot(player);
    }

    private void handleAdminPhotoReset(Player player, String uuidStr) {
        if (!config.isAdmin(player)) return;
        try {
            UUID id = UUID.fromString(uuidStr);
            PhoneStore.Profile p = store.profile(id);
            if (p != null) {
                p.photo = 0;
                p.face = 0;
                store.markDirty();
                sendAdminSnapshot(player);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void handleAdminNumber(Player player, String uuidStr, String number) {
        if (!config.isAdmin(player)) return;
        try {
            UUID id = UUID.fromString(uuidStr);
            if (store.setNumber(id, number)) {
                Player target = Bukkit.getPlayer(id);
                if (target != null) {
                    sendHello(target);
                    sendSync(target);
                }
                sendAdminSnapshot(player);
            }
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void handleAdminService(Player player, String oldNum, String def) {
        if (!config.isAdmin(player)) return;
        List<String> svcs = config.services();
        String cleanOld = PhoneStore.cleanNumber(oldNum);
        svcs.removeIf(s -> s.startsWith(cleanOld + "|"));
        svcs.add(def);
        config.setList("services", svcs);
        broadcastHello();
        sendAdminSnapshot(player);
    }

    private void handleAdminServiceDelete(Player player, String num) {
        if (!config.isAdmin(player)) return;
        String clean = PhoneStore.cleanNumber(num);
        List<String> svcs = config.services();
        svcs.removeIf(s -> s.startsWith(clean + "|"));
        config.setList("services", svcs);
        broadcastHello();
        sendAdminSnapshot(player);
    }

    private void handleReport(Player player, boolean isPost, String a, String b) {
        PhoneStore.Report r = new PhoneStore.Report();
        r.id = ++store.state.nextReport;
        r.time = System.currentTimeMillis();
        r.reporter = player.getUniqueId();
        r.sender = player.getUniqueId();
        r.post = isPost;
        r.msg = parseInt(a, 0);
        r.text = b;
        store.state.reports.add(r);
        store.markDirty();
        net.sendNotice(player, "mcphones.notice.reported");
    }

    // ==================== HELPERS ====================

    private String filterText(String text) {
        String out = text;
        if (config.blockLinks()) {
            out = out.replaceAll("https?://\\S+", "***");
        }
        for (String bad : config.bannedWords()) {
            if (!bad.isBlank()) {
                out = out.replaceAll("(?i)" + java.util.regex.Pattern.quote(bad.trim()), "***");
            }
        }
        return out;
    }

    private boolean isOnDuty(Player player, String duty) {
        if (player.getScoreboardTags().contains(duty)) {
            return true;
        }
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getEntityTeam(player);
        return team != null && team.getName().equalsIgnoreCase(duty);
    }

    private static String dimKey(World w) {
        return switch (w.getEnvironment()) {
            case NETHER -> "minecraft:the_nether";
            case THE_END -> "minecraft:the_end";
            default -> "minecraft:overworld";
        };
    }

    private static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    // ==================== INTERNAL RECORDS ====================

    private static final class CallSession {
        CallState state = CallState.IDLE;
        long startedAt;
        long connectedAt;
        UUID callerId;
        @Nullable String serviceName;
        int nextSlot;
        int lastTalkMask;
        final Map<UUID, CallLeg> legs = new LinkedHashMap<>();

        CallLeg addLeg(UUID id, boolean ringing) {
            CallLeg leg = new CallLeg(id, ringing, nextSlot++);
            legs.put(id, leg);
            return leg;
        }
    }

    private static final class CallLeg {
        final UUID id;
        boolean ringing;
        final int slot;
        int mic;
        int out;
        int video;

        CallLeg(UUID id, boolean ringing, int slot) {
            this.id = id;
            this.ringing = ringing;
            this.slot = slot;
        }
    }

    private static final class UploadBuf {
        final int parts;
        final int purpose;
        final byte[][] chunks;
        int received;

        UploadBuf(int parts, int purpose) {
            this.parts = parts;
            this.purpose = purpose;
            this.chunks = new byte[parts][];
        }
    }

    private static final class LiveShare {
        final String key;
        final UUID owner;
        long expiresAt;
        final Set<UUID> watchers = new HashSet<>();

        LiveShare(String key, UUID owner, long expiresAt) {
            this.key = key;
            this.owner = owner;
            this.expiresAt = expiresAt;
        }
    }

    private record PinEntry(int kind, String number, String thread, int msg, int x, int y, int z, String dim, long time) {
    }

    private record AdminSetting(String key, int group, int kind, int val, int min, int max, List<String> list) {
        static AdminSetting bool(String key, int group, boolean v) {
            return new AdminSetting(key, group, 0, v ? 1 : 0, 0, 1, List.of());
        }

        static AdminSetting num(String key, int group, int v, int min, int max) {
            return new AdminSetting(key, group, 1, v, min, max, List.of());
        }

        static AdminSetting list(String key, int group, List<String> l) {
            return new AdminSetting(key, group, 2, 0, 0, 0, l);
        }
    }
}
