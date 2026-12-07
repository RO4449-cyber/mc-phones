package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class AdminPlayerPage extends AdminBase {
    private static final int[] MINUTES = new int[]{15, 60, 1440};
    private final UUID id;
    private EditBox numberBox;
    private String number = "";
    private boolean armed;

    public AdminPlayerPage(PhoneScreen phone, UUID id) {
        super(phone);
        this.id = id;
        AdminPacket.Player p = AdminClient.player(id);
        if (p != null) {
            this.number = Numbers.pretty(p.number());
        }
    }

    @Override
    protected void init() {
        this.numberBox = this.phone.field(this.x + 13, this.y + 87, this.w - 41, this.number, 13);
        this.numberBox.setFilter(s -> s.chars().allMatch(c -> c >= 48 && c <= 57 || c == 45 || c == 32));
        this.numberBox.setResponder(s -> this.number = s);
    }

    private boolean changed(AdminPacket.Player p) {
        String digits = Numbers.clean(this.number);
        return Numbers.valid(digits) && !digits.equals(p.number());
    }

    private void renumber() {
        AdminPacket.Player p = AdminClient.player(this.id);
        if (p != null && this.changed(p)) {
            PhoneClient.act(ActionPacket.Op.ADMIN_NUMBER, this.id.toString(), Numbers.clean(this.number));
            this.phone.focus(null);
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        AdminPacket.Player p = AdminClient.player(this.id);
        int top = this.header(g, p == null ? "" : p.name(), true);
        if (p == null) {
            this.numberBox.setVisible(false);
            this.empty(g, Glyphs.PERSON, "isaacphone.admin.gone", top, this.y + this.h);
        } else {
            int bottom = this.y + this.h;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int start = top - this.scroll.at();
            int cx = this.x + this.w / 2;
            boolean online = PhoneClient.online(this.id);
            skin.avatar(g, this.id, p.name(), cx - 15, start + 2, 30, skin.page());
            if (online) {
                skin.online(g, cx + 11, start + 28, 2.5F, skin.page());
            }

            String sub = p.bird().isEmpty() ? this.tr("isaacphone.admin.no_bird", new Object[0]).getString() : "@" + p.bird();
            Ui.center(g, Component.literal(Ui.clip(sub, this.w - 12)), cx, start + 37, skin.dim());
            int yy = start + 51;
            if (!online && p.seen() > 0L) {
                String seen = this.tr("isaacphone.admin.seen", new Object[]{Ui.ago(p.seen())}).getString();
                Ui.center(g, Component.literal(Ui.clip(seen, this.w - 12)), cx, start + 47, skin.faint());
                yy += 10;
            }

            Ui.text(g, this.tr("isaacphone.admin.number", new Object[0]), this.x + 9, yy, skin.dim());
            skin.field(g, this.x + 7, yy + 11, this.x + this.w - 27, yy + 27, this.numberBox.isFocused());
            this.numberBox.setY(yy + 16);
            this.numberBox.setVisible(yy + 11 >= top && yy + 27 <= bottom);
            boolean ok = this.changed(p);
            boolean hot = ok && this.phone.hit(this.x + this.w - 25, yy + 11, this.x + this.w - 5, yy + 27, this::renumber);
            skin.check(g, this.x + this.w - 15, yy + 19, ok, hot);
            yy += 34;
            long now = System.currentTimeMillis();
            boolean muted = p.muted() > now;
            String state = muted
                ? this.tr("isaacphone.admin.muted_until", new Object[]{Ui.clock(p.muted())}).getString()
                : this.tr("isaacphone.admin.not_muted", new Object[0]).getString();
            Ui.text(g, Ui.clip(state, this.w - 16), this.x + 9, yy, muted ? skin.negative() : skin.dim());
            yy += 12;
            int rows = MINUTES.length + (muted ? 1 : 0);
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * rows, 9.0F, false);

            for (int i = 0; i < MINUTES.length; i++) {
                int minutes = MINUTES[i];
                this.action(
                    g,
                    yy,
                    this.tr("isaacphone.admin.mute_for." + i, new Object[0]).getString(),
                    skin.text(),
                    i < rows - 1,
                    () -> PhoneClient.act(ActionPacket.Op.ADMIN_MUTE, this.id.toString(), String.valueOf(minutes))
                );
                yy += 20;
            }

            if (muted) {
                this.action(
                    g,
                    yy,
                    this.tr("isaacphone.admin.unmute", new Object[0]).getString(),
                    skin.accent(),
                    false,
                    () -> PhoneClient.act(ActionPacket.Op.ADMIN_MUTE, this.id.toString(), "0")
                );
                yy += 20;
            }

            yy += 7;
            if (p.photo()) {
                skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
                this.action(
                    g,
                    yy,
                    this.tr(this.armed ? "isaacphone.admin.again" : "isaacphone.admin.reset_photos", new Object[0]).getString(),
                    skin.negative(),
                    false,
                    () -> {
                        if (!this.armed) {
                            this.armed = true;
                        } else {
                            this.armed = false;
                            PhoneClient.act(ActionPacket.Op.ADMIN_PHOTO_RESET, this.id.toString());
                        }
                    }
                );
                yy += 20;
            }

            this.phone.unclip(g);
            this.scroll.content = yy + 4 - start;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void action(GuiGraphics g, int ry, String label, int color, boolean line, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        Ui.text(g, Ui.clip(label, this.w - 26), this.x + 13, ry + 6, color);
        if (line) {
            skin.panelSeparator(g, this.x + 13, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            this.renumber();
            return true;
        }
    }
}
