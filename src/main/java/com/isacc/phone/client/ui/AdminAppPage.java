package com.isacc.phone.client.ui;

import net.minecraft.client.gui.components.MultiLineEditBox;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AppSavePacket;
import com.isacc.phone.net.AppsPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class AdminAppPage extends AdminBase {
    static final String[] KINDS = new String[]{"player", "op", "link"};
    private final int id;
    String name;
    String title;
    String body;
    int icon;
    int color;
    final List<AppsPacket.Button> buttons = new ArrayList<>();
    private EditBox nameBox;
    private EditBox titleBox;
    private MultiLineEditBox bodyBox;
    private boolean dropping;

    public AdminAppPage(PhoneScreen phone, @Nullable AppsPacket.Entry app) {
        super(phone);
        this.id = app == null ? -1 : app.id();
        this.name = app == null ? "" : app.name();
        this.title = app == null ? "" : app.title();
        this.body = app == null ? "" : app.body();
        this.icon = app == null ? 0 : app.icon();
        this.color = app == null ? 0 : app.color();
        if (app != null) {
            this.buttons.addAll(app.buttons());
        }
    }

    @Override
    protected void init() {
        this.nameBox = this.phone.field(this.x + 13, this.y + 39, this.w - 26, this.name, 20);
        this.nameBox.setResponder(s -> this.name = s);
        this.titleBox = this.phone.field(this.x + 13, this.y + 72, this.w - 26, this.title, 48);
        this.titleBox.setResponder(s -> this.title = s);
        this.bodyBox = this.phone
            .widget(BirdEditor.create(this.font, this.x + 10, this.y + 101, this.w - 20, 46, this.tr("isaacphone.admin.app_body_hint", new Object[0])));
        this.bodyBox.setCharacterLimit(1000);
        this.bodyBox.setValue(this.body);
        this.bodyBox.setValueListener(s -> this.body = s);
        if (this.id < 0) {
            this.phone.focus(this.nameBox);
        }
    }

    private boolean ready() {
        return !this.name.isBlank();
    }

    private void save() {
        if (this.ready()) {
            Net.toServer(
                new AppSavePacket(
                    new AppsPacket.Entry(this.id, this.name.trim(), this.icon, this.color, this.title.trim(), this.body.trim(), new ArrayList<>(this.buttons))
                )
            );
            this.phone.focus(null);
            this.phone.back();
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr(this.id < 0 ? "isaacphone.admin.app_new" : "isaacphone.admin.app_edit", new Object[0]).getString(), true);
        boolean ok = this.ready();
        boolean hot = ok && this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, this::save);
        skin.check(g, this.x + this.w - 13, this.y + 10, ok, hot);
        Ui.text(g, this.tr("isaacphone.admin.app_name", new Object[0]), this.x + 9, top + 3, skin.dim());
        skin.field(g, this.x + 7, top + 14, this.x + this.w - 7, top + 30, this.nameBox.isFocused());
        Ui.text(g, this.tr("isaacphone.admin.app_title", new Object[0]), this.x + 9, top + 36, skin.dim());
        skin.field(g, this.x + 7, top + 47, this.x + this.w - 7, top + 63, this.titleBox.isFocused());
        skin.field(g, this.x + 7, top + 79, this.x + this.w - 7, top + 129, this.bodyBox.isFocused());
        Ui.text(g, this.tr("isaacphone.admin.app_text", new Object[0]), this.x + 9, top + 68, skin.dim());
        int bottom = this.y + this.h;
        int area = top + 134;
        this.phone.clip(g, this.x, area, this.x + this.w, bottom);
        int start = area + 2 - this.scroll.at();
        skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + 24, 9.0F, false);
        int mid = this.x + this.w / 2;
        this.cycler(g, this.x + 6, start, mid, () -> this.icon = Math.floorMod(this.icon - 1, 24), () -> this.icon = Math.floorMod(this.icon + 1, 24));
        skin.appIcon(g, (this.x + 6 + mid) / 2.0F, start + 12, 16.0F, ServerIcons.color(this.color), ServerIcons.glyph(this.icon));
        this.cycler(
            g,
            mid,
            start,
            this.x + this.w - 6,
            () -> this.color = Math.floorMod(this.color - 1, AppsPacket.COLORS.length),
            () -> this.color = Math.floorMod(this.color + 1, AppsPacket.COLORS.length)
        );
        Ui.circle(g, (mid + this.x + this.w - 6) / 2.0F, start + 12, 6.0F, ServerIcons.color(this.color));
        int yy = start + 30;
        Ui.text(g, this.tr("isaacphone.admin.app_buttons", new Object[0]), this.x + 9, yy, skin.dim());
        yy += 11;
        int rows = this.buttons.size() + (this.buttons.size() < 6 ? 1 : 0);
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * rows, 9.0F, false);

        for (int i = 0; i < this.buttons.size(); i++) {
            AppsPacket.Button b = this.buttons.get(i);
            int index = i;
            boolean row = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new AdminButtonPage(this.phone, this, index)));
            if (row) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Glyph glyph = b.kind() == 2 ? Glyphs.GLOBE : (b.kind() == 1 ? Glyphs.SHIELD : Glyphs.SEND);
            skin.settingIcon(g, glyph, 0, this.x + 17, yy + 10.0F);
            Ui.text(g, Ui.clip(b.label(), this.w - 52), this.x + 29, yy + 6, skin.text());
            Glyphs.NEXT.center(g, this.x + this.w - 13, yy + 10.0F, 7.0F, row ? skin.text() : skin.faint());
            if (i < rows - 1) {
                skin.panelSeparator(g, this.x + 29, yy + 20 - 1, this.x + this.w - 6);
            }

            yy += 20;
        }

        if (this.buttons.size() < 6) {
            boolean add = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new AdminButtonPage(this.phone, this, -1)));
            if (add) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Glyphs.PLUS.center(g, this.x + 17, yy + 10.0F, 7.0F, add ? skin.accentHot() : skin.accent());
            Ui.text(
                g,
                Ui.clip(this.tr("isaacphone.admin.app_add_button", new Object[0]).getString(), this.w - 40),
                this.x + 29,
                yy + 6,
                add ? skin.accentHot() : skin.accent()
            );
            yy += 20;
        }

        yy += 8;
        if (this.id >= 0) {
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
            boolean kill = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> {
                if (!this.dropping) {
                    this.dropping = true;
                } else {
                    PhoneClient.act(ActionPacket.Op.APP_DELETE, String.valueOf(this.id));
                    this.phone.back();
                }
            });
            if (kill) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Ui.text(
                g,
                Ui.clip(this.tr(this.dropping ? "isaacphone.admin.again" : "isaacphone.admin.app_delete", new Object[0]).getString(), this.w - 26),
                this.x + 13,
                yy + 6,
                skin.negative()
            );
            if (!kill) {
                this.dropping = false;
            }

            yy += 26;
        }

        this.phone.unclip(g);
        this.scroll.content = yy - start;
        this.scroll.view = bottom - area;
        this.scroll.bar(g, skin, this.x + this.w - 3, area, bottom - area);
    }

    private void cycler(GuiGraphics g, int x0, int y0, int x1, Runnable less, Runnable more) {
        PhoneSkin skin = this.skin();
        boolean left = this.phone.hit(x0, y0, x0 + 16, y0 + 24, less);
        Glyphs.BACK.center(g, x0 + 9, y0 + 12, 7.0F, left ? skin.text() : skin.dim());
        boolean right = this.phone.hit(x1 - 16, y0, x1, y0 + 24, more);
        Glyphs.NEXT.center(g, x1 - 9, y0 + 12, 7.0F, right ? skin.text() : skin.dim());
    }

    void put(int index, AppsPacket.Button button) {
        if (index >= 0 && index < this.buttons.size()) {
            this.buttons.set(index, button);
        } else if (this.buttons.size() < 6) {
            this.buttons.add(button);
        }
    }

    void drop(int index) {
        if (index >= 0 && index < this.buttons.size()) {
            this.buttons.remove(index);
        }
    }

    static Component kind(int kind) {
        return Skins.current().tr("isaacphone.admin.app_kind." + KINDS[Math.max(0, Math.min(2, kind))]);
    }
}
