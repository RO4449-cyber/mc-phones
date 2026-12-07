package com.isacc.phone.client.ui;

import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.BirdPacket;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class BirdProfilePage extends BirdList {
    private final int account;

    public BirdProfilePage(PhoneScreen phone, int account) {
        super(phone);
        this.account = account;
    }

    private boolean mine() {
        return BirdClient.me != null && BirdClient.me.id() == this.account;
    }

    @Nullable
    private BirdPacket.Account card() {
        if (this.mine()) {
            return BirdClient.me;
        } else {
            BirdPacket.Account who = BirdClient.author;
            return who != null && who.id() == this.account ? who : null;
        }
    }

    @Override
    protected void shown() {
        BirdClient.openAuthor(this.account);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        BirdPacket.Account who = this.card();
        int top = this.header(g, who == null ? "" : who.name(), true);
        int cx = this.x + this.w / 2;
        if (who == null) {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), cx, top + 30, skin.faint());
        } else {
            if (who.official() && who.photo() == 0) {
                skin.serviceAvatar(g, cx - 18, top, 36, skin.page());
            } else {
                skin.birdAvatar(g, who.photo(), who.user(), cx - 18, top, 36, skin.page());
            }

            int yy = top + 40;
            Component name = this.fitted(who.name(), this.w - 12 - (who.official() ? 10 : 0));
            int nw = this.font.width(name) + (who.official() ? 9 : 0);
            Ui.text(g, name, cx - nw / 2, yy, skin.text());
            if (who.official()) {
                skin.officialBadge(g, cx - nw / 2 + this.font.width(name) + 2, yy + 3.5F);
            }

            Ui.center(g, Component.literal(Ui.clip("@" + who.user(), this.w - 12)), cx, yy + 10, skin.dim());
            String joined = DateTimeFormatter.ofPattern("MMM yyyy", Ui.locale()).format(Instant.ofEpochMilli(who.joined()).atZone(ZoneId.systemDefault()));
            String line = this.tr("isaacphone.bird.stats", new Object[]{joined}).getString();
            Ui.center(g, Component.literal(Ui.clip(line, this.w - 12)), cx, yy + 21, skin.faint());
            yy += 33;
            if (this.mine()) {
                boolean edit = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 16, () -> this.phone.push(new BirdAccountPage(this.phone, false)));
                skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 16, 8.0F, edit);
                this.fit(g, this.tr("isaacphone.bird.edit", new Object[0]), cx, yy + 4, this.w - 20, skin.text(), false);
                yy += 20;
            }

            g.fill(this.x, yy + 2, this.x + this.w, yy + 3, skin.rule());
            int listTop = yy + 3;
            if (!BirdClient.authorLoaded || BirdClient.authorId != this.account) {
                Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), cx, listTop + 12, skin.faint());
            } else if (BirdClient.authored.isEmpty()) {
                Ui.center(g, this.tr("isaacphone.bird.none", new Object[0]), cx, listTop + 12, skin.faint());
            } else {
                this.posts(g, BirdClient.authored, listTop, this.y + this.h, BirdClient.authorMore, BirdClient::moreAuthor);
            }
        }
    }

    @Override
    protected void profile(BirdPacket.Post post) {
        if (post.account() != this.account) {
            super.profile(post);
        }
    }
}
