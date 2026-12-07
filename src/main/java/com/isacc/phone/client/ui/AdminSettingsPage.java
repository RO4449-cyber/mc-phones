package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AdminPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class AdminSettingsPage extends AdminBase {
    private final int group;

    public AdminSettingsPage(PhoneScreen phone, int group) {
        super(phone);
        this.group = group;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.group." + this.group, new Object[0]).getString(), true);
        if (!this.loading(g, top)) {
            List<AdminPacket.Setting> list = new ArrayList<>();

            for (AdminPacket.Setting s : AdminClient.settings) {
                if (s.group() == this.group) {
                    list.add(s);
                }
            }

            int total = 0;

            for (AdminPacket.Setting sx : list) {
                total += this.height(sx);
            }

            int bottom = this.y + this.h;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int start = top + 4 - this.scroll.at();
            int yy = start;
            skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + total, 9.0F, false);

            for (int i = 0; i < list.size(); i++) {
                this.setting(g, yy, list.get(i), i < list.size() - 1);
                yy += this.height(list.get(i));
            }

            this.phone.unclip(g);
            this.scroll.content = yy + 6 - start;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }
}
