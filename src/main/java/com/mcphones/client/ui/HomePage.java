package com.mcphones.client.ui;

import com.mcphones.client.PhoneClient;
import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.net.NewsPacket;
import com.mcphones.net.SyncPacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.time.LocalTime;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class HomePage extends Page {
    private static final int QUICK = 46;
    private static final int UPDATE = 22;
    private static final int ROW = 40;
    private static final long SWIPE_MS = 260L;
    private static final String[] DOCK = new String[]{"mcphones.app.phone", "mcphones.app.messages", "mcphones.app.contacts", "mcphones.app.settings"};
    private float dockScale = 1.0F;
    private float rowScale = 1.0F;
    private int pane;
    private float from;
    private long swipedAt;
    private final Page.Scroll library = new Page.Scroll();
    private double swipe;
    private String query = "";

    public HomePage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void paint(GuiGraphics g, int x0, int y0, int w0, int h0) {
        this.skin().wallpaper(g, x0, y0, w0, h0, Util.getMillis());
    }

    public boolean inLibrary() {
        return this.pane == 1;
    }

    public boolean leaveLibrary() {
        if (this.pane == 0) {
            return false;
        } else {
            this.go(0);
            return true;
        }
    }

    private void go(int to) {
        if (to != this.pane) {
            this.from = this.slide();
            this.pane = to;
            this.swipedAt = Util.getMillis();
            if (to == 1) {
                this.library.top();
            } else {
                this.query = "";
            }
        }
    }

    private float slide() {
        float t = Mth.clamp((float)(Util.getMillis() - this.swipedAt) / 260.0F, 0.0F, 1.0F);
        float u = 1.0F - t;
        return this.from + (this.pane - this.from) * (1.0F - u * u * u);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        float at = this.slide();
        int base = this.x;
        int shift = Math.round(at * this.w);
        int dockTop = this.y + this.h - skin.dockHeight() - 4;
        this.phone.clip(g, this.x, this.y, this.x + this.w, dockTop - 1);
        if (at < 1.0F) {
            this.x = base - shift;
            if (skin.dashboard()) {
                this.dashboard(g, dockTop);
            } else {
                this.classic(g);
            }
        }

        if (at > 0.0F) {
            this.x = base + this.w - shift;
            this.library(g, dockTop);
        }

        this.x = base;
        this.phone.unclip(g);
        this.dots(g, dockTop, at);
        this.dock(g);
    }

    private void dots(GuiGraphics g, int dockTop, float at) {
        if (!this.skin().dashboard()) {
            float cx = this.x + this.w / 2.0F;
            float cy = dockTop - 5;

            for (int i = 0; i < 2; i++) {
                int page = i;
                float dx = cx + (i == 0 ? -3.5F : 3.5F);
                this.phone.hit(Math.round(dx - 4.0F), Math.round(cy - 4.0F), Math.round(dx + 4.0F), Math.round(cy + 4.0F), () -> this.go(page));
            }

            this.skin().pageDots(g, cx, cy, 2, at);
            return;
        }

        // Search capsule above the dock: opens the App Library, where typing filters apps.
        Component label = this.tr("mcphones.home.search");
        int pw = this.font.width(label) + 26;
        int cx = this.x + this.w / 2;
        int y0 = dockTop - 16;
        boolean hot = this.phone.hit(cx - pw / 2, y0, cx + pw / 2, y0 + 12, () -> this.go(this.pane == 0 ? 1 : 0));
        this.skin().searchPill(g, cx - pw / 2, y0, cx + pw / 2, y0 + 12, label, hot);
    }

    @Override
    protected boolean dragged(double mx, double my, double dx, double dy) {
        this.swipe += dx;
        if (Math.abs(this.swipe) < 18.0) {
            return true;
        } else {
            this.go(this.swipe < 0.0 ? 1 : 0);
            this.swipe = 0.0;
            return true;
        }
    }

    @Override
    protected void released() {
        this.swipe = 0.0;
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        if (this.pane == 1) {
            if (delta > 0.0 && this.library.at() <= 0) {
                this.go(0);
                return true;
            } else {
                this.library.wheel(delta);
                return true;
            }
        } else if (delta < 0.0) {
            this.go(1);
            return true;
        } else {
            return false;
        }
    }

    private void dashboard(GuiGraphics g, int dockTop) {
        float cell = (this.w - 10) / 4.0F;
        int bottom = dockTop - 20;
        int top = this.y + 5;
        int size = Math.round(cell * 2.0F - 6.0F);
        if (top + size + 8 + 38 <= bottom) {
            int mid = this.x + this.w / 2;
            this.worldWidget(g, this.x + 7, top, mid - 3, top + size);
            this.sideWidget(g, mid + 3, top, this.x + this.w - 7, top + size);
            top += size + 9;
        }

        List<Apps.App> all = Apps.all();
        int rows = Math.max(0, (bottom - top) / 40);
        int shown = Math.min(all.size(), rows * 4);
        float scale = this.labelScale(all, cell);
        this.rowScale = scale;

        for (int i = 0; i < shown; i++) {
            this.tile(g, all.get(i), this.x + 5 + cell * (i % 4 + 0.5F), top + i / 4 * 40, scale);
        }
    }

    private float labelScale(List<Apps.App> apps, float cell) {
        int widest = 1;

        for (Apps.App app : apps) {
            widest = Math.max(widest, this.font.width((FormattedText)app.label().get()));
        }

        return Math.min(1.0F, (cell - 2.0F) / widest);
    }

    /** Left widget: in-game day, Minecraft time, sky and biome. Opens Weather. */
    private void worldWidget(GuiGraphics g, int x0, int y0, int x1, int y1) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(x0, y0, x1, y1, () -> this.phone.push(new WeatherPage(this.phone)));
        skin.widget(g, x0, y0, x1, y1, hot);
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        int room = x1 - x0 - 14;
        if (level == null || mc.player == null) {
            Ui.numerals(g, Ui.clock(System.currentTimeMillis()), (x0 + x1) / 2.0F, y0 + (y1 - y0) / 2.0F - 8.0F, 16.0F, skin.homeText());
            return;
        }

        long time = level.getDayTime();
        int ticks = (int)(time % 24000L);
        boolean night = ticks >= 12300 && ticks <= 23500;
        Glyph icon = level.dimension() == Level.NETHER ? Glyphs.FLAME
            : level.dimension() == Level.END ? Glyphs.STAR
            : level.isThundering() ? Glyphs.STORM
            : level.isRaining() ? Glyphs.RAIN
            : night ? Glyphs.MOON : Glyphs.SUN;
        int tint = icon == Glyphs.SUN ? 0xFFFFD60A : icon == Glyphs.FLAME ? 0xFFFF9F0A : 0xFFFFFFFF;
        Ui.text(g, Ui.bold(Ui.clip(this.tr("mcphones.home.day", time / 24000L + 1L).getString(), room - 12)), x0 + 7, y0 + 6, skin.homeText());
        icon.center(g, x1 - 10, y0 + 10, 9.0F, tint);
        String clock = String.format("%02d:%02d", (ticks / 1000 + 6) % 24, ticks % 1000 * 60 / 1000);
        Ui.numerals(g, clock, x0 + 7 + Ui.numeralWidth(clock, 15.0F) / 2.0F, y0 + 19, 15.0F, skin.homeText());
        String place = level.getBiome(mc.player.blockPosition())
            .unwrapKey()
            .map(k -> Component.translatable("biome." + k.identifier().getNamespace() + "." + k.identifier().getPath()).getString())
            .orElse("");
        if (!place.isEmpty()) {
            Ui.text(g, Ui.clip(place, room), x0 + 7, y1 - 12, skin.homeDim());
        }
    }

    /** Right widget: notifications if there are any, otherwise favourite contacts, otherwise a greeting. */
    private void sideWidget(GuiGraphics g, int x0, int y0, int x1, int y1) {
        PhoneSkin skin = this.skin();
        List<HomePage.Update> updates = this.updates();
        int room = x1 - x0 - 14;
        if (!updates.isEmpty()) {
            HomePage.Update first = updates.get(0);
            boolean hot = this.phone.hit(x0, y0, x1, y1, first.open());
            skin.widget(g, x0, y0, x1, y1, hot);
            Glyphs.BELL.center(g, x0 + 11, y0 + 10, 8.0F, skin.homeText());
            skin.badge(g, x1 - 11, y0 + 10, updates.size(), false);
            int ry = y0 + 21;

            for (int i = 0; i < Math.min(2, updates.size()) && ry + 18 <= y1 - 2; i++) {
                HomePage.Update u = updates.get(i);
                Ui.text(g, Ui.bold(Ui.clip(u.title(), room)), x0 + 7, ry, skin.homeText());
                Ui.text(g, Ui.clip(u.text(), room), x0 + 7, ry + 9, skin.homeDim());
                ry += 20;
            }

            return;
        }

        List<String> quick = this.quick();
        if (!quick.isEmpty()) {
            skin.widget(g, x0, y0, x1, y1, false);
            int half = (x1 - x0) / 2;
            int vh = (y1 - y0) / 2;

            for (int i = 0; i < Math.min(4, quick.size()); i++) {
                String thread = quick.get(i);
                boolean group = thread.startsWith("g");
                PhoneClient.Convo convo = PhoneClient.convo(thread).orElse(null);
                String name = group ? PhoneClient.name(thread, convo == null ? null : convo.label) : PhoneClient.display(thread);
                UUID id = group ? null : PhoneClient.idFor(thread);
                int cx0 = x0 + i % 2 * half;
                // Each avatar + name is ~29px tall; centre the 2x2 block in the card.
                int cy0 = y0 + Math.max(0, (y1 - y0 - 58) / 2) - 3 + i / 2 * 29;
                Runnable open = !group && PhoneClient.saved(thread)
                    ? () -> this.phone.push(new ContactPage(this.phone, thread))
                    : () -> this.phone.push(new ChatPage(this.phone, thread));
                boolean hot = this.phone.hit(cx0, cy0, cx0 + half, cy0 + vh, open);
                skin.quickContact(g, cx0 + half / 2.0F, cy0 + 4, half, thread, id, name, PhoneClient.online(id), convo == null ? 0 : convo.unread, hot);
            }

            return;
        }

        skin.widget(g, x0, y0, x1, y1, false);
        Minecraft mc = Minecraft.getInstance();
        String name = mc.player != null ? mc.player.getGameProfile().name() : mc.getUser().getName();
        int hour = LocalTime.now().getHour();
        String part = hour >= 5 && hour < 22 ? (hour < 12 ? "morning" : (hour < 17 ? "afternoon" : "evening")) : "night";
        Glyphs.CHECK.center(g, x0 + 11, y0 + 11, 9.0F, 0xFF30D158);
        Ui.paragraph(g, Component.literal(this.tr("mcphones.home." + part, name).getString()), x0 + 7, y0 + 21, room, skin.homeText());
        Ui.text(g, Ui.clip(this.tr("mcphones.home.quiet").getString(), room), x0 + 7, y1 - 12, skin.homeDim());
    }

    private static String when(long time) {
        if (time <= 0L) {
            return "";
        } else {
            return System.currentTimeMillis() - time < 60000L ? Ui.ago(time) : Ui.brief(time);
        }
    }

    private List<HomePage.Update> updates() {
        List<HomePage.Update> out = new ArrayList<>();
        if (PhoneClient.newsUnseen > 0 && !PhoneClient.news.isEmpty()) {
            NewsPacket.Item item = PhoneClient.news.get(0);
            String from = item.from().isEmpty() ? this.tr("mcphones.news.title", new Object[0]).getString() : item.from();
            out.add(
                new HomePage.Update(item.time(), null, from, this.more(PhoneClient.newsUnseen), item.text(), () -> this.phone.push(new NewsPage(this.phone)))
            );
        }

        for (PhoneClient.Convo c : PhoneClient.convos) {
            if (c.unread > 0 && !PhoneClient.blocked.contains(c.thread)) {
                String thread = c.thread;
                out.add(
                    new HomePage.Update(
                        c.time,
                        PhoneSkin.App.MESSAGES,
                        PhoneClient.name(c.thread, c.label),
                        this.more(c.unread),
                        PhoneClient.preview(c),
                        () -> this.phone.push(new ChatPage(this.phone, thread))
                    )
                );
            }
        }

        if (PhoneClient.missed > 0) {
            for (SyncPacket.Recent r : PhoneClient.recents) {
                if (r.kind() == 2) {
                    out.add(
                        new HomePage.Update(
                            r.time(),
                            PhoneSkin.App.PHONE,
                            PhoneClient.name(r.number(), r.label()),
                            this.more(PhoneClient.missed),
                            this.tr("mcphones.home.missed", new Object[0]).getString(),
                            () -> this.phone.push(new CallsPage(this.phone, 0))
                        )
                    );
                    break;
                }
            }
        }

        out.sort(Comparator.comparingLong(HomePage.Update::time).reversed());
        return out;
    }

    private String more(int count) {
        return count > 1 ? this.tr("mcphones.home.new", new Object[]{count}).getString() : "";
    }

    private List<String> quick() {
        Set<String> picks = new LinkedHashSet<>();

        for (String n : PhoneClient.favorites) {
            if (PhoneClient.saved(n)) {
                picks.add(n);
            }
        }

        for (PhoneClient.Convo c : PhoneClient.convos) {
            if (PhoneClient.serviceName(c.thread) == null) {
                picks.add(c.thread);
            }
        }

        for (SyncPacket.Contact cx : PhoneClient.contacts) {
            picks.add(cx.number());
        }

        List<String> out = new ArrayList<>();

        for (String nx : picks) {
            if (!PhoneClient.blocked.contains(nx) && !nx.equals(PhoneClient.number)) {
                out.add(nx);
                if (out.size() == 4) {
                    break;
                }
            }
        }

        return out;
    }

    private void quick(GuiGraphics g, List<String> picks, int x0, int top, int x1) {
        PhoneSkin skin = this.skin();
        int online = 0;

        for (SyncPacket.Contact c : PhoneClient.contacts) {
            if (PhoneClient.online(PhoneClient.idFor(c.number()))) {
                online++;
            }
        }

        skin.section(
            g,
            x0,
            top,
            x1,
            top + 46,
            this.tr("mcphones.home.contacts", new Object[0]),
            online > 0 ? this.tr("mcphones.home.online", new Object[]{online}).getString() : "",
            null
        );
        float cell = (x1 - x0 - 8) / 4.0F;
        float start = (x0 + x1) / 2.0F - picks.size() * cell / 2.0F;
        int ay = top + 14;

        for (int i = 0; i < picks.size(); i++) {
            String thread = picks.get(i);
            boolean group = thread.startsWith("g");
            PhoneClient.Convo convo = PhoneClient.convo(thread).orElse(null);
            String name = group ? PhoneClient.name(thread, convo == null ? null : convo.label) : PhoneClient.display(thread);
            UUID id = group ? null : PhoneClient.idFor(thread);
            float cx = start + cell * (i + 0.5F);
            Runnable open = !group && PhoneClient.saved(thread)
                ? () -> this.phone.push(new ContactPage(this.phone, thread))
                : () -> this.phone.push(new ChatPage(this.phone, thread));
            boolean hot = this.phone.hit(Math.round(cx - cell / 2.0F), ay - 3, Math.round(cx + cell / 2.0F), ay + 33, open);
            skin.quickContact(g, cx, ay, Math.round(cell), thread, id, name, PhoneClient.online(id), convo == null ? 0 : convo.unread, hot);
        }
    }

    private void classic(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        PhoneClient.Convo latest = null;

        for (PhoneClient.Convo c : PhoneClient.convos) {
            if (c.unread > 0 && !PhoneClient.blocked.contains(c.thread)) {
                latest = c;
                break;
            }
        }

        boolean news = PhoneClient.newsUnseen > 0 && !PhoneClient.news.isEmpty();
        skin.compact(news || latest != null || PhoneClient.missed > 0);
        int top = skin.clock(g, this.x, this.y, this.w, System.currentTimeMillis());
        skin.compact(false);
        int row = this.y + this.h - skin.dockHeight() - 52;
        this.apps(g, row);
        int limit = row - 4;
        if (news && top + 30 <= limit) {
            NewsPacket.Item item = PhoneClient.news.get(0);
            int x0 = this.x + 6;
            int x1 = this.x + this.w - 6;
            boolean hot = this.phone.hit(x0, top, x1, top + 30, () -> this.phone.push(new NewsPage(this.phone)));
            String from = item.from().isEmpty() ? this.tr("mcphones.news.title", new Object[0]).getString() : item.from();
            skin.newsCard(g, x0, top, x1, top + 30, from, item.text(), PhoneClient.newsUnseen, hot);
            top += 34;
        }

        if (latest != null && top + 30 <= limit) {
            String thread = latest.thread;
            this.card(
                g,
                top,
                PhoneSkin.App.MESSAGES,
                PhoneClient.name(latest.thread, latest.label),
                PhoneClient.preview(latest),
                PhoneClient.unread(),
                () -> this.phone.push(new ChatPage(this.phone, thread))
            );
            top += 34;
        }

        if (PhoneClient.missed > 0 && top + 30 <= limit) {
            String who = "";

            for (SyncPacket.Recent r : PhoneClient.recents) {
                if (r.kind() == 2) {
                    who = PhoneClient.name(r.number(), r.label());
                    break;
                }
            }

            this.card(
                g,
                top,
                PhoneSkin.App.PHONE,
                who,
                this.tr("mcphones.home.missed", new Object[0]).getString(),
                PhoneClient.missed,
                () -> this.phone.push(new CallsPage(this.phone, 0))
            );
        }
    }

    private void apps(GuiGraphics g, int top) {
        float cell = (this.w - 10) / 4.0F;
        List<Apps.App> row = Apps.home();
        int widest = 1;

        for (Apps.App app : row) {
            widest = Math.max(widest, this.font.width((FormattedText)app.label().get()));
        }

        float scale = Math.min(1.0F, (cell - 2.0F) / widest);
        this.rowScale = scale;

        for (int i = 0; i < row.size(); i++) {
            this.tile(g, row.get(i), this.x + 5 + cell * (i + 0.5F), top, scale);
        }
    }

    private void tile(GuiGraphics g, Apps.App app, float cx, int top, float scale) {
        int ix = Math.round(cx - 13.0F);
        boolean hot = this.phone.hit(ix - 2, top - 2, ix + 28, top + 38, () -> app.open().accept(this.phone));
        Component label = app.label().get();
        app.paint(g, this.skin(), cx, top, this.room(label, scale), label, app.badge().getAsInt(), hot);
    }

    private void library(GuiGraphics g, int dockTop) {
        PhoneSkin skin = this.skin();
        String title = this.query.isEmpty()
            ? this.tr("mcphones.home.library", new Object[0]).getString()
            : this.tr("mcphones.home.search").getString() + ": " + this.query + ((Util.getMillis() / 500L) % 2L == 0L ? "_" : "");
        skin.libraryTitle(g, Ui.bold(Ui.clip(title, Math.round((this.w - 18) / 1.15F))), this.x + 9, this.y + 5);
        int top = this.y + 22;
        int bottom = dockTop - 20;
        List<Apps.App> all = new ArrayList<>();
        String needle = this.query.toLowerCase(Ui.locale());

        for (Apps.App app : Apps.all()) {
            if (needle.isEmpty() || app.label().get().getString().toLowerCase(Ui.locale()).contains(needle)) {
                all.add(app);
            }
        }

        float cell = (this.w - 10) / 4.0F;
        float scale = this.labelScale(all, cell);
        int off = this.library.at();
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);

        for (int i = 0; i < all.size(); i++) {
            int ty = top + 2 + i / 4 * 40 - off;
            if (ty + 40 >= top && ty <= bottom) {
                this.tile(g, all.get(i), this.x + 5 + cell * (i % 4 + 0.5F), ty, scale);
            }
        }

        this.phone.unclip(g);
        this.library.content = (all.size() + 3) / 4 * 40 + 4;
        this.library.view = bottom - top;
        this.library.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    @Override
    protected boolean typed(char c) {
        if (!this.skin().dashboard() || c < ' ' || this.query.length() >= 24) {
            return false;
        } else {
            if (this.pane == 0) {
                this.go(1);
            }

            this.query = this.query + c;
            this.library.top();
            return true;
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 259 && this.pane == 1 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            return true;
        } else {
            return false;
        }
    }

    private int room(Component label, float scale) {
        return scale >= 1.0F ? this.font.width(label) + 4 : Math.round(this.font.width(label) * scale) + 2;
    }

    private void card(GuiGraphics g, int top, PhoneSkin.App app, String title, String text, int count, Runnable action) {
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        boolean hot = this.phone.hit(x0, top, x1, top + 30, action);
        this.skin().card(g, x0, top, x1, top + 30, app, title, text, count, hot);
    }

    private void dock(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        int height = skin.dockHeight();
        int top = this.y + this.h - height - 4;
        skin.dock(g, this.x + 5, top, this.x + this.w - 5, top + height);
        float cell = (this.w - 10) / 4.0F;
        this.dockScale = 1.0F;
        if (skin.dashboard()) {
            int widest = 0;

            for (String key : DOCK) {
                widest = Math.max(widest, this.font.width(this.tr(key, new Object[0])));
            }

            this.dockScale = Math.min(this.rowScale, (cell - 4.0F) / Math.max(1, widest));
        }

        this.app(g, 0, cell, top, PhoneSkin.App.PHONE, "mcphones.app.phone", PhoneClient.missed, () -> this.phone.push(new CallsPage(this.phone, 0)));
        this.app(
            g,
            1,
            cell,
            top,
            PhoneSkin.App.MESSAGES,
            "mcphones.app.messages",
            PhoneClient.unread() + PhoneClient.newsUnseen,
            () -> this.phone.push(new ChatsPage(this.phone))
        );
        this.app(g, 2, cell, top, PhoneSkin.App.CONTACTS, "mcphones.app.contacts", 0, () -> this.phone.push(new CallsPage(this.phone, 1)));
        this.app(g, 3, cell, top, PhoneSkin.App.SETTINGS, "mcphones.app.settings", 0, () -> this.phone.push(new SettingsPage(this.phone)));
    }

    private void app(GuiGraphics g, int i, float cell, int top, PhoneSkin.App app, String key, int badge, Runnable action) {
        float cx = this.x + 5 + cell * (i + 0.5F);
        int ix = Math.round(cx - 11.0F);
        int iy = top + 6;
        boolean hot = this.phone.hit(ix - 2, iy - 3, ix + 24, iy + 38, action);
        int room = this.skin().dashboard() ? this.room(this.tr(key, new Object[0]), this.dockScale) + 4 : Math.round(cell);
        this.skin().app(g, app, cx, top, room, this.tr(key, new Object[0]), badge, hot);
    }

    private record Update(long time, @Nullable PhoneSkin.App app, String title, String extra, String text, Runnable open) {
    }
}
