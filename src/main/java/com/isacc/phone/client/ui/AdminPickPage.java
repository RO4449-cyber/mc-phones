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

public class AdminPickPage extends AdminBase {
    private static final int TALL = 26;
    private final String number;
    private EditBox box;
    private String query = "";

    public AdminPickPage(PhoneScreen phone, String number) {
        super(phone);
        this.number = number;
    }

    @Override
    protected void init() {
        this.box = this.phone.field(this.x + 13, this.y + 27, this.w - 26, this.query, 24);
        this.box.setResponder(s -> this.query = s);
    }

    private List<AdminPacket.Player> candidates() {
        AdminPacket.Service s = AdminClient.service(this.number);
        List<AdminPacket.Player> out = new ArrayList<>();

        for (AdminPacket.Player p : AdminClient.players) {
            if ((s == null || !s.staff().contains(p.id())) && matches(p, this.query)) {
                out.add(p);
            }
        }

        return out;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.add_staff", new Object[0]).getString(), true);
        int area = this.search(g, top, this.box, this.query);
        int bottom = this.y + this.h;
        List<AdminPacket.Player> list = this.candidates();
        if (list.isEmpty()) {
            Ui.center(g, this.tr("isaacphone.admin.no_players", new Object[0]), this.x + this.w / 2, area + 14, skin.faint());
        } else {
            this.phone.clip(g, this.x, area, this.x + this.w, bottom);
            int start = area - this.scroll.at();
            int yy = start;

            for (int i = 0; i < list.size(); i++) {
                AdminPacket.Player p = list.get(i);
                if (yy + 26 >= area && yy <= bottom) {
                    boolean hot = this.phone.hit(this.x, yy, this.x + this.w, yy + 26, () -> {
                        PhoneClient.act(ActionPacket.Op.ADMIN_STAFF_ADD, this.number, p.id().toString());
                        this.phone.back();
                    });
                    if (hot) {
                        skin.rowHover(g, this.x, yy, this.x + this.w, yy + 26);
                    }

                    this.person(g, yy, 26, p, this.w - 50);
                    Glyphs.PLUS.center(g, this.x + this.w - 13, yy + 13.0F, 7.0F, hot ? skin.accentHot() : skin.accent());
                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 29, yy + 26 - 1, this.x + this.w);
                    }
                }

                yy += 26;
            }

            this.phone.unclip(g);
            this.scroll.content = yy - start;
            this.scroll.view = bottom - area;
            this.scroll.bar(g, skin, this.x + this.w - 3, area, bottom - area);
        }
    }
}
