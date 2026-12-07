package com.isacc.phone.client.ui;

import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.BirdPacket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

abstract class BirdList extends Page {
    protected final Page.Scroll scroll = new Page.Scroll();
    private final Map<Integer, BirdList.Layout> layouts = new HashMap<>();
    private int laidWidth = -1;
    private Font laidFont;
    private int armed = -1;

    protected BirdList(PhoneScreen phone) {
        super(phone);
    }

    private int pictureHeight() {
        return Math.round((this.w - 35) * 0.75F);
    }

    private BirdList.Layout layout(BirdPacket.Post post) {
        if (this.laidWidth != this.w || this.laidFont != this.font) {
            this.layouts.clear();
            this.laidWidth = this.w;
            this.laidFont = this.font;
        }

        BirdList.Layout cached = this.layouts.get(post.id());
        if (cached != null && cached.text().equals(post.text()) && cached.image() == post.image() > 0 && cached.pinned() == post.pinned()) {
            return cached;
        } else {
            int shift = post.pinned() ? 14 : 0;
            Component body = post.pinned() ? Ui.strong(Component.literal(post.text())) : Component.literal(post.text());
            List<FormattedCharSequence> lines = post.text().isEmpty() ? List.of() : this.font.split(body, this.w - 35);
            int pitch = Ui.line(post.text());
            int yy = 25 + lines.size() * pitch;
            int picture = -1;
            if (post.image() > 0) {
                yy += lines.isEmpty() ? 0 : 3;
                picture = yy;
                yy += this.pictureHeight();
            }

            yy += 5;
            int var13 = yy + 16;
            BirdList.Layout made = new BirdList.Layout(
                post.text(), post.image() > 0, post.pinned(), lines, pitch, var13 + shift + (shift > 0 ? 4 : 0), picture, yy, shift
            );
            this.layouts.put(post.id(), made);
            return made;
        }
    }

    protected void posts(GuiGraphics g, List<BirdPacket.Post> posts, int top, int bottom, boolean more, Runnable loadMore) {
        PhoneSkin skin = this.skin();
        int total = 0;

        for (BirdPacket.Post post : posts) {
            total += this.layout(post).height();
        }

        this.scroll.content = total + (more ? 18 : 0);
        this.scroll.view = bottom - top;
        int off = this.scroll.at();
        if (more && off + this.scroll.view >= this.scroll.content - 60) {
            loadMore.run();
        }

        this.phone.clip(g, this.x, top, this.x + this.w, bottom);
        int ry = top - off;
        boolean keep = false;

        for (BirdPacket.Post post : posts) {
            BirdList.Layout l = this.layout(post);
            if (ry + l.height() >= top && ry <= bottom) {
                keep |= this.card(g, post, l, ry);
            }

            ry += l.height();
        }

        if (more) {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), this.x + this.w / 2, ry + 5, skin.faint());
        }

        this.phone.unclip(g);
        if (!keep) {
            this.armed = -1;
        }

        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    private boolean card(GuiGraphics g, BirdPacket.Post post, BirdList.Layout l, int top) {
        PhoneSkin skin = this.skin();
        boolean mine = post.mine();
        boolean remove = mine || PhoneClient.admin;
        boolean over = this.phone.hover(this.x, top, this.x + this.w, top + l.height());
        this.phone.hit(this.x, top, this.x + this.w, top + l.height(), () -> this.phone.push(new BirdThreadPage(this.phone, post.id())));
        int ry = top + l.shift();
        if (post.pinned()) {
            Ui.round(g, this.x + 2, top + 2, this.x + this.w - 2, top + l.height() - 2, 8.0F, 619198543);
            Glyphs.PIN.center(g, this.x + 12, top + 9, 7.0F, -34179);
            Ui.text(g, Ui.clip(this.tr("isaacphone.bird.pinned", new Object[0]).getString(), this.w - 30), this.x + 19, top + 5, -28783);
        }

        this.phone.hit(this.x + 4, ry + 2, this.x + 26, ry + 24, () -> this.profile(post));
        if (post.official() && post.photo() == 0) {
            skin.serviceAvatar(g, this.x + 6, ry + 4, 18, skin.page());
        } else {
            skin.birdAvatar(g, post.photo(), post.user(), this.x + 6, ry + 4, 18, skin.page());
        }

        String ago = Ui.ago(post.time());
        int aw = this.font.width(ago);
        Component name = this.fitted(post.name(), this.w - 42 - aw - (post.official() ? 10 : 0));
        Ui.text(g, name, this.x + 29, ry + 4, skin.text());
        if (post.official()) {
            skin.officialBadge(g, this.x + 31 + this.font.width(name), ry + 7.5F);
        }

        Ui.right(g, Component.literal(ago), this.x + this.w - 6, ry + 4, skin.dim());
        Ui.text(g, Ui.clip("@" + post.user(), this.w - 36), this.x + 29, ry + 13, skin.dim());
        int ty = ry + 25;

        for (FormattedCharSequence line : l.lines()) {
            g.drawString(this.font, line, this.x + 29, ty, skin.text(), false);
            ty += l.pitch();
        }

        if (l.picture() >= 0) {
            int py = ry + l.picture();
            skin.picture(g, this.x + 29, py, this.x + this.w - 6, py + this.pictureHeight(), Pictures.image(post.image()));
        }

        int ay = ry + l.actions();
        boolean reply = this.phone.hit(this.x + 25, ay - 3, this.x + 52, ay + 11, () -> this.phone.push(new BirdThreadPage(this.phone, post.id())));
        Glyphs.REPLY.center(g, this.x + 33, ay + 4, 7.0F, reply ? skin.text() : skin.dim());
        if (post.replies() > 0) {
            Ui.text(g, String.valueOf(post.replies()), this.x + 40, ay, skin.dim());
        }

        boolean like = this.phone.hit(this.x + 56, ay - 3, this.x + 86, ay + 11, () -> BirdClient.like(post));
        skin.heart(g, this.x + 64, ay + 4, post.liked(), like);
        if (post.likes() > 0) {
            Ui.text(g, String.valueOf(post.likes()), this.x + 71, ay, post.liked() ? skin.bird() : skin.dim());
        }

        boolean keep = false;
        if (over) {
            boolean confirm = this.armed == post.id();
            boolean hot = this.phone.hit(this.x + this.w - 20, ay - 3, this.x + this.w - 4, ay + 11, () -> {
                if (this.armed != post.id()) {
                    this.armed = post.id();
                    this.phone.notice(this.tr(remove ? "isaacphone.bird.delete_sure" : "isaacphone.chat.report_sure", new Object[0]));
                } else {
                    this.armed = -1;
                    PhoneClient.act(remove ? ActionPacket.Op.BIRD_DELETE : ActionPacket.Op.BIRD_REPORT, String.valueOf(post.id()));
                }
            });
            skin.iconChip(g, this.x + this.w - 12, ay + 4, remove ? Glyphs.TRASH : Glyphs.FLAG, confirm, hot);
            keep = confirm;
            if (post.official() && post.parent() == 0 && (mine || PhoneClient.admin)) {
                boolean pin = this.phone
                    .hit(
                        this.x + this.w - 38,
                        ay - 3,
                        this.x + this.w - 22,
                        ay + 11,
                        () -> PhoneClient.act(post.pinned() ? ActionPacket.Op.BIRD_UNPIN : ActionPacket.Op.BIRD_PIN, String.valueOf(post.id()))
                    );
                skin.iconChip(g, this.x + this.w - 30, ay + 4, Glyphs.PIN, post.pinned(), pin);
            }
        }

        if (!post.pinned()) {
            skin.separator(g, this.x + 29, top + l.height() - 1, this.x + this.w);
        }

        return keep;
    }

    protected void profile(BirdPacket.Post post) {
        this.phone.push(new BirdProfilePage(this.phone, post.account()));
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }

    private record Layout(
        String text, boolean image, boolean pinned, List<FormattedCharSequence> lines, int pitch, int height, int picture, int actions, int shift
    ) {
    }
}
