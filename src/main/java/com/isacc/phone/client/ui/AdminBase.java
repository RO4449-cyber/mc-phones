package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

abstract class AdminBase extends Page {
    protected static final int ROW = 20;
    protected final Page.Scroll scroll = new Page.Scroll();

    protected AdminBase(PhoneScreen phone) {
        super(phone);
    }

    protected String label(String key) {
        return this.tr("isaacphone.admin.setting." + key, new Object[0]).getString();
    }

    protected String hint(String key) {
        return this.tr("isaacphone.admin.setting." + key + ".hint", new Object[0]).getString();
    }

    protected List<FormattedCharSequence> lines(String text, int room, int most) {
        List<FormattedCharSequence> all = this.font.split(Component.literal(text), room);
        return all.size() > most ? all.subList(0, most) : all;
    }

    protected int paragraph(GuiGraphics g, String text, int most, int ty, int color) {
        int pitch = Ui.line(text);

        for (FormattedCharSequence line : this.lines(text, this.w - 16, most)) {
            g.drawString(this.font, line, this.x + 9, ty, color, false);
            ty += pitch;
        }

        return ty;
    }

    protected void link(GuiGraphics g, int ry, Glyph glyph, int color, String label, String value, boolean line, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        skin.settingIcon(g, glyph, color, this.x + 17, ry + 10.0F);
        int vw = value.isEmpty() ? 0 : Math.min(this.font.width(value), 40) + 4;
        Ui.text(g, Ui.clip(label, this.w - 52 - vw), this.x + 29, ry + 6, skin.text());
        if (!value.isEmpty()) {
            Ui.right(g, Component.literal(Ui.clip(value, 40)), this.x + this.w - 20, ry + 6, skin.dim());
        }

        Glyphs.NEXT.center(g, this.x + this.w - 13, ry + 10.0F, 7.0F, hot ? skin.text() : skin.faint());
        if (line) {
            skin.panelSeparator(g, this.x + 29, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    private String value(AdminPacket.Setting s) {
        return switch (s.kind()) {
            case 0 -> "";
            case 1 -> String.valueOf(s.value());
            default -> String.valueOf(s.list().size());
        };
    }

    private int control(AdminPacket.Setting s) {
        return s.kind() == 0 ? 28 : this.font.width(this.value(s)) + 20;
    }

    protected int height(AdminPacket.Setting s) {
        String label = this.label(s.key());
        String hint = this.hint(s.key());
        int labels = this.lines(label, this.w - 24 - this.control(s), 2).size();
        int hints = this.lines(hint, this.w - 24, 2).size();
        return 9 + labels * Math.max(10, Ui.line(label)) + hints * Ui.line(hint);
    }

    protected void setting(GuiGraphics g, int ry, AdminPacket.Setting s, boolean line) {
        PhoneSkin skin = this.skin();
        int rh = this.height(s);

        Runnable run = switch (s.kind()) {
            case 0 -> () -> this.flip(s);
            case 1 -> () -> this.phone.push(new AdminNumberPage(this.phone, s.key()));
            default -> () -> this.phone.push(new AdminListPage(this.phone, s.key()));
        };
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + rh, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + rh);
        }

        int ty = ry + 5;
        String label = this.label(s.key());
        int pitch = Math.max(10, Ui.line(label));

        for (FormattedCharSequence l : this.lines(label, this.w - 24 - this.control(s), 2)) {
            g.drawString(this.font, l, this.x + 12, ty, skin.text(), false);
            ty += pitch;
        }

        String hint = this.hint(s.key());
        pitch = Ui.line(hint);

        for (FormattedCharSequence l : this.lines(hint, this.w - 24, 2)) {
            g.drawString(this.font, l, this.x + 12, ty, skin.faint(), false);
            ty += pitch;
        }

        int right = this.x + this.w - 12;
        if (s.kind() == 0) {
            skin.toggle(g, right - 20, ry + 4, s.value() != 0);
        } else {
            Ui.right(g, Component.literal(this.value(s)), right - 9, ry + 5, skin.dim());
            Glyphs.NEXT.center(g, right - 1, ry + 9, 7.0F, hot ? skin.text() : skin.faint());
        }

        if (line) {
            skin.panelSeparator(g, this.x + 12, ry + rh - 1, this.x + this.w - 6);
        }
    }

    private void flip(AdminPacket.Setting s) {
        boolean on = s.value() == 0;
        int at = AdminClient.settings.indexOf(s);
        if (at >= 0) {
            AdminClient.settings.set(at, new AdminPacket.Setting(s.key(), s.group(), s.kind(), on ? 1 : 0, s.min(), s.max(), s.list()));
        }

        PhoneClient.act(ActionPacket.Op.ADMIN_SET, s.key(), String.valueOf(on));
    }

    protected static boolean matches(AdminPacket.Player p, String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty() && !p.name().toLowerCase(Locale.ROOT).contains(q)) {
            String digits = Numbers.clean(q);
            return !digits.isEmpty() && p.number().contains(digits);
        } else {
            return true;
        }
    }

    protected void person(GuiGraphics g, int ry, int rh, AdminPacket.Player p, int room) {
        PhoneSkin skin = this.skin();
        boolean online = PhoneClient.online(p.id());
        skin.avatar(g, p.id(), p.name(), this.x + 6, ry + (rh - 18) / 2, 18, skin.page());
        if (online) {
            skin.online(g, this.x + 21, ry + (rh - 18) / 2 + 15, 2.0F, skin.page());
        }

        Ui.text(g, Ui.clip(p.name(), room), this.x + 29, ry + rh / 2 - 9, skin.text());
        String sub = !online && p.seen() > 0L ? this.tr("isaacphone.admin.seen", new Object[]{Ui.ago(p.seen())}).getString() : Numbers.pretty(p.number());
        Ui.text(g, Ui.clip(sub, room + 14), this.x + 29, ry + rh / 2 + 1, skin.dim());
    }

    protected int search(GuiGraphics g, int top, EditBox box, String query) {
        PhoneSkin skin = this.skin();
        skin.field(g, this.x + 7, top + 2, this.x + this.w - 7, top + 18, box.isFocused());
        if (query.isEmpty()) {
            Ui.text(g, Ui.clip(this.tr("isaacphone.admin.search", new Object[0]).getString(), this.w - 26), this.x + 13, top + 7, skin.faint());
        }

        return top + 22;
    }

    protected boolean loading(GuiGraphics g, int top) {
        if (AdminClient.loaded) {
            return false;
        } else {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), this.x + this.w / 2, (top + this.y + this.h) / 2 - 4, this.skin().faint());
            return true;
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
