package com.isacc.phone.client.ui;

import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.BirdPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class BirdThreadPage extends Page {
    private final int post;
    private final Page.Scroll scroll = new Page.Scroll();
    private EditBox input;
    private String draft = "";

    public BirdThreadPage(PhoneScreen phone, int post) {
        super(phone);
        this.post = post;
    }

    @Override
    protected void shown() {
        BirdClient.openThread(this.post);
    }

    @Override
    protected void init() {
        this.input = this.phone.field(this.x + 13, this.y + this.h - 16, this.w - 44, this.draft, 200);
        this.input.setResponder(s -> this.draft = s);
    }

    private void reply() {
        String text = this.draft.trim();
        if (!text.isEmpty() && !BirdClient.thread.isEmpty()) {
            PhoneClient.act(ActionPacket.Op.BIRD_POST, BirdClient.thread.get(0).id() + ":0", text);
            this.input.setValue("");
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.bird.thread", new Object[0]).getString(), true);
        g.fill(this.x, top - 1, this.x + this.w, top, skin.rule());
        int bottom = this.y + this.h - 24;
        if (BirdClient.threadGone) {
            Ui.center(g, this.tr("isaacphone.bird.gone", new Object[0]), this.x + this.w / 2, (top + bottom) / 2 - 4, skin.faint());
        } else if (BirdClient.threadLoaded && !BirdClient.thread.isEmpty()) {
            List<BirdPacket.Post> posts = BirdClient.thread;
            BirdPacket.Post main = posts.get(0);
            int off = this.scroll.at();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int yy = top + 5 - off;
            this.phone.hit(this.x + 4, yy - 2, this.x + 28, yy + 22, () -> this.phone.push(new BirdProfilePage(this.phone, main.account())));
            skin.birdAvatar(g, main.photo(), main.user(), this.x + 6, yy, 20, skin.page());
            Ui.text(g, this.fitted(main.name(), this.w - 36), this.x + 31, yy + 1, skin.text());
            Ui.text(g, Ui.clip("@" + main.user(), this.w - 36), this.x + 31, yy + 11, skin.dim());
            yy += 26;
            int pitch = Ui.line(main.text());

            for (FormattedCharSequence line : this.font.split(Component.literal(main.text()), this.w - 12)) {
                g.drawString(this.font, line, this.x + 6, yy, skin.text(), false);
                yy += pitch;
            }

            if (main.image() > 0) {
                Pictures.Slot picture = Pictures.image(main.image());
                int pw = this.w - 12;
                int ph = picture == null ? Math.round(pw * 0.75F) : Math.min(Math.round((float)(pw * picture.height()) / picture.width()), 110);
                yy += 3;
                skin.picture(g, this.x + 6, yy, this.x + 6 + pw, yy + ph, picture);
                yy += ph;
            }

            yy += 4;
            String when = Ui.brief(main.time()).equals(Ui.clock(main.time()))
                ? Ui.clock(main.time())
                : Ui.when(main.time()).getString() + " " + Ui.clock(main.time());
            Ui.text(g, Ui.clip(when, this.w - 12), this.x + 6, yy, skin.dim());
            yy += 12;
            skin.separator(g, this.x + 6, yy, this.x + this.w - 6);
            yy += 5;
            boolean like = this.phone.hit(this.x + 4, yy - 3, this.x + 44, yy + 11, () -> BirdClient.like(main));
            skin.heart(g, this.x + 12, yy + 4, main.liked(), like);
            Ui.text(g, String.valueOf(main.likes()), this.x + 19, yy, main.liked() ? skin.bird() : skin.dim());
            Glyphs.REPLY.center(g, this.x + 52, yy + 4, 7.0F, skin.dim());
            Ui.text(g, String.valueOf(main.replies()), this.x + 59, yy, skin.dim());
            yy += 13;
            skin.separator(g, this.x, yy, this.x + this.w);
            yy += 4;

            for (int i = 1; i < posts.size(); i++) {
                BirdPacket.Post reply = posts.get(i);
                this.phone.hit(this.x + 4, yy, this.x + 22, yy + 18, () -> this.phone.push(new BirdProfilePage(this.phone, reply.account())));
                skin.birdAvatar(g, reply.photo(), reply.user(), this.x + 6, yy + 1, 14, skin.page());
                String ago = Ui.ago(reply.time());
                Ui.text(g, this.fitted(reply.name(), this.w - 36 - this.font.width(ago)), this.x + 25, yy + 1, skin.text());
                Ui.right(g, Component.literal(ago), this.x + this.w - 6, yy + 1, skin.dim());
                yy += 11;
                pitch = Ui.line(reply.text());

                for (FormattedCharSequence line : this.font.split(Component.literal(reply.text()), this.w - 31)) {
                    g.drawString(this.font, line, this.x + 25, yy, skin.text(), false);
                    yy += pitch;
                }

                yy = Math.max(yy, yy + 18) + 5;
                skin.separator(g, this.x + 25, yy - 3, this.x + this.w);
            }

            this.phone.unclip(g);
            this.scroll.content = yy + off - top;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
            int iy = this.y + this.h - 21;
            skin.inputBar(g, this.x + 6, iy, this.x + this.w - 26, iy + 17);
            if (this.draft.isEmpty()) {
                Ui.text(g, Ui.clip(this.tr("isaacphone.bird.reply", new Object[0]).getString(), this.w - 44), this.x + 14, iy + 5, skin.faint());
            }

            boolean can = !this.draft.isBlank();
            boolean hot = can && this.phone.hit(this.x + this.w - 24, iy - 2, this.x + this.w, iy + 19, this::reply);
            skin.send(g, this.x + this.w - 14, iy + 8.5F, can, hot);
        } else {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), this.x + this.w / 2, (top + bottom) / 2 - 4, skin.faint());
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            this.reply();
            return true;
        }
    }
}
