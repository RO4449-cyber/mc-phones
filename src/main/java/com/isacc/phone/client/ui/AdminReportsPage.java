package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class AdminReportsPage extends AdminBase {
    private String armed = "";

    public AdminReportsPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.reports", new Object[0]).getString(), true);
        if (!this.loading(g, top)) {
            List<AdminPacket.Report> list = AdminClient.reports;
            if (!list.isEmpty()) {
                boolean confirm = this.armed.equals("all");
                boolean hot = this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, () -> {
                    if (!this.armed.equals("all")) {
                        this.armed = "all";
                        this.phone.notice(this.tr("isaacphone.admin.clear_sure", new Object[0]));
                    } else {
                        this.armed = "";
                        PhoneClient.act(ActionPacket.Op.ADMIN_CLEAR_REPORTS);
                    }
                });
                Glyphs.TRASH.center(g, this.x + this.w - 12, this.y + 10, 9.0F, confirm ? skin.negative() : (hot ? skin.accentHot() : skin.accent()));
            }

            int bottom = this.y + this.h;
            if (list.isEmpty()) {
                this.empty(g, Glyphs.FLAG, "isaacphone.admin.reports.none", top, bottom);
            } else {
                this.phone.clip(g, this.x, top, this.x + this.w, bottom);
                int start = top + 4 - this.scroll.at();
                int yy = start;

                for (AdminPacket.Report r : list) {
                    List<FormattedCharSequence> lines = this.font.split(Component.literal(r.text()), this.w - 22);
                    int shown = Math.min(3, lines.size());
                    int pitch = Ui.line(r.text());
                    int height = 20 + shown * pitch + 22;
                    if (yy + height >= top && yy <= bottom) {
                        this.card(g, r, lines.subList(0, shown), pitch, yy, height);
                    }

                    yy += height + 5;
                }

                this.phone.unclip(g);
                this.scroll.content = yy - start;
                this.scroll.view = bottom - top;
                this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
            }
        }
    }

    private void card(GuiGraphics g, AdminPacket.Report r, List<FormattedCharSequence> lines, int pitch, int ry, int height) {
        PhoneSkin skin = this.skin();
        skin.panel(g, this.x + 6, ry, this.x + this.w - 6, ry + height, 9.0F, false);
        Component ago = Component.literal(Ui.ago(r.time()));
        String who = r.reporter() + " → " + r.sender();
        Ui.text(g, Ui.bold(Ui.clip(who, this.w - 26 - this.font.width(ago))), this.x + 11, ry + 6, skin.text());
        Ui.right(g, ago, this.x + this.w - 11, ry + 6, skin.dim());
        int ty = ry + 18;

        for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, this.x + 11, ty, skin.dim(), false);
            ty += pitch;
        }

        int by = ry + height - 20;
        int count = r.post() ? 3 : 2;
        int gap = 4;
        int cw = (this.w - 22 - gap * (count - 1)) / count;
        int bx = this.x + 11;
        this.chip(
            g,
            bx,
            by,
            cw,
            "isaacphone.admin.mute_hour",
            false,
            "mute" + r.id(),
            () -> PhoneClient.act(ActionPacket.Op.ADMIN_MUTE, r.senderId().toString(), "60")
        );
        bx += cw + gap;
        if (r.post()) {
            this.chip(
                g,
                bx,
                by,
                cw,
                "isaacphone.admin.delete_post",
                true,
                "post" + r.id(),
                () -> PhoneClient.act(ActionPacket.Op.ADMIN_POST_DELETE, String.valueOf(r.msg()))
            );
            bx += cw + gap;
        }

        this.chip(g, bx, by, cw, "isaacphone.admin.dismiss", false, "", () -> PhoneClient.act(ActionPacket.Op.ADMIN_DISMISS, String.valueOf(r.id())));
    }

    private void chip(GuiGraphics g, int x0, int y0, int cw, String key, boolean danger, String token, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean confirm = !token.isEmpty() && this.armed.equals(token);
        boolean hot = this.phone.hit(x0, y0, x0 + cw, y0 + 15, () -> {
            if (!token.isEmpty() && !this.armed.equals(token)) {
                this.armed = token;
                this.phone.notice(this.tr("isaacphone.admin.again", new Object[0]));
            } else {
                this.armed = "";
                run.run();
            }
        });
        skin.chip(g, x0, y0, x0 + cw, y0 + 15, confirm || danger && hot, hot);
        this.fit(g, this.tr(key, new Object[0]), x0 + cw / 2.0F, y0 + 4, cw - 4, skin.chipText(confirm || danger && hot), false);
    }
}
