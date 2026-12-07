package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Video;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class ContactPage extends Page {
    final String number;
    private boolean armed;

    public ContactPage(PhoneScreen phone, String number) {
        super(phone);
        this.number = number;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, "", true);
        String name = PhoneClient.display(this.number);
        UUID id = PhoneClient.idFor(this.number);
        boolean saved = PhoneClient.saved(this.number);
        boolean blocked = PhoneClient.blocked.contains(this.number);
        int cx = this.x + this.w / 2;
        skin.avatar(g, id, name, cx - 18, top, 36, skin.page());
        if (PhoneClient.online(id)) {
            skin.online(g, cx + 13, top + 31, 3.5F, skin.page());
        }

        Ui.center(g, Ui.bold(Ui.clip(name, this.w - 16)), cx, top + 41, skin.text());
        Ui.center(g, Component.literal(Numbers.pretty(this.number)), cx, top + 52, skin.dim());
        if (blocked) {
            Ui.center(g, this.tr("isaacphone.contact.blocked", new Object[0]), cx, top + 62, skin.negative());
        }

        int ay = top + (blocked ? 74 : 66);
        if (PhoneClient.video) {
            int third = (this.w - 12 - 8) / 3;
            int a = this.x + 6 + third;
            int b = a + 4 + third;
            this.action(
                g, this.x + 6, ay, a, PhoneSkin.Button.MESSAGE, "isaacphone.contact.message", () -> this.phone.push(new ChatPage(this.phone, this.number))
            );
            this.action(g, a + 4, ay, b, PhoneSkin.Button.CALL, "isaacphone.contact.call", () -> {
                PhoneClient.dial(this.number);
                this.phone.push(new CallPage(this.phone));
            });
            boolean hot = this.phone.hit(b + 4, ay, this.x + this.w - 6, ay + 30, () -> {
                Video.dialed();
                PhoneClient.dial(this.number);
                this.phone.push(new CallPage(this.phone));
            });
            skin.videoAction(g, b + 4, ay, this.x + this.w - 6, ay + 30, this.tr("isaacphone.contact.video", new Object[0]), hot);
        } else {
            int mid = this.x + this.w / 2;
            this.action(
                g,
                this.x + 6,
                ay,
                mid - 3,
                PhoneSkin.Button.MESSAGE,
                "isaacphone.contact.message",
                () -> this.phone.push(new ChatPage(this.phone, this.number))
            );
            this.action(g, mid + 3, ay, this.x + this.w - 6, PhoneSkin.Button.CALL, "isaacphone.contact.call", () -> {
                PhoneClient.dial(this.number);
                this.phone.push(new CallPage(this.phone));
            });
        }

        int oy = ay + 38;
        int rows = saved ? 4 : 2;
        skin.panel(g, this.x + 6, oy, this.x + this.w - 6, oy + rows * 20, 8.0F, false);
        int ry = oy;
        if (saved) {
            this.option(g, oy, "isaacphone.contact.edit", skin.text(), true, () -> this.phone.push(new EditContactPage(this.phone, this.number, name, false)));
            ry = oy + 20;
            boolean star = PhoneClient.favorites.contains(this.number);
            this.option(
                g,
                ry,
                star ? "isaacphone.contact.unfavorite" : "isaacphone.contact.favorite",
                skin.accent(),
                true,
                () -> PhoneClient.act(star ? ActionPacket.Op.UNFAVORITE : ActionPacket.Op.FAVORITE, this.number)
            );
        } else {
            this.option(g, oy, "isaacphone.contact.add", skin.accent(), true, () -> this.phone.push(new EditContactPage(this.phone, this.number, "", true)));
        }

        ry += 20;
        this.option(
            g,
            ry,
            blocked ? "isaacphone.contact.unblock" : "isaacphone.contact.block",
            blocked ? skin.accent() : skin.negative(),
            saved,
            () -> PhoneClient.act(blocked ? ActionPacket.Op.UNBLOCK : ActionPacket.Op.BLOCK, this.number)
        );
        if (saved) {
            ry += 20;
            this.option(g, ry, this.armed ? "isaacphone.contact.confirm" : "isaacphone.contact.delete", skin.negative(), false, () -> {
                if (!this.armed) {
                    this.armed = true;
                } else {
                    PhoneClient.act(ActionPacket.Op.DELETE, this.number);
                    this.armed = false;
                }
            });
        }
    }

    private void action(GuiGraphics g, int x0, int y0, int x1, PhoneSkin.Button kind, String key, Runnable run) {
        boolean hot = this.phone.hit(x0, y0, x1, y0 + 30, run);
        this.skin().action(g, x0, y0, x1, y0 + 30, kind, this.tr(key, new Object[0]), hot);
    }

    private void option(GuiGraphics g, int ry, String key, int color, boolean line, Runnable run) {
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            this.skin().panel(g, this.x + 6, ry, this.x + this.w - 6, ry + 20, 8.0F, true);
        }

        Ui.text(g, this.tr(key, new Object[0]), this.x + 13, ry + 6, color);
        if (line) {
            this.skin().panelSeparator(g, this.x + 13, ry + 19, this.x + this.w - 6);
        }
    }
}
