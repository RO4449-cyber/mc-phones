package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AdminPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class AdminPage extends AdminBase {
    private static final Glyph[] GROUPS = new Glyph[]{Glyphs.PHONE, Glyphs.SPEAKER, Glyphs.CHAT, Glyphs.BLOCK, Glyphs.BIRD};
    private static final int[] COLORS = new int[]{-13318311, -12743681, -24822, -45730, -41830};

    public AdminPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        AdminClient.open();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.title", new Object[0]).getString(), true);
        if (!PhoneClient.admin) {
            this.empty(g, Glyphs.SHIELD, "isaacphone.admin.denied", top, this.y + this.h);
        } else if (!this.loading(g, top)) {
            int bottom = this.y + this.h;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int start = top + 4 - this.scroll.at();
            skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + 100, 9.0F, false);
            this.link(
                g,
                start,
                Glyphs.MEGAPHONE,
                -1018066,
                this.tr("isaacphone.admin.announce", new Object[0]).getString(),
                "",
                true,
                () -> this.phone.push(new AnnouncePage(this.phone))
            );
            int yy = start + 20;
            String reports = AdminClient.reports.isEmpty() ? "" : String.valueOf(AdminClient.reports.size());
            this.link(
                g,
                yy,
                Glyphs.FLAG,
                -45730,
                this.tr("isaacphone.admin.reports", new Object[0]).getString(),
                reports,
                true,
                () -> this.phone.push(new AdminReportsPage(this.phone))
            );
            yy += 20;
            this.link(
                g,
                yy,
                Glyphs.PERSON,
                -12743681,
                this.tr("isaacphone.admin.players", new Object[0]).getString(),
                String.valueOf(online()),
                true,
                () -> this.phone.push(new AdminPlayersPage(this.phone))
            );
            yy += 20;
            this.link(
                g,
                yy,
                Glyphs.SIREN,
                -1558449,
                this.tr("isaacphone.admin.services", new Object[0]).getString(),
                String.valueOf(AdminClient.services.size()),
                true,
                () -> this.phone.push(new AdminServicesPage(this.phone))
            );
            yy += 20;
            this.link(
                g,
                yy,
                Glyphs.GRID,
                -7896616,
                this.tr("isaacphone.admin.apps", new Object[0]).getString(),
                String.valueOf(PhoneClient.serverApps.size()),
                false,
                () -> this.phone.push(new AdminAppsPage(this.phone))
            );
            yy += 27;
            Ui.text(g, this.tr("isaacphone.admin.settings", new Object[0]), this.x + 9, yy, skin.dim());
            yy += 11;
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 120, 9.0F, false);

            for (int i = 0; i < GROUPS.length; i++) {
                int group = i;
                this.link(
                    g,
                    yy,
                    GROUPS[i],
                    COLORS[i],
                    this.tr("isaacphone.admin.group." + i, new Object[0]).getString(),
                    "",
                    true,
                    () -> this.phone.push(new AdminSettingsPage(this.phone, group))
                );
                yy += 20;
            }

            AdminPacket.Setting admins = AdminClient.setting("admins");
            this.link(
                g,
                yy,
                Glyphs.SHIELD,
                -9470818,
                this.tr("isaacphone.admin.admins", new Object[0]).getString(),
                admins == null ? "" : String.valueOf(admins.list().size()),
                false,
                () -> this.phone.push(new AdminListPage(this.phone, "admins"))
            );
            yy += 28;
            Component live = this.tr("isaacphone.admin.live", new Object[0]);
            int pitch = Ui.line(live);

            for (FormattedCharSequence line : this.font.split(live, this.w - 16)) {
                g.drawString(this.font, line, this.x + 9, yy, skin.faint(), false);
                yy += pitch;
            }

            this.phone.unclip(g);
            this.scroll.content = yy + 4 - start;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private static int online() {
        int n = 0;

        for (AdminPacket.Player p : AdminClient.players) {
            if (PhoneClient.online(p.id())) {
                n++;
            }
        }

        return n;
    }
}
