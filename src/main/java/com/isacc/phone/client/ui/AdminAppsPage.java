package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AppsPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class AdminAppsPage extends AdminBase {
    private static final int MAX = 8;

    public AdminAppsPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.apps", new Object[0]).getString(), true);
        int bottom = this.y + this.h;
        List<AppsPacket.Entry> apps = PhoneClient.serverApps;
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);
        int start = top + 4 - this.scroll.at();
        int yy = start;
        int rows = apps.size() + (apps.size() < 8 ? 1 : 0);
        skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + 20 * rows, 9.0F, false);

        for (int i = 0; i < apps.size(); i++) {
            AppsPacket.Entry app = apps.get(i);
            boolean hot = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new AdminAppPage(this.phone, app)));
            if (hot) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            skin.appIcon(g, this.x + 17, yy + 10.0F, 13.0F, ServerIcons.color(app.color()), ServerIcons.glyph(app.icon()));
            Ui.text(g, Ui.clip(app.name(), this.w - 52), this.x + 29, yy + 6, skin.text());
            Glyphs.NEXT.center(g, this.x + this.w - 13, yy + 10.0F, 7.0F, hot ? skin.text() : skin.faint());
            if (i < rows - 1) {
                skin.panelSeparator(g, this.x + 29, yy + 20 - 1, this.x + this.w - 6);
            }

            yy += 20;
        }

        if (apps.size() < 8) {
            boolean add = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new AdminAppPage(this.phone, null)));
            if (add) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Glyphs.PLUS.center(g, this.x + 17, yy + 10.0F, 7.0F, add ? skin.accentHot() : skin.accent());
            Ui.text(
                g,
                Ui.clip(this.tr("isaacphone.admin.app_new", new Object[0]).getString(), this.w - 40),
                this.x + 29,
                yy + 6,
                add ? skin.accentHot() : skin.accent()
            );
            yy += 20;
        }

        yy += 8;
        yy = this.paragraph(g, this.tr("isaacphone.admin.apps_hint", new Object[0]).getString(), 8, yy, skin.faint()) + 4;
        this.phone.unclip(g);
        this.scroll.content = yy - start;
        this.scroll.view = bottom - top;
        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }
}
