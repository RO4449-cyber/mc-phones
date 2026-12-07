package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.NewsPacket;
import com.isacc.phone.net.SyncPacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class HomePage extends Page {
    private static final int QUICK = 46;
    private static final int UPDATE = 22;
    private static final int ROW = 40;
    private static final long SWIPE_MS = 260L;
    private static final String[] DOCK = new String[]{"isaacphone.app.phone", "isaacphone.app.messages", "isaacphone.app.contacts", "isaacphone.app.settings"};
    private float dockScale = 1.0F;
    private float rowScale = 1.0F;
    private int pane;
    private float from;
    private long swipedAt;
    private final Page.Scroll library = new Page.Scroll();
    private double swipe;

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
                this.dashboard(g);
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
        float cx = this.x + this.w / 2.0F;
        float cy = dockTop - 5;

        for (int i = 0; i < 2; i++) {
            int page = i;
            float dx = cx + (i == 0 ? -3.5F : 3.5F);
            this.phone.hit(Math.round(dx - 4.0F), Math.round(cy - 4.0F), Math.round(dx + 4.0F), Math.round(cy + 4.0F), () -> this.go(page));
        }

        this.skin().pageDots(g, cx, cy, 2, at);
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

    private void dashboard(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        int row = this.y + this.h - skin.dockHeight() - 52;
        int limit = row - 4;
        int room = limit - this.y;
        int top = skin.greeting(g, this.x, this.y, this.w, System.currentTimeMillis(), room < 155, room >= 175);
        this.apps(g, row);
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        List<HomePage.Update> updates = this.updates();
        List<String> quick = this.quick();
        int need = updates.isEmpty() ? 0 : 40;
        if (!quick.isEmpty() && top + 46 + 4 + need <= limit) {
            this.quick(g, quick, x0, top, x1);
            top += 50;
        }

        if (updates.isEmpty()) {
            if (top + 30 <= limit) {
                skin.section(g, x0, top, x1, top + 30, this.tr("isaacphone.home.updates", new Object[0]), "", Glyphs.BELL);
                Ui.text(g, this.tr("isaacphone.home.quiet", new Object[0]), x0 + 8, top + 17, skin.homeDim());
            }
        } else {
            int rows = Math.min(updates.size(), (limit - top - 18) / 22);
            if (rows > 0) {
                int bottom = top + 15 + rows * 22 + 3;
                skin.section(g, x0, top, x1, bottom, this.tr("isaacphone.home.updates", new Object[0]), "", Glyphs.BELL);
                int ry = top + 15;

                for (int i = 0; i < rows; i++) {
                    HomePage.Update u = updates.get(i);
                    boolean hot = this.phone.hit(x0, ry, x1, ry + 22, u.open());
                    skin.update(g, x0, ry, x1, ry + 22, u.app(), u.title(), u.extra(), u.text(), when(u.time()), hot);
                    ry += 22;
                }
            }
        }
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
            String from = item.from().isEmpty() ? this.tr("isaacphone.news.title", new Object[0]).getString() : item.from();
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
                            this.tr("isaacphone.home.missed", new Object[0]).getString(),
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
        return count > 1 ? this.tr("isaacphone.home.new", new Object[]{count}).getString() : "";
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
            this.tr("isaacphone.home.contacts", new Object[0]),
            online > 0 ? this.tr("isaacphone.home.online", new Object[]{online}).getString() : "",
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
            String from = item.from().isEmpty() ? this.tr("isaacphone.news.title", new Object[0]).getString() : item.from();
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
                this.tr("isaacphone.home.missed", new Object[0]).getString(),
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
        skin.libraryTitle(g, Ui.bold(this.tr("isaacphone.home.library", new Object[0]).getString()), this.x + 9, this.y + 5);
        int top = this.y + 22;
        int bottom = dockTop - 11;
        List<Apps.App> all = Apps.all();
        float cell = (this.w - 10) / 4.0F;
        int widest = 1;

        for (Apps.App app : all) {
            widest = Math.max(widest, this.font.width((FormattedText)app.label().get()));
        }

        float scale = Math.min(1.0F, (cell - 2.0F) / widest);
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

        this.app(g, 0, cell, top, PhoneSkin.App.PHONE, "isaacphone.app.phone", PhoneClient.missed, () -> this.phone.push(new CallsPage(this.phone, 0)));
        this.app(
            g,
            1,
            cell,
            top,
            PhoneSkin.App.MESSAGES,
            "isaacphone.app.messages",
            PhoneClient.unread() + PhoneClient.newsUnseen,
            () -> this.phone.push(new ChatsPage(this.phone))
        );
        this.app(g, 2, cell, top, PhoneSkin.App.CONTACTS, "isaacphone.app.contacts", 0, () -> this.phone.push(new CallsPage(this.phone, 1)));
        this.app(g, 3, cell, top, PhoneSkin.App.SETTINGS, "isaacphone.app.settings", 0, () -> this.phone.push(new SettingsPage(this.phone)));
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
