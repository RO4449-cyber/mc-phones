package com.mcphones.client;

import com.mcphones.Numbers;
import com.mcphones.client.skin.Skins;
import com.mcphones.client.ui.GamePage;
import com.mcphones.client.ui.Glyphs;
import com.mcphones.client.ui.PhoneScreen;
import com.mcphones.client.ui.Ui;
import com.mcphones.item.ModItems;
import com.mcphones.net.ActionPacket;
import com.mcphones.net.AppsPacket;
import com.mcphones.net.CallEventPacket;
import com.mcphones.net.CallPacket;
import com.mcphones.net.ChatPacket;
import com.mcphones.net.GamePacket;
import com.mcphones.net.HelloPacket;
import com.mcphones.net.LinePacket;
import com.mcphones.net.LivePacket;
import com.mcphones.net.MessagePacket;
import com.mcphones.net.Net;
import com.mcphones.net.NewsPacket;
import com.mcphones.net.NotePacket;
import com.mcphones.net.PatchPacket;
import com.mcphones.net.PinsPacket;
import com.mcphones.net.SyncPacket;
import com.mcphones.net.TypingPacket;
import com.mcphones.net.WeatherPacket;
import com.mcphones.server.Calls;
import com.mcphones.server.Live;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

public final class PhoneClient {
    public static String number = "";
    public static boolean needPhone = true;
    public static boolean directory = true;
    public static boolean voice;
    public static boolean voicemail;
    public static boolean hidden;
    public static boolean synced;
    public static int missed;
    public static int noteSeconds;
    public static int groupSize = 10;
    public static boolean places = true;
    public static boolean bird;
    public static boolean images;
    public static int imageKB = 96;
    public static boolean video;
    public static int videoFps = 6;
    public static int videoKB = 12;
    public static int photo;
    public static boolean admin;
    public static boolean games;
    @Nullable
    public static WeatherPacket weather;
    public static long weatherAt;
    public static final List<AppsPacket.Entry> serverApps = new ArrayList<>();
    public static final List<PinsPacket.Pin> pins = new ArrayList<>();
    public static long pinsAt;
    public static final List<GamePacket.View> gameList = new ArrayList<>();
    public static int talking;
    public static int near;
    @Nullable
    public static String banner;
    public static long bannerAt;
    public static final List<NewsPacket.Item> news = new ArrayList<>();
    public static int newsUnseen;
    public static final List<HelloPacket.Service> services = new ArrayList<>();
    public static final List<SyncPacket.Voicemail> voicemails = new ArrayList<>();
    public static int playing = -1;
    public static long playedAt;
    public static final List<SyncPacket.Contact> contacts = new ArrayList<>();
    public static final Set<String> blocked = new HashSet<>();
    public static final Set<String> favorites = new LinkedHashSet<>();
    public static final List<PhoneClient.Convo> convos = new ArrayList<>();
    public static final List<SyncPacket.Recent> recents = new ArrayList<>();
    public static final List<SyncPacket.Person> people = new ArrayList<>();
    @Nullable
    public static String viewing;
    public static final List<ChatPacket.Line> lines = new ArrayList<>();
    public static final List<ChatPacket.Person> members = new ArrayList<>();
    @Nullable
    public static String title;
    public static boolean owner;
    public static boolean linesLoaded;
    public static int linesVersion;
    private static final Map<String, String> FOLLOW = new HashMap<>();
    private static final Map<String, PhoneClient.Typing> TYPING = new HashMap<>();
    private static long typedAt;
    @Nullable
    public static String recording;
    public static long recordedAt;
    @Nullable
    private static String noteThread;
    private static int noteId = -1;
    private static long noteAt;
    private static int noteMillis;
    public static PhoneClient.CallView call = PhoneClient.CallView.NONE;

    private static MutableComponent tr(String key, Object... args) {
        return Skins.current().tr(key, args);
    }

    public static void open() {
        open(null);
    }

    public static void open(@Nullable Identifier skin) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (!hasPhone()) {
                mc.player.displayClientMessage(tr("mcphones.notice.no_phone"), true);
            } else {
                mc.setScreen(new PhoneScreen(Skins.get(skin)));
            }
        }
    }

    public static boolean isPaperPhone(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return false;
        }
        CompoundTag tag = cd.copyTag();
        if (tag.contains("mcphones_phone") || tag.contains("isaacphone_phone")) {
            return true;
        }
        CompoundTag bukkit = tag.getCompoundOrEmpty("PublicBukkitValues");
        return bukkit.contains("mcphones:phone") || bukkit.contains("isaacphone:phone");
    }

    /** True on a Paper/Spigot (non-Fabric) server, where the mod's own items don't exist. */
    public static boolean pluginServer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hasSingleplayerServer() || mc.getConnection() == null) {
            return false;
        }
        String brand = mc.getConnection().serverBrand();
        return brand == null || !brand.toLowerCase(java.util.Locale.ROOT).contains("fabric");
    }

    /** The mod's phone item, swapped for the plugin's phone (a tagged clock) when the server is Paper. */
    public static ItemStack forServer(ItemStack stack) {
        if (stack.isEmpty() || !pluginServer()
            || !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(com.mcphones.MCPhones.id("x").getNamespace())) {
            return stack;
        }
        ItemStack phone = new ItemStack(net.minecraft.world.item.Items.CLOCK);
        phone.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Phone")
            .withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.WHITE)));
        phone.set(DataComponents.ITEM_MODEL, com.mcphones.MCPhones.id("phone"));
        phone.set(DataComponents.MAX_STACK_SIZE, 1);
        CompoundTag bukkit = new CompoundTag();
        bukkit.putByte("mcphones:phone", (byte)1);
        CompoundTag tag = new CompoundTag();
        tag.put("PublicBukkitValues", bukkit);
        phone.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return phone;
    }

    public static boolean hasPhone() {
        Minecraft mc = Minecraft.getInstance();
        if (!needPhone) {
            return true;
        }
        if (mc.player == null) {
            return false;
        }
        if (mc.player.getInventory().contains(ModItems.PHONES)) {
            return true;
        }
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            if (isPaperPhone(mc.player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }

    public static void hello(HelloPacket msg) {
        number = msg.number();
        needPhone = msg.needPhone();
        directory = msg.directory();
        voice = msg.voice();
        voicemail = msg.voicemail();
        services.clear();
        services.addAll(msg.services());
        noteSeconds = msg.noteSeconds();
        groupSize = msg.groupSize();
        places = msg.places();
        bird = msg.bird();
        images = msg.images();
        imageKB = msg.imageKB();
        admin = msg.admin();
        video = msg.video();
        videoFps = msg.videoFps();
        videoKB = msg.videoKB();
        games = msg.games();
    }

    public static void weather(WeatherPacket msg) {
        weather = msg;
        Minecraft mc = Minecraft.getInstance();
        weatherAt = mc.level == null ? 0L : mc.level.getGameTime();
    }

    public static void apps(AppsPacket msg) {
        serverApps.clear();
        serverApps.addAll(msg.apps());
    }

    @Nullable
    public static AppsPacket.Entry serverApp(int id) {
        for (AppsPacket.Entry e : serverApps) {
            if (e.id() == id) {
                return e;
            }
        }

        return null;
    }

    public static void pins(PinsPacket msg) {
        pins.clear();
        pins.addAll(msg.pins());
        pinsAt = Util.getMillis();
    }

    public static void games(GamePacket msg) {
        GamePacket.View game = null;

        for (GamePacket.View v : gameList) {
            if (v.id() == msg.about()) {
                game = v;
            }
        }

        gameList.clear();
        gameList.addAll(msg.games());
        if (msg.event() != 0) {
            for (GamePacket.View vx : gameList) {
                if (vx.id() == msg.about()) {
                    game = vx;
                }
            }

            String who = game == null ? "" : display(game.opponent());
            String kind = game == null ? "" : Skins.current().tr("mcphones.games.kind." + game.kind()).getString();

            String key = switch (msg.event()) {
                case 1 -> "mcphones.games.toast.invited";
                case 2 -> "mcphones.games.toast.started";
                case 3 -> "mcphones.games.toast.turn";
                case 4 -> "mcphones.games.toast.over";
                default -> "mcphones.games.toast.declined";
            };
            if (!(
                Minecraft.getInstance().screen instanceof PhoneScreen screen && screen.page() instanceof GamePage open && game != null && open.id() == game.id()
            )) {
                PhoneToast.app(Glyphs.GAMEPAD, -2068390, who, Skins.current().tr(key, kind).getString());
                if (msg.event() == 1 || msg.event() == 3) {
                    Tones.message();
                }
            }
        }
    }

    public static int gameInvites() {
        int n = 0;

        for (GamePacket.View v : gameList) {
            if (v.state() == 0 && !v.host() || v.myTurn()) {
                n++;
            }
        }

        return n;
    }

    public static void sync(SyncPacket msg) {
        contacts.clear();
        contacts.addAll(msg.contacts());
        contacts.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        blocked.clear();
        blocked.addAll(msg.blocked());
        favorites.clear();
        favorites.addAll(msg.favorites());
        convos.clear();

        for (SyncPacket.Convo c : msg.convos()) {
            convos.add(new PhoneClient.Convo(c.thread(), c.label(), c.id(), c.last(), c.kind(), c.fromNumber(), c.fromLabel(), c.time(), c.mine(), c.unread()));
        }

        recents.clear();
        recents.addAll(msg.recents());
        people.clear();
        people.addAll(msg.people());
        missed = msg.missed();
        hidden = msg.hidden();
        voicemails.clear();
        voicemails.addAll(msg.voicemails());
        photo = msg.photo();
        BirdClient.me = msg.bird();
        if (!BirdClient.watching) {
            BirdClient.unseen = msg.birdNew();
        }

        synced = true;
        if (viewing != null) {
            convo(viewing).ifPresent(cx -> cx.unread = 0);
        }
    }

    public static void chat(ChatPacket msg) {
        if (msg.thread().equals(viewing)) {
            lines.clear();
            lines.addAll(msg.lines());
            members.clear();
            members.addAll(msg.people());
            title = msg.title();
            owner = msg.admin();
            linesLoaded = true;
            linesVersion++;
        }
    }

    public static void message(MessagePacket msg) {
        ChatPacket.Line line = msg.line();
        ChatPacket.Person from = msg.from();
        String fromNumber = from == null ? "" : from.number();
        String fromLabel = from == null ? null : from.label();
        PhoneClient.Convo convo = convo(msg.thread()).orElse(null);
        if (convo == null) {
            convo = new PhoneClient.Convo(msg.thread(), msg.label(), msg.id(), line.text(), line.kind(), fromNumber, fromLabel, line.time(), msg.mine(), 0);
        } else {
            convos.remove(convo);
            convo.last = line.text();
            convo.kind = line.kind();
            convo.fromNumber = fromNumber;
            convo.fromLabel = fromLabel;
            convo.time = line.time();
            convo.mine = msg.mine();
            if (msg.label() != null) {
                convo.label = msg.label();
            }

            if (msg.id() != null) {
                convo.id = msg.id();
            }
        }

        convos.add(0, convo);
        boolean group = convo.group();
        PhoneClient.Typing typing = TYPING.get(msg.thread());
        if (typing != null && (!group || typing.number().equals(fromNumber))) {
            TYPING.remove(msg.thread());
        }

        boolean here = msg.thread().equals(viewing);
        if (here && linesLoaded) {
            lines.add(new ChatPacket.Line(line.id(), msg.mine() ? -1 : sender(from), line.time(), line.kind(), line.text()));
            linesVersion++;
            if (group && msg.label() != null) {
                title = msg.label();
            }

            if (group && line.kind() == 4) {
                Net.toServer(ActionPacket.of(ActionPacket.Op.CHAT, msg.thread()));
            }
        }

        if (!msg.mine() && line.kind() != 4) {
            if (here && Minecraft.getInstance().screen instanceof PhoneScreen) {
                Net.toServer(ActionPacket.of(ActionPacket.Op.READ, msg.thread()));
                Tones.bubble();
            } else {
                convo.unread++;
                if (hasPhone()) {
                    Tones.message();
                    if ((Boolean)ClientConfig.POPUPS.get() && !dnd()) {
                        PhoneToast.message(name(convo.thread, convo.label), preview(convo), group ? null : convo.id);
                    }
                }
            }
        }
    }

    private static int sender(@Nullable ChatPacket.Person from) {
        if (from == null) {
            return 0;
        } else {
            for (int i = 0; i < members.size(); i++) {
                if (members.get(i).number().equals(from.number())) {
                    return i;
                }
            }

            members.add(from);
            return members.size() - 1;
        }
    }

    public static void typing(TypingPacket msg) {
        TYPING.put(msg.thread(), new PhoneClient.Typing(msg.number(), msg.label(), Util.getMillis() + 4000L));
    }

    @Nullable
    public static PhoneClient.Typing typingIn(String thread) {
        PhoneClient.Typing t = TYPING.get(thread);
        if (t == null) {
            return null;
        } else if (Util.getMillis() > t.until()) {
            TYPING.remove(thread);
            return null;
        } else {
            return t;
        }
    }

    public static void typed(String thread) {
        long now = Util.getMillis();
        if (now - typedAt >= 2500L) {
            typedAt = now;
            Net.toServer(ActionPacket.of(ActionPacket.Op.TYPING, thread));
        }
    }

    public static void note(NotePacket msg) {
        if (msg.recording()) {
            recording = msg.thread();
            recordedAt = Util.getMillis();
            Tones.beep();
        } else if (msg.thread().equals(recording)) {
            recording = null;
        }
    }

    public static void opened(String thread) {
        if (Minecraft.getInstance().screen instanceof PhoneScreen screen) {
            screen.opened(thread);
        }
    }

    public static void call(CallPacket msg) {
        PhoneClient.CallView old = call;
        long now = Util.getMillis();
        boolean same = old.state() == msg.state() && (msg.state() == Calls.State.LIVE || msg.state() == Calls.State.RECORDING);
        long start = same ? old.start() : now - msg.elapsed();
        boolean carry = msg.number().equals(old.number());
        String label = msg.label() != null ? msg.label() : (carry ? old.label() : null);
        UUID id = msg.id() != null ? msg.id() : (carry ? old.id() : null);
        String service = msg.service() != null ? msg.service() : (msg.state() == Calls.State.ENDED && carry ? old.service() : null);
        String heading = msg.title() != null ? msg.title() : (msg.state() == Calls.State.ENDED && carry ? old.title() : null);
        String via = msg.via() != null ? msg.via() : (msg.state() == Calls.State.ENDED && carry ? old.via() : null);
        call = new PhoneClient.CallView(
            msg.state(),
            msg.number(),
            label,
            id,
            start,
            msg.mic(),
            msg.out(),
            msg.myVoice(),
            msg.peerVoice(),
            msg.end(),
            now,
            service,
            msg.members(),
            heading,
            msg.slot(),
            via,
            msg.video()
        );
        talking = msg.state() == Calls.State.LIVE ? msg.talking() : 0;
        if (msg.state() != Calls.State.LIVE) {
            near = 0;
            CallSound.forget();
        }

        if (!call.active()) {
            banner = null;
        }

        if (msg.state() == Calls.State.LIVE && old.state() != Calls.State.LIVE) {
            Tones.connected();
        }

        if (msg.state() == Calls.State.RECORDING && old.state() != Calls.State.RECORDING) {
            Tones.beep();
        }

        if (msg.state() == Calls.State.ENDED && old.active()) {
            Tones.ended();
        }

        if (msg.state() == Calls.State.INCOMING && old.state() != Calls.State.INCOMING) {
            if (Camera.active()) {
                Camera.close(true);
            } else {
                PhoneToast.ringing();
            }
        }

        Video.call(old, call);
        if (Minecraft.getInstance().screen instanceof PhoneScreen screen) {
            screen.callChanged(old.state());
        }
    }

    public static void talk(int mask) {
        if (call.state() == Calls.State.LIVE) {
            talking = mask;
        }
    }

    public static void lines(LinePacket msg) {
        if (call.state() == Calls.State.LIVE) {
            near = msg.near();
            CallSound.levels(msg.levels());
        }
    }

    public static void callEvent(CallEventPacket msg) {
        if (call.state() == Calls.State.LIVE) {
            CallPacket.Member who = msg.who();
            String name = who.number().isEmpty() && who.label() == null ? tr("mcphones.call.unknown").getString() : name(who.number(), who.label());
            boolean joined = msg.kind() == 0;
            banner = tr(joined ? "mcphones.call.joined" : "mcphones.call.left", name).getString();
            bannerAt = Util.getMillis();
            if (joined) {
                Tones.joined();
            } else {
                Tones.left();
            }
        }
    }

    @Nullable
    public static String banner() {
        if (banner != null && Util.getMillis() - bannerAt > 3500L) {
            banner = null;
        }

        return banner;
    }

    public static void news(NewsPacket msg) {
        switch (msg.mode()) {
            case 0:
                news.clear();
                news.addAll(msg.items());
                break;
            case 1:
                news.removeIf(n -> msg.items().stream().anyMatch(i -> i.id() == n.id()));
                news.addAll(0, msg.items());

                while (news.size() > 30) {
                    news.remove(news.size() - 1);
                }

                if (!msg.items().isEmpty() && hasPhone()) {
                    NewsPacket.Item item = msg.items().get(0);
                    Tones.message();
                    PhoneToast.news(item.from().isEmpty() ? tr("mcphones.news.title").getString() : item.from(), item.text());
                }
                break;
            case 2:
                news.removeIf(n -> n.id() == msg.context());
        }

        newsUnseen = msg.unseen();
    }

    public static void seenNews() {
        if (newsUnseen != 0 && !news.isEmpty()) {
            newsUnseen = 0;
            act(ActionPacket.Op.NEWS_SEEN, String.valueOf(news.get(0).id()));
        }
    }

    public static void recent(SyncPacket.Recent recent) {
        recents.add(0, recent);

        while (recents.size() > 50) {
            recents.remove(recents.size() - 1);
        }

        if (recent.kind() == 2) {
            missed++;
        }
    }

    public static void voicemail(SyncPacket.Voicemail entry) {
        voicemails.removeIf(v -> v.id() == entry.id());
        voicemails.add(0, entry);
        if (hasPhone()) {
            Tones.message();
            if ((Boolean)ClientConfig.POPUPS.get() && !dnd()) {
                PhoneToast.voicemail(name(entry.number(), entry.label()), entry.uuid());
            }
        }
    }

    public static int unheard() {
        int n = 0;

        for (SyncPacket.Voicemail v : voicemails) {
            if (!v.heard()) {
                n++;
            }
        }

        return n;
    }

    public static void play(SyncPacket.Voicemail entry) {
        noteId = -1;
        if (playing == entry.id()) {
            act(ActionPacket.Op.VM_STOP);
            playing = -1;
        } else {
            playing = entry.id();
            playedAt = Util.getMillis();
            act(ActionPacket.Op.VM_PLAY, String.valueOf(entry.id()));

            for (int i = 0; i < voicemails.size(); i++) {
                SyncPacket.Voicemail v = voicemails.get(i);
                if (v.id() == entry.id() && !v.heard()) {
                    voicemails.set(i, new SyncPacket.Voicemail(v.id(), v.number(), v.label(), v.uuid(), v.time(), v.millis(), true));
                }
            }
        }
    }

    public static void playNote(String thread, ChatPacket.Line line) {
        playing = -1;
        if (thread.equals(noteThread) && noteId == line.id()) {
            act(ActionPacket.Op.NOTE_STOP);
            noteId = -1;
        } else {
            noteThread = thread;
            noteId = line.id();
            noteAt = Util.getMillis();
            noteMillis = millis(line.text());
            act(ActionPacket.Op.NOTE_PLAY, thread, String.valueOf(line.id()));
        }
    }

    public static float noteProgress(String thread, int id) {
        return noteId == id && thread.equals(noteThread) ? Math.min(1.0F, (float)(Util.getMillis() - noteAt) / Math.max(1, noteMillis)) : -1.0F;
    }

    public static int millis(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException var2) {
            return 0;
        }
    }

    public static void notice(String key) {
        notice(key, "");
    }

    public static void notice(String key, String arg) {
        Minecraft mc = Minecraft.getInstance();
        Component text = arg.isEmpty() ? tr(key) : tr(key, arg);
        if (mc.screen instanceof PhoneScreen screen) {
            screen.notice(text);
        } else if (mc.player != null) {
            mc.player.displayClientMessage(text, true);
        }
    }

    public static void patch(PatchPacket msg) {
        if (msg.thread().equals(viewing) && linesLoaded) {
            for (int i = 0; i < lines.size(); i++) {
                ChatPacket.Line line = lines.get(i);
                if (line.id() == msg.id()) {
                    lines.set(i, line.with(msg.text(), msg.reactions(), msg.reacted()));
                    linesVersion++;
                    break;
                }
            }
        }

        if (msg.toMine() && msg.react() >= 0) {
            if (msg.thread().equals(viewing) && Minecraft.getInstance().screen instanceof PhoneScreen) {
                Tones.bubble();
            } else if (hasPhone() && !dnd()) {
                Tones.message();
                if ((Boolean)ClientConfig.POPUPS.get()) {
                    PhoneToast.message(name(msg.byNumber(), msg.byLabel()), tr("mcphones.react.toast." + msg.react()).getString(), idFor(msg.byNumber()));
                }
            }
        }
    }

    public static void follow(String thread, int msg, String label) {
        String key = Live.key(thread, msg);
        if (Waypoint.following(key)) {
            Waypoint.clear();
            Net.toServer(ActionPacket.of(ActionPacket.Op.LIVE_UNWATCH));
            notice("mcphones.waypoint.stopped");
        } else {
            FOLLOW.put(key, label);
            Net.toServer(new ActionPacket(ActionPacket.Op.LIVE_WATCH, thread, String.valueOf(msg)));
        }
    }

    public static void live(LivePacket msg) {
        if (msg.ended()) {
            FOLLOW.remove(msg.key());
            if (Waypoint.following(msg.key())) {
                Waypoint.clear();
                notice("mcphones.waypoint.live_ended");
            }
        } else if (Waypoint.following(msg.key())) {
            Waypoint.move(msg.x(), msg.y(), msg.z(), msg.dimension());
        } else {
            String label = FOLLOW.remove(msg.key());
            if (label != null) {
                Waypoint.follow(msg.key(), new Waypoint.Target(msg.x(), msg.y(), msg.z(), msg.dimension(), label));
                notice("mcphones.waypoint.started");
            }
        }
    }

    public static void tick() {
        Tones.tick();
        Pictures.tick();
        Alarms.tick();
        long keep = call.offersVoicemail() ? 8000L : 2400L;
        if (call.state() == Calls.State.ENDED && Util.getMillis() - call.at() > keep) {
            call = PhoneClient.CallView.NONE;
        }

        if (playing >= 0) {
            SyncPacket.Voicemail current = null;

            for (SyncPacket.Voicemail v : voicemails) {
                if (v.id() == playing) {
                    current = v;
                }
            }

            if (current == null || Util.getMillis() - playedAt > current.millis() + 400) {
                playing = -1;
            }
        }

        if (noteId >= 0 && Util.getMillis() - noteAt > noteMillis + 400) {
            noteId = -1;
        }
    }

    public static void reset() {
        number = "";
        synced = false;
        FOLLOW.clear();
        missed = 0;
        hidden = false;
        playing = -1;
        noteId = -1;
        recording = null;
        voicemails.clear();
        services.clear();
        contacts.clear();
        blocked.clear();
        favorites.clear();
        convos.clear();
        recents.clear();
        people.clear();
        TYPING.clear();
        closeChat();
        call = PhoneClient.CallView.NONE;
        photo = 0;
        admin = false;
        games = false;
        weather = null;
        serverApps.clear();
        pins.clear();
        gameList.clear();
        talking = 0;
        near = 0;
        CallSound.forget();
        banner = null;
        news.clear();
        newsUnseen = 0;
        Waypoint.clear();
        MapTiles.forget();
        SavedPins.reset();
        Pictures.reset();
        BirdClient.reset();
        AdminClient.reset();
        Uploads.reset();
    }

    public static void requestSync() {
        Net.toServer(ActionPacket.of(ActionPacket.Op.SYNC));
    }

    public static void openChat(String thread) {
        viewing = thread;
        lines.clear();
        members.clear();
        title = null;
        owner = false;
        linesLoaded = false;
        convo(thread).ifPresent(c -> c.unread = 0);
        Net.toServer(ActionPacket.of(ActionPacket.Op.CHAT, thread));
    }

    public static void closeChat() {
        viewing = null;
        lines.clear();
        members.clear();
        title = null;
        owner = false;
        linesLoaded = false;
    }

    public static void send(String thread, String text) {
        Net.toServer(new ActionPacket(ActionPacket.Op.SEND, thread, text));
        typedAt = 0L;
        Tones.sent();
    }

    public static void dial(String raw) {
        dial(raw, null);
    }

    public static void dial(String raw, @Nullable HelloPacket.Service as) {
        if (!call.active()) {
            long now = Util.getMillis();
            if (raw.startsWith("g")) {
                String label = labelFor(raw);
                call = new PhoneClient.CallView(
                    Calls.State.OUTGOING, raw, label, null, now, 0, 0, true, true, Calls.End.NONE, now, null, List.of(), label, -1, null, 0
                );
                Net.toServer(ActionPacket.of(ActionPacket.Op.DIAL, raw));
            } else {
                String digits = Numbers.clean(raw);
                if (!digits.isEmpty()) {
                    String service = serviceName(digits);
                    call = new PhoneClient.CallView(
                        Calls.State.OUTGOING,
                        digits,
                        service != null ? service : labelFor(digits),
                        service != null ? null : idFor(digits),
                        now,
                        0,
                        0,
                        true,
                        true,
                        Calls.End.NONE,
                        now,
                        service,
                        List.of(),
                        null,
                        -1,
                        as == null ? null : as.name(),
                        0
                    );
                    Net.toServer(new ActionPacket(ActionPacket.Op.DIAL, digits, as == null ? "" : as.number()));
                }
            }
        }
    }

    public static List<HelloPacket.Service> staffed() {
        List<HelloPacket.Service> out = new ArrayList<>();

        for (HelloPacket.Service s : services) {
            if (s.staff()) {
                out.add(s);
            }
        }

        return out;
    }

    @Nullable
    public static HelloPacket.Service staffed(@Nullable HelloPacket.Service as) {
        if (as == null) {
            return null;
        } else {
            for (HelloPacket.Service s : services) {
                if (s.staff() && s.number().equals(as.number())) {
                    return s;
                }
            }

            return null;
        }
    }

    public static void act(ActionPacket.Op op) {
        Net.toServer(ActionPacket.of(op));
    }

    public static void act(ActionPacket.Op op, String a) {
        Net.toServer(ActionPacket.of(op, a));
    }

    public static void act(ActionPacket.Op op, String a, String b) {
        Net.toServer(new ActionPacket(op, a, b));
    }

    public static Optional<PhoneClient.Convo> convo(String thread) {
        for (PhoneClient.Convo c : convos) {
            if (c.thread.equals(thread)) {
                return Optional.of(c);
            }
        }

        return Optional.empty();
    }

    @Nullable
    public static String contactName(String number) {
        for (SyncPacket.Contact c : contacts) {
            if (c.number().equals(number)) {
                return c.name();
            }
        }

        return null;
    }

    public static boolean saved(String number) {
        return contactName(number) != null;
    }

    public static boolean favorite(String number) {
        return favorites.contains(number) && saved(number);
    }

    public static String name(String number, @Nullable String label) {
        if (number.startsWith("g")) {
            return label != null && !label.isEmpty() ? label : tr("mcphones.group.default").getString();
        } else if (!number.isEmpty() || label != null && !label.isEmpty()) {
            String saved = contactName(number);
            if (saved != null) {
                return saved;
            } else {
                return label != null && !label.isEmpty() ? label : Numbers.pretty(number);
            }
        } else {
            return tr("mcphones.call.unknown").getString();
        }
    }

    @Nullable
    private static String labelFor(String number) {
        for (SyncPacket.Person p : people) {
            if (p.number().equals(number)) {
                return p.name();
            }
        }

        for (PhoneClient.Convo c : convos) {
            if (c.thread.equals(number)) {
                return c.label;
            }
        }

        for (SyncPacket.Recent r : recents) {
            if (r.number().equals(number)) {
                return r.label();
            }
        }

        return null;
    }

    @Nullable
    public static UUID idFor(String number) {
        for (SyncPacket.Contact c : contacts) {
            if (c.number().equals(number) && c.id() != null) {
                return c.id();
            }
        }

        for (SyncPacket.Person p : people) {
            if (p.number().equals(number)) {
                return p.id();
            }
        }

        for (PhoneClient.Convo cx : convos) {
            if (cx.thread.equals(number) && cx.id != null) {
                return cx.id;
            }
        }

        for (SyncPacket.Recent r : recents) {
            if (r.number().equals(number) && r.id() != null) {
                return r.id();
            }
        }

        return null;
    }

    @Nullable
    public static String serviceName(String number) {
        for (HelloPacket.Service s : services) {
            if (s.number().equals(number)) {
                return s.name();
            }
        }

        return null;
    }

    public static String display(String number) {
        return name(number, labelFor(number));
    }

    public static String body(int kind, String text) {
        return switch (kind) {
            case 1 -> tr("mcphones.chat.voice").getString() + " " + Ui.duration(Math.max(1, millis(text) / 1000));
            case 2 -> tr("mcphones.chat.place").getString();
            case 3 -> tr("mcphones.chat.card", cardName(text)).getString();
            case 4 -> event(text).getString();
            case 5 -> tr("mcphones.chat.photo").getString();
            case 6 -> tr("mcphones.chat.live").getString();
            default -> text;
        };
    }

    public static String preview(PhoneClient.Convo c) {
        String body = body(c.kind, c.last);
        if (c.kind == 4) {
            return body;
        } else if (c.mine) {
            return tr("mcphones.chats.you", body).getString();
        } else {
            return c.group() && !c.fromNumber.isEmpty() ? tr("mcphones.chats.from", name(c.fromNumber, c.fromLabel), body).getString() : body;
        }
    }

    public static String[] card(String text) {
        String[] parts = text.split("\\|", -1);
        return new String[]{parts[0], parts.length > 1 ? parts[1] : "", parts.length > 2 ? parts[2] : ""};
    }

    public static String cardName(String text) {
        String[] c = card(text);
        String saved = contactName(c[0]);
        if (saved != null) {
            return saved;
        } else {
            return c[1].isEmpty() ? name(c[0], null) : c[1];
        }
    }

    public static Component event(String data) {
        String[] p = data.split("\\|", 6);
        return p.length < 6
            ? Component.empty()
            : tr("mcphones.event." + p[0], who(p[1], p[2], "mcphones.event.you"), who(p[3], p[4], "mcphones.event.you_target"), p[5]);
    }

    private static String who(String number, String label, String self) {
        if (number.isEmpty()) {
            return "";
        } else {
            return number.equals(PhoneClient.number) ? tr(self).getString() : name(number, label.isEmpty() ? null : label);
        }
    }

    public static String dimension(String id) {
        return switch (id) {
            case "minecraft:overworld" -> tr("mcphones.dimension.overworld").getString();
            case "minecraft:the_nether" -> tr("mcphones.dimension.nether").getString();
            case "minecraft:the_end" -> tr("mcphones.dimension.end").getString();
            default -> id.substring(id.indexOf(58) + 1).replace('_', ' ');
        };
    }

    public static boolean online(@Nullable UUID id) {
        Minecraft mc = Minecraft.getInstance();
        return id != null && mc.getConnection() != null && mc.getConnection().getPlayerInfo(id) != null;
    }

    public static int unread() {
        int n = 0;

        for (PhoneClient.Convo c : convos) {
            if (!blocked.contains(c.thread)) {
                n += c.unread;
            }
        }

        return n;
    }

    public static boolean lit() {
        return call.state() == Calls.State.INCOMING || unread() > 0;
    }

    public static boolean dnd() {
        if ((Boolean)ClientConfig.FOCUS.get()) {
            return true;
        } else if (!(Boolean)ClientConfig.DND.get()) {
            return false;
        } else {
            int from = (Integer)ClientConfig.DND_FROM.get();
            int to = (Integer)ClientConfig.DND_TO.get();
            LocalTime t = LocalTime.now();
            int now = t.getHour() * 60 + t.getMinute();
            return from <= to ? now >= from && now < to : now >= from || now < to;
        }
    }

    public static boolean ringQuiet() {
        return ClientConfig.SILENT.get() ? true : dnd() && (!(Boolean)ClientConfig.DND_FAVORITES.get() || !favorite(call.number()));
    }

    public static String endKey(Calls.End end) {
        return "mcphones.end." + end.name().toLowerCase(Locale.ROOT);
    }

    private PhoneClient() {
    }

    public record CallView(
        Calls.State state,
        String number,
        @Nullable String label,
        @Nullable UUID id,
        long start,
        int mic,
        int out,
        boolean myVoice,
        boolean peerVoice,
        Calls.End end,
        long at,
        @Nullable String service,
        List<CallPacket.Member> members,
        @Nullable String title,
        int slot,
        @Nullable String via,
        int video
    ) {
        public static final PhoneClient.CallView NONE = new PhoneClient.CallView(
            Calls.State.IDLE, "", null, null, 0L, 0, 0, true, true, Calls.End.NONE, 0L, null, List.of(), null, -1, null, 0
        );

        public boolean muted() {
            return this.mic == 1;
        }

        public boolean speaker() {
            return this.out == 2;
        }

        public boolean talking(int who) {
            return this.state == Calls.State.LIVE && who >= 0 && (PhoneClient.talking & 1 << who) != 0;
        }

        public boolean active() {
            return this.state == Calls.State.OUTGOING
                || this.state == Calls.State.INCOMING
                || this.state == Calls.State.LIVE
                || this.state == Calls.State.RECORDING;
        }

        public int seconds() {
            return this.state != Calls.State.LIVE && this.state != Calls.State.RECORDING ? 0 : (int)((Util.getMillis() - this.start) / 1000L);
        }

        public boolean group() {
            return this.service == null && this.members.size() > 1;
        }

        public boolean official() {
            return this.via != null && this.via.equals(PhoneClient.serviceName(this.number));
        }

        public boolean offersVoicemail() {
            return PhoneClient.voicemail
                && this.state == Calls.State.ENDED
                && !this.number.isEmpty()
                && !this.number.startsWith("g")
                && this.service == null
                && this.via == null
                && (this.end == Calls.End.NO_ANSWER || this.end == Calls.End.DECLINED || this.end == Calls.End.BUSY || this.end == Calls.End.UNREACHABLE);
        }
    }

    public static final class Convo {
        public final String thread;
        @Nullable
        public String label;
        @Nullable
        public UUID id;
        public String last;
        public int kind;
        public String fromNumber;
        @Nullable
        public String fromLabel;
        public long time;
        public boolean mine;
        public int unread;

        Convo(
            String thread,
            @Nullable String label,
            @Nullable UUID id,
            String last,
            int kind,
            String fromNumber,
            @Nullable String fromLabel,
            long time,
            boolean mine,
            int unread
        ) {
            this.thread = thread;
            this.label = label;
            this.id = id;
            this.last = last;
            this.kind = kind;
            this.fromNumber = fromNumber;
            this.fromLabel = fromLabel;
            this.time = time;
            this.mine = mine;
            this.unread = unread;
        }

        public boolean group() {
            return this.thread.startsWith("g");
        }
    }

    public record Typing(String number, @Nullable String label, long until) {
    }
}
