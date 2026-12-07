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
import org.jetbrains.annotations.Nullable;

public class AdminServicePage extends AdminBase {
    private String number;
    @Nullable
    private String pending;
    private EditBox nameBox;
    private EditBox numberBox;
    private String name = "";
    private String digits = "";
    private String armed = "";
    private boolean dropping;

    public AdminServicePage(PhoneScreen phone, String number) {
        super(phone);
        this.number = number;
        AdminPacket.Service s = AdminClient.service(number);
        if (s != null) {
            this.name = s.name();
            this.digits = s.number();
        }
    }

    @Override
    protected void init() {
        this.nameBox = this.phone.field(this.x + 13, this.y + 39, this.w - 26, this.name, 32);
        this.nameBox.setResponder(s -> this.name = s);
        this.numberBox = this.phone.field(this.x + 13, this.y + 72, this.w - 26, this.digits, 10);
        this.numberBox.setFilter(s -> s.chars().allMatch(c -> c >= 48 && c <= 57));
        this.numberBox.setResponder(s -> this.digits = s);
        if (this.number.isEmpty()) {
            this.phone.focus(this.nameBox);
        }
    }

    @Nullable
    private AdminPacket.Service service() {
        if (this.pending != null && AdminClient.service(this.pending) != null) {
            this.number = this.pending;
            this.pending = null;
        }

        return this.number.isEmpty() ? null : AdminClient.service(this.number);
    }

    private boolean ready(@Nullable AdminPacket.Service s) {
        return Numbers.valid(this.digits) && !this.name.isBlank() ? s == null || !s.name().equals(this.name.trim()) || !s.number().equals(this.digits) : false;
    }

    private void save() {
        AdminPacket.Service s = this.service();
        if (this.ready(s)) {
            PhoneClient.act(ActionPacket.Op.ADMIN_SERVICE, s == null ? "" : s.number(), this.digits + "|" + this.name.trim());
            this.pending = this.digits;
            this.phone.focus(null);
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        AdminPacket.Service s = this.service();
        int top = this.header(g, s == null ? this.tr("isaacphone.admin.service_new", new Object[0]).getString() : s.name(), true);
        boolean ok = this.ready(s);
        boolean hot = ok && this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, this::save);
        skin.check(g, this.x + this.w - 13, this.y + 10, ok, hot);
        Ui.text(g, this.tr("isaacphone.admin.service_name", new Object[0]), this.x + 9, top + 3, skin.dim());
        skin.field(g, this.x + 7, top + 14, this.x + this.w - 7, top + 30, this.nameBox.isFocused());
        Ui.text(g, this.tr("isaacphone.admin.service_number", new Object[0]), this.x + 9, top + 36, skin.dim());
        skin.field(g, this.x + 7, top + 47, this.x + this.w - 7, top + 63, this.numberBox.isFocused());
        int bottom = this.y + this.h;
        int area = top + 70;
        if (s == null) {
            this.paragraph(g, this.tr("isaacphone.admin.service_first", new Object[0]).getString(), 4, area + 2, skin.faint());
        } else {
            this.phone.clip(g, this.x, area, this.x + this.w, bottom);
            int start = area + 2 - this.scroll.at();
            int yy = start;
            if (!s.clash().isEmpty()) {
                yy = this.paragraph(g, this.tr("isaacphone.admin.clash", new Object[]{s.clash()}).getString(), 3, start, skin.negative()) + 4;
            }

            String bird = s.bird().isEmpty()
                ? this.tr("isaacphone.admin.service_bird_none", new Object[0]).getString()
                : this.tr("isaacphone.admin.service_bird", new Object[]{s.bird()}).getString();
            yy = this.paragraph(g, bird, 4, yy, skin.faint()) + 5;
            Ui.text(g, this.tr("isaacphone.admin.staff", new Object[]{s.staff().size()}), this.x + 9, yy, skin.dim());
            yy += 11;
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * (s.staff().size() + 1), 9.0F, false);
            boolean keep = false;

            for (UUID id : s.staff()) {
                keep |= this.member(g, yy, s, id);
                skin.panelSeparator(g, this.x + 29, yy + 20 - 1, this.x + this.w - 6);
                yy += 20;
            }

            boolean add = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new AdminPickPage(this.phone, s.number())));
            if (add) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Glyphs.PLUS.center(g, this.x + 17, yy + 10.0F, 7.0F, add ? skin.accentHot() : skin.accent());
            Ui.text(
                g,
                Ui.clip(this.tr("isaacphone.admin.add_staff", new Object[0]).getString(), this.w - 40),
                this.x + 29,
                yy + 6,
                add ? skin.accentHot() : skin.accent()
            );
            yy += 26;
            yy = this.paragraph(g, this.tr("isaacphone.admin.duty_hint", new Object[]{s.duty()}).getString(), 4, yy, skin.faint()) + 8;
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
            boolean kill = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> {
                if (!this.dropping) {
                    this.dropping = true;
                } else {
                    this.dropping = false;
                    PhoneClient.act(ActionPacket.Op.ADMIN_SERVICE_DELETE, s.number());
                    this.phone.back();
                }
            });
            if (kill) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Ui.text(
                g,
                Ui.clip(this.tr(this.dropping ? "isaacphone.admin.again" : "isaacphone.admin.service_delete", new Object[0]).getString(), this.w - 26),
                this.x + 13,
                yy + 6,
                skin.negative()
            );
            if (!kill) {
                this.dropping = false;
            }

            yy += 20;
            this.phone.unclip(g);
            if (!keep) {
                this.armed = "";
            }

            this.scroll.content = yy + 6 - start;
            this.scroll.view = bottom - area;
            this.scroll.bar(g, skin, this.x + this.w - 3, area, bottom - area);
        }
    }

    private boolean member(GuiGraphics g, int ry, AdminPacket.Service s, UUID id) {
        PhoneSkin skin = this.skin();
        AdminPacket.Player p = AdminClient.player(id);
        String who = p == null ? id.toString().substring(0, 8) : p.name();
        boolean over = this.phone.hover(this.x + 6, ry, this.x + this.w - 6, ry + 20);
        skin.avatar(g, id, who, this.x + 10, ry + 3, 14, skin.page());
        if (PhoneClient.online(id)) {
            skin.online(g, this.x + 22, ry + 15, 1.8F, skin.page());
        }

        Ui.text(g, Ui.bold(Ui.clip(who, this.w - (over ? 58 : 40))), this.x + 29, ry + 6, skin.text());
        if (!over) {
            return false;
        } else {
            String key = id.toString();
            boolean confirm = this.armed.equals(key);
            boolean hot = this.phone.hit(this.x + this.w - 24, ry + 2, this.x + this.w - 8, ry + 20 - 2, () -> {
                if (!this.armed.equals(key)) {
                    this.armed = key;
                    this.phone.notice(this.tr("isaacphone.admin.remove_sure", new Object[0]));
                } else {
                    this.armed = "";
                    PhoneClient.act(ActionPacket.Op.ADMIN_STAFF_REMOVE, s.number(), key);
                }
            });
            skin.iconChip(g, this.x + this.w - 16, ry + 10.0F, Glyphs.TRASH, confirm, hot);
            return confirm;
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            this.save();
            return true;
        }
    }
}
