package com.isacc.phone.client.ui;

import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.BirdPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class BirdPage extends BirdList {
    public BirdPage(PhoneScreen phone) {
        super(phone);
    }

    public static Page open(PhoneScreen phone) {
        return (Page)(BirdClient.me == null ? new BirdAccountPage(phone, true) : new BirdPage(phone));
    }

    @Override
    protected void shown() {
        BirdClient.watching = true;
        BirdClient.openFeed();
    }

    @Override
    protected void hidden() {
        BirdClient.watching = false;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        boolean back = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
        skin.back(g, this.x + 7, this.y + 5, back);
        Glyphs.BIRD.center(g, this.x + this.w / 2.0F, this.y + 10, 11.0F, skin.bird());
        this.action(g, Glyphs.COMPOSE, 10.0F, () -> this.phone.push(new BirdPostPage(this.phone)));
        BirdPacket.Account me = BirdClient.me;
        if (me != null) {
            boolean mine = this.phone
                .hit(this.x + this.w - 42, this.y, this.x + this.w - 24, this.y + 20, () -> this.phone.push(new BirdProfilePage(this.phone, me.id())));
            skin.birdAvatar(g, me.photo(), me.user(), this.x + this.w - 40, this.y + 3, 14, skin.page());
            if (mine) {
                Ui.ring(g, this.x + this.w - 33, this.y + 10, 8.5F, 7.6F, skin.accent());
            }
        }

        int top = this.y + 20;
        g.fill(this.x, top - 1, this.x + this.w, top, skin.rule());
        int bottom = this.y + this.h;
        if (!BirdClient.feedLoaded) {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), this.x + this.w / 2, (top + bottom) / 2 - 4, skin.faint());
        } else if (BirdClient.feed.isEmpty()) {
            this.empty(g, Glyphs.BIRD, "isaacphone.bird.empty", top, bottom);
        } else {
            this.posts(g, BirdClient.feed, top, bottom, BirdClient.feedMore, BirdClient::more);
            if (BirdClient.fresh > 0 && this.scroll.at() > 12) {
                Component label = this.tr("isaacphone.bird.fresh", new Object[]{BirdClient.fresh});
                int pw = this.font.width(label) + 16;
                int px = this.x + (this.w - pw) / 2;
                boolean hot = this.phone.hit(px, top + 4, px + pw, top + 18, () -> {
                    this.scroll.top();
                    BirdClient.fresh = 0;
                });
                skin.chip(g, px, top + 4, px + pw, top + 18, false, hot);
                Ui.center(g, label, this.x + this.w / 2, top + 7, skin.text());
            }

            if (this.scroll.at() <= 12) {
                BirdClient.fresh = 0;
            }
        }
    }
}
