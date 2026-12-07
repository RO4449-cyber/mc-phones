package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Tones;
import com.isacc.phone.client.skin.Dialer;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.HelloPacket;
import com.isacc.phone.net.SyncPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class CallsPage extends Page implements Dialer.Dial {
    public static final int RECENTS = 0;
    public static final int CONTACTS = 1;
    public static final int KEYPAD = 2;
    public static final int VOICEMAIL = 3;
    private static final String[] TITLES = new String[]{
        "isaacphone.tab.recents", "isaacphone.tab.contacts", "isaacphone.tab.keypad", "isaacphone.tab.voicemail"
    };
    private static final String KEYS = "123456789*0#";
    private int tab;
    private final Page.Scroll[] scroll = new Page.Scroll[]{new Page.Scroll(), new Page.Scroll(), new Page.Scroll(), new Page.Scroll()};
    private String dialed = "";
    private int armed = -1;
    @Nullable
    private HelloPacket.Service as;

    public CallsPage(PhoneScreen phone, int tab) {
        super(phone);
        this.tab = tab;
    }

    @Override
    protected void shown() {
        if (this.tab == 0) {
            this.seen();
        }
    }

    private void seen() {
        if (PhoneClient.missed != 0) {
            PhoneClient.missed = 0;
            PhoneClient.act(ActionPacket.Op.SEEN);
        }
    }

    private void open(int next) {
        this.tab = next;
        this.armed = -1;
        if (this.tab == 0) {
            this.seen();
        }
    }

    private void call(String number) {
        if (!number.isEmpty()) {
            PhoneClient.dial(number);
            this.phone.push(new CallPage(this.phone));
        }
    }

    @Override
    public String digits() {
        return this.dialed;
    }

    @Override
    public void press(char c) {
        if (this.dialed.length() < 13) {
            this.dialed = this.dialed + c;
            Tones.key(Character.isDigit(c) ? c - '0' : 11);
        }
    }

    @Override
    public void erase() {
        if (!this.dialed.isEmpty()) {
            this.dialed = this.dialed.substring(0, this.dialed.length() - 1);
        }
    }

    @Override
    public void call() {
        if (!Numbers.clean(this.dialed).isEmpty()) {
            PhoneClient.dial(this.dialed, this.as);
            this.phone.push(new CallPage(this.phone));
        }
    }

    public CallsPage as(@Nullable HelloPacket.Service service) {
        this.as = service;
        return this;
    }

    @Nullable
    private HelloPacket.Service next(List<HelloPacket.Service> staffed) {
        int at = this.as == null ? -1 : staffed.indexOf(this.as);
        return at + 1 < staffed.size() ? staffed.get(at + 1) : null;
    }

    private int tabs() {
        return !PhoneClient.voicemail && PhoneClient.voicemails.isEmpty() ? 3 : 4;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        if (this.tab >= this.tabs()) {
            this.tab = 0;
        }

        List<HelloPacket.Service> staffed = PhoneClient.staffed();
        this.as = PhoneClient.staffed(this.as);
        boolean official = this.tab == 2 && this.as != null;
        int top = this.header(
            g,
            official ? this.tr("isaacphone.keypad.as", new Object[]{this.as.name()}).getString() : this.tr(TITLES[this.tab], new Object[0]).getString(),
            true
        );
        if (this.tab == 1) {
            this.action(g, Glyphs.PLUS, 9.0F, () -> this.phone.push(new EditContactPage(this.phone, "", "", true)));
        }

        if (this.tab == 2 && !staffed.isEmpty()) {
            boolean hot = this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, () -> this.as = this.next(staffed));
            if (official) {
                this.skin().serviceAvatar(g, this.x + this.w - 19, this.y + 3, 14, this.skin().page());
            } else {
                this.skin().icon(g, Glyphs.SIREN, this.x + this.w - 12, this.y + 10, 9.0F, hot);
            }
        }

        int bottom = this.y + this.h - 28;
        switch (this.tab) {
            case 0:
                this.recents(g, top, bottom);
                break;
            case 1:
                this.contacts(g, top, bottom);
                break;
            case 2:
            default:
                this.skin().dialer().render(g, this.phone, this.skin(), this, this.x, top, this.w, bottom);
                break;
            case 3:
                this.voicemails(g, top, bottom);
        }

        this.tabs(g, bottom);
    }

    private void recents(GuiGraphics g, int top, int bottom) {
        PhoneSkin skin = this.skin();
        List<SyncPacket.Recent> list = PhoneClient.recents;
        if (list.isEmpty()) {
            this.empty(g, Glyphs.CLOCK, "isaacphone.recents.empty", top, bottom);
        } else {
            Page.Scroll s = this.scroll[0];
            int rowH = 26;
            s.content = list.size() * rowH;
            s.view = bottom - top;
            int off = s.at();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);

            for (int i = 0; i < list.size(); i++) {
                int ry = top + i * rowH - off;
                if (ry + rowH >= top && ry <= bottom) {
                    SyncPacket.Recent r = list.get(i);
                    String name = PhoneClient.name(r.number(), r.label());
                    boolean known = !r.number().isEmpty();
                    boolean group = r.number().startsWith("g");
                    boolean bad = r.kind() == 2 || r.kind() == 3;
                    int info = this.x + this.w - 18;
                    boolean details = known && !group && PhoneClient.serviceName(r.number()) == null;
                    boolean hotInfo = details
                        && this.phone.hit(info, ry, this.x + this.w, ry + rowH, () -> this.phone.push(new ContactPage(this.phone, r.number())));
                    boolean hot = known && this.phone.hit(this.x, ry, details ? info : this.x + this.w, ry + rowH, () -> this.call(r.number()));
                    if (hot) {
                        skin.rowHover(g, this.x, ry, this.x + this.w, ry + rowH);
                    }

                    if (PhoneClient.serviceName(r.number()) != null) {
                        this.service(g, this.x + 15, ry + 13);
                    } else {
                        skin.threadAvatar(g, r.number(), r.id(), known ? name : "", this.x + 6, ry + 4, 18, skin.page());
                    }

                    Component when = Component.literal(Ui.brief(r.time()));
                    Ui.text(g, Ui.bold(Ui.clip(name, info - this.x - 36 - this.font.width(when))), this.x + 29, ry + 4, bad ? skin.negative() : skin.text());
                    Ui.right(g, when, info - 1, ry + 4, skin.dim());
                    (r.kind() == 0 ? Glyphs.OUT : Glyphs.IN).draw(g, this.x + 29, ry + 15, 6.0F, skin.dim());
                    String var10000;
                    if (r.seconds() > 0) {
                        var10000 = Ui.duration(r.seconds());
                    } else {
                        var10000 = this.tr("isaacphone.recents." + switch (r.kind()) {
                            case 0 -> "out";
                            case 1 -> "in";
                            default -> "missed";
                            case 3 -> "declined";
                        }, new Object[0]).getString();
                    }

                    String kind = var10000;
                    Ui.text(g, Ui.clip(kind, info - this.x - 40), this.x + 38, ry + 14, skin.dim());
                    if (details) {
                        Glyphs.NEXT.draw(g, info + 6, ry + 8, 9.0F, hotInfo ? skin.text() : skin.faint());
                    }

                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 29, ry + rowH - 1, this.x + this.w);
                    }
                }
            }

            this.phone.unclip(g);
            s.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void service(GuiGraphics g, float cx, float cy) {
        this.skin().settingIcon(g, Glyphs.SIREN, -45730, cx, cy);
    }

    private List<CallsPage.Row> contactRows() {
        List<CallsPage.Row> rows = new ArrayList<>();
        rows.add(new CallsPage.Row(0, PhoneClient.number, "", null, false));
        if (!PhoneClient.services.isEmpty()) {
            rows.add(new CallsPage.Row(1, "", this.tr("isaacphone.contacts.services", new Object[0]).getString(), null, false));

            for (HelloPacket.Service s : PhoneClient.services) {
                rows.add(new CallsPage.Row(4, s.number(), s.name(), null, false));
            }
        }

        List<SyncPacket.Contact> stars = new ArrayList<>();

        for (SyncPacket.Contact c : PhoneClient.contacts) {
            if (PhoneClient.favorites.contains(c.number())) {
                stars.add(c);
            }
        }

        if (!stars.isEmpty()) {
            rows.add(new CallsPage.Row(1, "", this.tr("isaacphone.contacts.favorites", new Object[0]).getString(), null, false));

            for (SyncPacket.Contact cx : stars) {
                rows.add(new CallsPage.Row(5, cx.number(), cx.name(), cx.id(), PhoneClient.online(cx.id())));
            }
        }

        rows.add(new CallsPage.Row(1, "", this.tr("isaacphone.contacts.saved", new Object[0]).getString(), null, false));
        if (PhoneClient.contacts.isEmpty()) {
            rows.add(new CallsPage.Row(3, "", "", null, false));
        }

        for (SyncPacket.Contact cx : PhoneClient.contacts) {
            rows.add(new CallsPage.Row(2, cx.number(), cx.name(), cx.id(), PhoneClient.online(cx.id())));
        }

        List<SyncPacket.Person> others = new ArrayList<>();

        for (SyncPacket.Person p : PhoneClient.people) {
            if (!PhoneClient.saved(p.number())) {
                others.add(p);
            }
        }

        if (!others.isEmpty()) {
            rows.add(new CallsPage.Row(1, "", this.tr("isaacphone.contacts.online", new Object[0]).getString(), null, false));

            for (SyncPacket.Person px : others) {
                rows.add(new CallsPage.Row(2, px.number(), px.name(), px.id(), true));
            }
        }

        return rows;
    }

    private static int height(CallsPage.Row row) {
        return switch (row.kind()) {
            case 0 -> 34;
            case 1 -> 16;
            default -> 22;
            case 3 -> 18;
        };
    }

    private void contacts(GuiGraphics g, int top, int bottom) {
        List<CallsPage.Row> rows = this.contactRows();
        Page.Scroll s = this.scroll[1];
        int total = 0;

        for (CallsPage.Row row : rows) {
            total += height(row);
        }

        s.content = total;
        s.view = bottom - top;
        int ry = top - s.at();
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);

        for (CallsPage.Row row : rows) {
            int rh = height(row);
            if (ry + rh >= top && ry <= bottom) {
                this.drawRow(g, row, ry, rh);
            }

            ry += rh;
        }

        this.phone.unclip(g);
        s.bar(g, this.skin(), this.x + this.w - 3, top, bottom - top);
    }

    private void drawRow(GuiGraphics g, CallsPage.Row row, int ry, int rh) {
        PhoneSkin skin = this.skin();
        switch (row.kind()) {
            case 0: {
                boolean hot = this.phone.hit(this.x + 6, ry + 4, this.x + this.w - 6, ry + 30, () -> {
                    Minecraft.getInstance().keyboardHandler.setClipboard(Numbers.pretty(PhoneClient.number));
                    this.phone.notice(this.tr("isaacphone.notice.copied", new Object[0]));
                });
                skin.panel(g, this.x + 6, ry + 4, this.x + this.w - 6, ry + 30, 8.0F, hot);
                Ui.text(g, this.tr("isaacphone.contacts.mine", new Object[0]), this.x + 12, ry + 7, skin.dim());
                Ui.text(g, Ui.bold(Numbers.pretty(row.number())), this.x + 12, ry + 18, skin.text());
                break;
            }
            case 1:
                Ui.text(g, row.name(), this.x + 8, ry + 6, skin.dim());
                break;
            case 2:
            default: {
                boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + rh, () -> this.phone.push(new ContactPage(this.phone, row.number())));
                int bg = skin.page();
                if (hot) {
                    skin.rowHover(g, this.x, ry, this.x + this.w, ry + rh);
                }

                skin.avatar(g, row.id(), row.name(), this.x + 6, ry + 3, 16, bg);
                if (row.online()) {
                    skin.online(g, this.x + 20, ry + 17, 2.0F, bg);
                }

                Ui.text(g, Ui.clip(row.name(), this.w - 34), this.x + 27, ry + 7, skin.text());
                skin.separator(g, this.x + 27, ry + rh - 1, this.x + this.w);
                break;
            }
            case 3:
                Ui.text(g, this.tr("isaacphone.contacts.empty", new Object[0]), this.x + 8, ry + 5, skin.faint());
                break;
            case 4: {
                boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + rh, () -> this.call(row.number()));
                if (hot) {
                    skin.rowHover(g, this.x, ry, this.x + this.w, ry + rh);
                }

                this.service(g, this.x + 14, ry + 11);
                Ui.text(g, Ui.clip(row.name(), this.w - 60), this.x + 27, ry + 7, skin.text());
                Ui.right(g, Component.literal(row.number()), this.x + this.w - 8, ry + 7, skin.dim());
                skin.separator(g, this.x + 27, ry + rh - 1, this.x + this.w);
                break;
            }
            case 5: {
                boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + rh, () -> this.call(row.number()));
                if (hot) {
                    skin.rowHover(g, this.x, ry, this.x + this.w, ry + rh);
                }

                skin.avatar(g, row.id(), row.name(), this.x + 6, ry + 3, 16, skin.page());
                if (row.online()) {
                    skin.online(g, this.x + 20, ry + 17, 2.0F, skin.page());
                }

                Ui.text(g, Ui.clip(row.name(), this.w - 46), this.x + 27, ry + 7, skin.text());
                Glyphs.PHONE.center(g, this.x + this.w - 12, ry + 11, 8.0F, hot ? skin.text() : skin.positive());
                skin.separator(g, this.x + 27, ry + rh - 1, this.x + this.w);
            }
        }
    }

    private void voicemails(GuiGraphics g, int top, int bottom) {
        PhoneSkin skin = this.skin();
        List<SyncPacket.Voicemail> list = PhoneClient.voicemails;
        if (list.isEmpty()) {
            this.empty(g, Glyphs.VOICEMAIL, "isaacphone.voicemail.empty", top, bottom);
        } else {
            Page.Scroll s = this.scroll[3];
            int rowH = 30;
            s.content = list.size() * rowH;
            s.view = bottom - top;
            int off = s.at();
            boolean anyHover = false;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);

            for (int i = 0; i < list.size(); i++) {
                int ry = top + i * rowH - off;
                if (ry + rowH >= top && ry <= bottom) {
                    SyncPacket.Voicemail v = list.get(i);
                    String name = PhoneClient.name(v.number(), v.label());
                    boolean playing = PhoneClient.playing == v.id();
                    boolean over = this.phone.hover(this.x, ry, this.x + this.w, ry + rowH);
                    anyHover |= over && this.armed == v.id();
                    int del = this.x + this.w - 24;
                    boolean hot = this.phone.hit(this.x, ry, over ? del : this.x + this.w, ry + rowH, () -> PhoneClient.play(v));
                    if (hot || playing) {
                        skin.rowHover(g, this.x, ry, this.x + this.w, ry + rowH);
                    }

                    skin.avatar(g, v.uuid(), v.number().isEmpty() ? "" : name, this.x + 6, ry + 5, 20, skin.page());
                    if (!v.heard()) {
                        Ui.circle(g, this.x + 4, ry + 15, 1.8F, skin.accent());
                    }

                    Ui.text(g, Ui.bold(Ui.clip(name, this.w - 60)), this.x + 31, ry + 5, v.heard() ? skin.text() : skin.accent());
                    Component length = Component.literal(Ui.duration(Math.max(1, v.millis() / 1000)));
                    Ui.text(g, Ui.clip(Ui.when(v.time()).getString(), this.w - 64 - this.font.width(length)), this.x + 31, ry + 16, skin.dim());
                    Ui.right(g, length, this.x + this.w - 27, ry + 16, skin.dim());
                    if (playing) {
                        float t = Math.min(1.0F, (float)(Util.getMillis() - PhoneClient.playedAt) / Math.max(1, v.millis()));
                        Ui.round(g, this.x + 31, ry + rowH - 4, this.x + this.w - 30, ry + rowH - 2.5F, 0.75F, skin.line());
                        Ui.round(g, this.x + 31, ry + rowH - 4, this.x + 31 + (this.w - 61) * t, ry + rowH - 2.5F, 0.75F, skin.accent());
                    }

                    if (over) {
                        boolean confirm = this.armed == v.id();
                        boolean hotDel = this.phone.hit(del, ry + 5, this.x + this.w - 4, ry + rowH - 5, () -> {
                            if (this.armed == v.id()) {
                                PhoneClient.act(ActionPacket.Op.VM_DELETE, String.valueOf(v.id()));
                                this.armed = -1;
                            } else {
                                this.armed = v.id();
                            }
                        });
                        skin.chip(g, del, ry + 7, this.x + this.w - 5, ry + rowH - 7, confirm, hotDel);
                        Glyphs.TRASH.center(g, (del + this.x + this.w - 5) / 2.0F, ry + rowH / 2.0F, 8.0F, skin.chipText(confirm));
                    } else {
                        (playing ? Glyphs.PAUSE : Glyphs.PLAY).center(g, this.x + this.w - 14, ry + rowH / 2.0F, 8.0F, skin.accent());
                    }

                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 31, ry + rowH - 1, this.x + this.w);
                    }
                }
            }

            this.phone.unclip(g);
            if (!anyHover) {
                this.armed = -1;
            }

            s.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void tabs(GuiGraphics g, int top) {
        PhoneSkin skin = this.skin();
        skin.tabBar(g, this.x, top, this.x + this.w, this.y + this.h);
        Glyph[] icons = new Glyph[]{Glyphs.CLOCK, Glyphs.PERSON, Glyphs.KEYPAD, Glyphs.VOICEMAIL};
        int count = this.tabs();
        float cell = (float)this.w / count;
        boolean labels = true;

        for (int i = 0; i < count; i++) {
            if (this.font.width(this.tr(TITLES[i], new Object[0])) * 0.8F > cell - 3.0F) {
                labels = false;
            }
        }

        int badge = top + (labels ? 5 : 8);

        for (int ix = 0; ix < count; ix++) {
            float cx = this.x + cell * (ix + 0.5F);
            int index = ix;
            boolean hot = this.phone
                .hit(Math.round(this.x + cell * ix), top + 1, Math.round(this.x + cell * (ix + 1)), this.y + this.h, () -> this.open(index));
            skin.tab(g, icons[ix], labels ? this.tr(TITLES[ix], new Object[0]) : Component.empty(), cx, top, Math.round(cell), ix == this.tab, hot);
            if (ix == 0 && PhoneClient.missed > 0) {
                skin.badge(g, cx + 8.0F, badge, PhoneClient.missed, false);
            }

            if (ix == 3 && PhoneClient.unheard() > 0) {
                skin.badge(g, cx + 8.0F, badge, PhoneClient.unheard(), false);
            }
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        if (this.tab == 2) {
            return false;
        } else {
            this.scroll[this.tab].wheel(delta);
            return true;
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (this.tab != 2) {
            return false;
        } else if (key == 259) {
            this.erase();
            return true;
        } else if (key != 257 && key != 335) {
            return false;
        } else {
            this.call();
            return true;
        }
    }

    @Override
    protected boolean typed(char c) {
        if (this.tab == 2 && "123456789*0#".indexOf(c) >= 0) {
            this.press(c);
            return true;
        } else {
            return false;
        }
    }

    private record Row(int kind, String number, String name, @Nullable UUID id, boolean online) {
    }
}
