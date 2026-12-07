package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AdminPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

public class AdminPlayersPage extends AdminBase {
    private static final int TALL = 26;
    private static final int LABEL = 14;
    private EditBox box;
    private String query = "";

    public AdminPlayersPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        AdminClient.open();
    }

    @Override
    protected void init() {
        this.box = this.phone.field(this.x + 13, this.y + 27, this.w - 26, this.query, 24);
        this.box.setResponder(s -> this.query = s);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.players", new Object[0]).getString(), true);
        if (this.loading(g, top)) {
            this.box.setVisible(false);
        } else {
            this.box.setVisible(true);
            int area = this.search(g, top, this.box, this.query);
            int bottom = this.y + this.h;
            List<AdminPacket.Player> online = new ArrayList<>();
            List<AdminPacket.Player> away = new ArrayList<>();

            for (AdminPacket.Player p : AdminClient.players) {
                if (matches(p, this.query)) {
                    (PhoneClient.online(p.id()) ? online : away).add(p);
                }
            }

            if (online.isEmpty() && away.isEmpty()) {
                Ui.center(g, this.tr("isaacphone.admin.no_players", new Object[0]), this.x + this.w / 2, area + 14, skin.faint());
            } else {
                this.phone.clip(g, this.x, area, this.x + this.w, bottom);
                int start = area - this.scroll.at();
                int var14 = this.section(g, start, area, bottom, "isaacphone.admin.online_now", online);
                var14 = this.section(g, var14, area, bottom, "isaacphone.admin.offline", away);
                this.phone.unclip(g);
                this.scroll.content = var14 - start;
                this.scroll.view = bottom - area;
                this.scroll.bar(g, skin, this.x + this.w - 3, area, bottom - area);
            }
        }
    }

    private int section(GuiGraphics g, int yy, int area, int bottom, String key, List<AdminPacket.Player> list) {
        if (list.isEmpty()) {
            return yy;
        } else {
            PhoneSkin skin = this.skin();
            Ui.text(g, this.tr(key, new Object[]{list.size()}), this.x + 9, yy + 4, skin.dim());
            yy += 14;

            for (int i = 0; i < list.size(); i++) {
                AdminPacket.Player p = list.get(i);
                if (yy + 26 >= area && yy <= bottom) {
                    boolean hot = this.phone.hit(this.x, yy, this.x + this.w, yy + 26, () -> this.phone.push(new AdminPlayerPage(this.phone, p.id())));
                    if (hot) {
                        skin.rowHover(g, this.x, yy, this.x + this.w, yy + 26);
                    }

                    this.person(g, yy, 26, p, this.w - 50);
                    if (p.muted() > System.currentTimeMillis()) {
                        Glyphs.MIC_OFF.center(g, this.x + this.w - 12, yy + 13.0F, 8.0F, skin.negative());
                    }

                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 29, yy + 26 - 1, this.x + this.w);
                    }
                }

                yy += 26;
            }

            return yy + 4;
        }
    }
}
