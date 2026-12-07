package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class AdminListPage extends AdminBase {
    private final String key;
    private EditBox input;
    private String draft = "";
    private String armed = "";

    public AdminListPage(PhoneScreen phone, String key) {
        super(phone);
        this.key = key;
    }

    @Override
    protected void init() {
        this.input = this.phone.field(this.x + 13, this.y + this.h - 16, this.w - 44, this.draft, 64);
        this.input.setResponder(s -> this.draft = s);
    }

    private List<String> items() {
        AdminPacket.Setting s = AdminClient.setting(this.key);
        return s == null ? List.of() : s.list();
    }

    private void add(String item) {
        String value = item.trim();
        if (!value.isEmpty()) {
            PhoneClient.act(ActionPacket.Op.ADMIN_ADD, this.key, value);
            this.input.setValue("");
        }
    }

    private List<String> suggestions() {
        List<String> out = new ArrayList<>();
        if (!this.key.equals("admins")) {
            return out;
        } else {
            for (AdminPacket.Player p : AdminClient.players) {
                if (PhoneClient.online(p.id())) {
                    boolean listed = false;

                    for (String s : this.items()) {
                        listed |= s.equalsIgnoreCase(p.name()) || s.equalsIgnoreCase(p.id().toString());
                    }

                    if (!listed) {
                        out.add(p.name());
                    }
                }
            }

            return out;
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        String title = this.key.equals("admins") ? this.tr("isaacphone.admin.admins", new Object[0]).getString() : this.label(this.key);
        int top = this.header(g, title, true);
        if (!this.loading(g, top)) {
            int bottom = this.y + this.h - 24;
            List<String> items = this.items();
            List<String> online = this.suggestions();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int start = top + 4 - this.scroll.at();
            String note = this.key.equals("admins") ? this.tr("isaacphone.admin.admins.hint", new Object[0]).getString() : this.hint(this.key);
            int yy = this.paragraph(g, note, 2, start, skin.faint()) + 3;
            boolean keep = false;
            if (items.isEmpty()) {
                Ui.text(g, this.tr("isaacphone.admin.list_empty", new Object[0]), this.x + 9, yy + 4, skin.faint());
                yy += 18;
            } else {
                skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * items.size(), 9.0F, false);

                for (int i = 0; i < items.size(); i++) {
                    keep |= this.item(g, yy, items.get(i), i < items.size() - 1);
                    yy += 20;
                }

                yy += 6;
            }

            if (!online.isEmpty()) {
                Ui.text(g, this.tr("isaacphone.admin.online", new Object[0]), this.x + 9, yy + 2, skin.dim());
                yy += 13;
                skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * online.size(), 9.0F, false);

                for (int i = 0; i < online.size(); i++) {
                    String name = online.get(i);
                    boolean hot = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.add(name));
                    if (hot) {
                        skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
                    }

                    Ui.text(g, Ui.bold(Ui.clip(name, this.w - 40)), this.x + 12, yy + 6, skin.text());
                    Glyphs.PLUS.center(g, this.x + this.w - 15, yy + 10.0F, 7.0F, hot ? skin.accentHot() : skin.accent());
                    if (i < online.size() - 1) {
                        skin.panelSeparator(g, this.x + 12, yy + 20 - 1, this.x + this.w - 6);
                    }

                    yy += 20;
                }

                yy += 6;
            }

            this.phone.unclip(g);
            if (!keep) {
                this.armed = "";
            }

            this.scroll.content = yy - start;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
            int iy = this.y + this.h - 21;
            skin.inputBar(g, this.x + 6, iy, this.x + this.w - 26, iy + 17);
            if (this.draft.isEmpty()) {
                Ui.text(g, Ui.clip(this.tr("isaacphone.admin.add." + this.key, new Object[0]).getString(), this.w - 44), this.x + 14, iy + 5, skin.faint());
            }

            boolean can = !this.draft.isBlank();
            boolean hotx = can && this.phone.hit(this.x + this.w - 24, iy - 2, this.x + this.w, iy + 19, () -> this.add(this.draft));
            skin.send(g, this.x + this.w - 14, iy + 8.5F, can, hotx);
        }
    }

    private boolean item(GuiGraphics g, int ry, String item, boolean line) {
        PhoneSkin skin = this.skin();
        int rowH = 20;
        boolean over = this.phone.hover(this.x + 6, ry, this.x + this.w - 6, ry + rowH);
        int room = over ? this.w - 40 : this.w - 22;
        Ui.text(g, Component.literal(Ui.clip(item, room)), this.x + 12, ry + 6, skin.text());
        if (line) {
            skin.panelSeparator(g, this.x + 12, ry + rowH - 1, this.x + this.w - 6);
        }

        if (!over) {
            return false;
        } else {
            boolean confirm = this.armed.equals(item);
            boolean hot = this.phone.hit(this.x + this.w - 24, ry + 2, this.x + this.w - 8, ry + rowH - 2, () -> {
                if (!this.armed.equals(item)) {
                    this.armed = item;
                    this.phone.notice(this.tr("isaacphone.admin.remove_sure", new Object[0]));
                } else {
                    this.armed = "";
                    PhoneClient.act(ActionPacket.Op.ADMIN_REMOVE, this.key, item);
                }
            });
            skin.iconChip(g, this.x + this.w - 16, ry + rowH / 2.0F, Glyphs.TRASH, confirm, hot);
            return confirm;
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            this.add(this.draft);
            return true;
        }
    }
}
