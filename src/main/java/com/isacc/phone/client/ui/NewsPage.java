package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.NewsPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class NewsPage extends Page {
    private final Page.Scroll scroll = new Page.Scroll();
    private int armed = -1;

    public NewsPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        PhoneClient.seenNews();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.news.title", new Object[0]).getString(), true);
        int bottom = this.y + this.h;
        List<NewsPacket.Item> list = PhoneClient.news;
        if (list.isEmpty()) {
            this.empty(g, Glyphs.MEGAPHONE, "isaacphone.news.empty", top, bottom);
        } else {
            PhoneClient.seenNews();
            int off = this.scroll.at();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int ry = top + 4 - off;
            boolean keep = false;

            for (NewsPacket.Item item : list) {
                List<FormattedCharSequence> lines = this.font.split(Component.literal(item.text()), this.w - 20);
                int pitch = Ui.line(item.text());
                int height = 22 + lines.size() * pitch + 8;
                if (ry + height >= top && ry <= bottom) {
                    keep |= this.card(g, item, lines, pitch, ry, height);
                }

                ry += height + 5;
            }

            this.phone.unclip(g);
            if (!keep) {
                this.armed = -1;
            }

            this.scroll.content = ry + off - top;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private boolean card(GuiGraphics g, NewsPacket.Item item, List<FormattedCharSequence> lines, int pitch, int ry, int height) {
        PhoneSkin skin = this.skin();
        skin.panel(g, this.x + 6, ry, this.x + this.w - 6, ry + height, 9.0F, false);
        skin.newsIcon(g, this.x + 16, ry + 11, 12.0F);
        String from = item.from().isEmpty() ? this.tr("isaacphone.news.title", new Object[0]).getString() : item.from();
        Component when = Component.literal(Ui.brief(item.time()));
        Ui.text(g, Ui.bold(Ui.clip(from, this.w - 44 - this.font.width(when))), this.x + 26, ry + 7, skin.text());
        Ui.right(g, when, this.x + this.w - 11, ry + 7, skin.dim());
        int ty = ry + 22;

        for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, this.x + 11, ty, skin.text(), false);
            ty += pitch;
        }

        if (PhoneClient.admin && this.phone.hover(this.x + 6, ry, this.x + this.w - 6, ry + height)) {
            boolean confirm = this.armed == item.id();
            boolean hot = this.phone.hit(this.x + this.w - 24, ry + height - 18, this.x + this.w - 8, ry + height - 2, () -> {
                if (this.armed != item.id()) {
                    this.armed = item.id();
                    this.phone.notice(this.tr("isaacphone.news.delete_sure", new Object[0]));
                } else {
                    this.armed = -1;
                    PhoneClient.act(ActionPacket.Op.ADMIN_NEWS_DELETE, String.valueOf(item.id()));
                }
            });
            skin.iconChip(g, this.x + this.w - 16, ry + height - 10, Glyphs.TRASH, confirm, hot);
            return confirm;
        } else {
            return false;
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
