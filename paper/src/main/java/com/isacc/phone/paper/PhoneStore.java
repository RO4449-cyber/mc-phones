package com.isacc.phone.paper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public final class PhoneStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Random RNG = new Random();

    private final IsaacPhonePlugin plugin;
    private final Path dataFile;
    private final Path imagesDir;
    public State state = new State();
    private boolean dirty;

    public PhoneStore(IsaacPhonePlugin plugin) {
        this.plugin = plugin;
        this.dataFile = plugin.getDataFolder().toPath().resolve("data.json");
        this.imagesDir = plugin.getDataFolder().toPath().resolve("images");
        load();
    }

    public void load() {
        try {
            Files.createDirectories(this.imagesDir);
            if (Files.exists(this.dataFile)) {
                String json = Files.readString(this.dataFile, StandardCharsets.UTF_8);
                State loaded = GSON.fromJson(json, State.class);
                if (loaded != null) {
                    this.state = loaded;
                }
            }
        } catch (Exception e) {
            this.plugin.getLogger().warning("Failed to load IsaacPhone data.json: " + e.getMessage());
        }
        rebuildIndexes();
    }

    public void save() {
        if (!this.dirty) {
            return;
        }
        this.dirty = false;
        try {
            Files.createDirectories(this.dataFile.getParent());
            Files.writeString(this.dataFile, GSON.toJson(this.state), StandardCharsets.UTF_8);
        } catch (Exception e) {
            this.plugin.getLogger().warning("Failed to save IsaacPhone data.json: " + e.getMessage());
        }
    }

    public void forceSave() {
        this.dirty = true;
        save();
    }

    public void markDirty() {
        this.dirty = true;
    }

    private final Map<String, UUID> numberToUuid = new HashMap<>();

    private void rebuildIndexes() {
        numberToUuid.clear();
        for (Profile p : state.profiles.values()) {
            if (p.number != null && !p.number.isEmpty()) {
                numberToUuid.put(p.number, p.id);
            }
        }
    }

    public Profile join(Player player) {
        UUID id = player.getUniqueId();
        Profile p = state.profiles.get(id);
        if (p == null) {
            p = new Profile();
            p.id = id;
            p.name = player.getName();
            p.number = allocateNumber();
            p.seen = System.currentTimeMillis();
            state.profiles.put(id, p);
            numberToUuid.put(p.number, id);
            markDirty();
        } else {
            if (!player.getName().equals(p.name)) {
                p.name = player.getName();
                markDirty();
            }
            p.seen = System.currentTimeMillis();
        }
        return p;
    }

    @Nullable
    public Profile profile(UUID id) {
        return state.profiles.get(id);
    }

    @Nullable
    public Profile byNumber(String raw) {
        String clean = cleanNumber(raw);
        UUID id = numberToUuid.get(clean);
        return id == null ? null : state.profiles.get(id);
    }

    public String nameOf(UUID id) {
        Profile p = state.profiles.get(id);
        return p != null && p.name != null && !p.name.isEmpty() ? p.name : id.toString().substring(0, 8);
    }

    public String numberOf(UUID id) {
        Profile p = state.profiles.get(id);
        return p != null && p.number != null ? p.number : "";
    }

    public boolean setNumber(UUID id, String raw) {
        String clean = cleanNumber(raw);
        if (clean.length() < 3 || clean.length() > 16) {
            return false;
        }
        UUID existing = numberToUuid.get(clean);
        if (existing != null && !existing.equals(id)) {
            return false;
        }
        Profile p = state.profiles.get(id);
        if (p == null) {
            return false;
        }
        if (p.number != null) {
            numberToUuid.remove(p.number);
        }
        p.number = clean;
        numberToUuid.put(clean, id);
        markDirty();
        return true;
    }

    private String allocateNumber() {
        for (int tries = 0; tries < 200; tries++) {
            int n = 100000 + RNG.nextInt(900000);
            String s = "555" + n;
            if (!numberToUuid.containsKey(s)) {
                return s;
            }
        }
        return "555" + (1000000 + state.profiles.size());
    }

    public static String cleanNumber(String raw) {
        return raw == null ? "" : raw.replaceAll("\\D", "");
    }

    public static String dmKey(UUID a, UUID b) {
        return a.compareTo(b) <= 0 ? a + "_" + b : b + "_" + a;
    }

    public Chat getOrCreateDm(UUID a, UUID b) {
        String key = dmKey(a, b);
        Chat c = state.chats.get(key);
        if (c == null) {
            c = new Chat();
            c.key = key;
            c.group = false;
            c.members.add(a);
            if (!a.equals(b)) {
                c.members.add(b);
            }
            state.chats.put(key, c);
            markDirty();
        }
        return c;
    }

    public Chat createGroup(UUID owner, String title, List<UUID> initialMembers) {
        String key = "g" + (++state.nextGroup);
        Chat c = new Chat();
        c.key = key;
        c.group = true;
        c.title = title;
        c.owner = owner;
        c.members.add(owner);
        for (UUID m : initialMembers) {
            if (!c.members.contains(m)) {
                c.members.add(m);
            }
        }
        state.chats.put(key, c);
        markDirty();
        return c;
    }

    @Nullable
    public Chat resolveChat(UUID viewer, String thread) {
        if (thread == null || thread.isEmpty()) {
            return null;
        }
        if (thread.startsWith("g")) {
            Chat c = state.chats.get(thread);
            return c != null && c.members.contains(viewer) ? c : null;
        }
        Profile peer = byNumber(thread);
        if (peer == null) {
            return null;
        }
        return getOrCreateDm(viewer, peer.id);
    }

    public int saveImage(UUID owner, int kind, byte[] bytes) throws IOException {
        int id = ++state.nextImage;
        Files.createDirectories(this.imagesDir);
        Files.write(this.imagesDir.resolve(id + ".img"), bytes);
        ImageMeta meta = new ImageMeta();
        meta.id = id;
        meta.owner = owner;
        meta.time = System.currentTimeMillis();
        meta.kind = kind;
        state.images.put(id, meta);
        markDirty();
        return id;
    }

    @Nullable
    public byte[] loadImage(int id) {
        Path p = this.imagesDir.resolve(id + ".img");
        if (!Files.exists(p)) {
            return null;
        }
        try {
            return Files.readAllBytes(p);
        } catch (IOException e) {
            return null;
        }
    }

    public void deleteImage(int id) {
        state.images.remove(id);
        try {
            Files.deleteIfExists(this.imagesDir.resolve(id + ".img"));
        } catch (IOException ignored) {
        }
        markDirty();
    }

    public static final class State {
        public Map<UUID, Profile> profiles = new LinkedHashMap<>();
        public Map<String, Chat> chats = new LinkedHashMap<>();
        public Map<Integer, Account> accounts = new LinkedHashMap<>();
        public Map<Integer, Post> posts = new LinkedHashMap<>();
        public List<NewsItem> news = new ArrayList<>();
        public List<ServerApp> apps = new ArrayList<>();
        public List<Report> reports = new ArrayList<>();
        public Map<Integer, ImageMeta> images = new LinkedHashMap<>();
        public int nextGroup = 0;
        public int nextMsg = 0;
        public int nextAccount = 0;
        public int nextPost = 0;
        public int nextNews = 0;
        public int nextApp = 0;
        public int nextReport = 0;
        public int nextImage = 0;
    }

    public static final class Profile {
        public UUID id;
        public String name = "";
        public String number = "";
        public Map<String, String> contacts = new LinkedHashMap<>();
        public Set<String> blocked = new HashSet<>();
        public Set<String> favorites = new HashSet<>();
        public List<CallLog> recents = new ArrayList<>();
        public int missed = 0;
        public boolean hidden = false;
        public int photo = 0;
        public int face = 0;
        public int birdAccount = 0;
        public long birdSeen = 0L;
        public long newsSeen = 0L;
        public long mutedUntil = 0L;
        public long seen = 0L;
    }

    public static final class CallLog {
        public UUID other;
        public String number = "";
        public int kind; // 0=out, 1=in, 2=missed
        public long time;
        public int seconds;
        public boolean hidden;
    }

    public static final class Chat {
        public String key = "";
        public boolean group;
        public String title = "";
        public UUID owner;
        public List<UUID> members = new ArrayList<>();
        public List<Msg> msgs = new ArrayList<>();
        public Map<UUID, Integer> readAt = new HashMap<>();
        public Map<Integer, Map<UUID, Integer>> reactions = new HashMap<>();
    }

    public static final class Msg {
        public int id;
        public UUID from;
        public long time;
        public int kind; // 0=text, 1=place, 2=card, 3=note, 4=photo, 5=live
        public String text = "";
    }

    public static final class Account {
        public int id;
        public UUID owner;
        public String user = "";
        public String name = "";
        public int photo = 0;
        public long joined;
        public boolean official;
    }

    public static final class Post {
        public int id;
        public int parent;
        public int account;
        public long time;
        public String text = "";
        public int image;
        public Set<UUID> likes = new HashSet<>();
        public boolean pinned;
    }

    public static final class NewsItem {
        public int id;
        public long time;
        public String from = "";
        public String text = "";
    }

    public static final class ServerApp {
        public int id;
        public String name = "";
        public int icon;
        public int color;
        public String title = "";
        public String body = "";
        public List<AppButton> buttons = new ArrayList<>();
    }

    public static final class AppButton {
        public String label = "";
        public int kind; // 0=player cmd, 1=server cmd, 2=url
        public String value = "";
    }

    public static final class Report {
        public int id;
        public long time;
        public UUID reporter;
        public UUID sender;
        public boolean post;
        public int msg;
        public String text = "";
    }

    public static final class ImageMeta {
        public int id;
        public UUID owner;
        public long time;
        public int kind;
    }
}
