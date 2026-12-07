package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AppsPacket;
import java.util.List;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class ServerAppPage extends Page {
    private final int id;
    private final Page.Scroll scroll = new Page.Scroll();

    public ServerAppPage(PhoneScreen phone, int id) {
        super(phone);
        this.id = id;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        AppsPacket.Entry app = PhoneClient.serverApp(this.id);
        int top = this.header(g, app == null ? "" : app.name(), true);
        int bottom = this.y + this.h;
        if (app == null) {
            this.empty(g, Glyphs.GRID, "isaacphone.apps.gone", top, bottom);
        } else {
            int x0 = this.x + 6;
            int x1 = this.x + this.w - 6;
            int off = this.scroll.at();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int ry = top + 4 - off;
            skin.appIcon(g, this.x + this.w / 2.0F, ry + 17, 30.0F, ServerIcons.color(app.color()), ServerIcons.glyph(app.icon()));
            ry += 38;
            if (!app.title().isEmpty()) {
                for (FormattedCharSequence line : this.font.split(Ui.bold(app.title()), this.w - 16)) {
                    int lw = this.font.width(line);
                    g.drawString(this.font, line, this.x + (this.w - lw) / 2, ry, skin.text(), false);
                    ry += Ui.line(app.title()) + 1;
                }

                ry += 4;
            }

            if (!app.body().isEmpty()) {
                int pitch = Ui.line(app.body());
                List<FormattedCharSequence> lines = this.font.split(Component.literal(app.body()), x1 - x0 - 14);
                int height = lines.size() * pitch + 12;
                skin.panel(g, x0, ry, x1, ry + height, 10.0F, false);
                int ty = ry + 6;

                for (FormattedCharSequence line : lines) {
                    g.drawString(this.font, line, x0 + 7, ty, skin.text(), false);
                    ty += pitch;
                }

                ry += height + 6;
            }

            for (int i = 0; i < app.buttons().size(); i++) {
                AppsPacket.Button b = app.buttons().get(i);
                int index = i;
                boolean hot = this.phone.hit(x0, ry, x1, ry + 20, () -> this.press(app, b, index));
                skin.wideButton(g, x0, ry, x1, ry + 20, Component.literal(b.label()), i == 0, hot);
                if (b.kind() == 2) {
                    Glyphs.GLOBE.center(g, x1 - 10, ry + 10, 7.0F, i == 0 ? -15461599 : skin.dim());
                }

                ry += 24;
            }

            this.phone.unclip(g);
            this.scroll.content = ry + off - top;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void press(AppsPacket.Entry app, AppsPacket.Button b, int index) {
        if (b.kind() != 2) {
            PhoneClient.act(ActionPacket.Op.APP_RUN, String.valueOf(app.id()), String.valueOf(index));
            this.phone.notice(this.tr("isaacphone.apps.sent", new Object[0]));
        } else {
            String url = b.value();
            if (url.startsWith("https://") || url.startsWith("http://")) {
                Minecraft mc = Minecraft.getInstance();
                this.phone.park();
                mc.setScreen(new ConfirmLinkScreen(open -> {
                    if (open) {
                        Util.getPlatform().openUri(url);
                    }

                    this.phone.unpark();
                    mc.setScreen(this.phone);
                }, url, true));
            }
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
