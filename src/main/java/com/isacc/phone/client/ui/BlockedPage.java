package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class BlockedPage extends Page {
    private final Page.Scroll scroll = new Page.Scroll();

    public BlockedPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.settings.blocked", new Object[0]).getString(), true);
        List<String> list = new ArrayList<>(PhoneClient.blocked);
        int bottom = this.y + this.h;
        if (list.isEmpty()) {
            this.empty(g, Glyphs.BLOCK, "isaacphone.blocked.empty", top, bottom);
        } else {
            int rowH = 26;
            this.scroll.content = list.size() * rowH;
            this.scroll.view = bottom - top;
            int off = this.scroll.at();
            Component undo = this.tr("isaacphone.contact.unblock", new Object[0]);
            int uw = this.font.width(undo);
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);

            for (int i = 0; i < list.size(); i++) {
                int ry = top + i * rowH - off;
                if (ry + rowH >= top && ry <= bottom) {
                    String number = list.get(i);
                    String name = PhoneClient.display(number);
                    skin.avatar(g, PhoneClient.idFor(number), name, this.x + 6, ry + 4, 18, skin.page());
                    Ui.text(g, Ui.bold(Ui.clip(name, this.w - 44 - uw)), this.x + 30, ry + 4, skin.text());
                    Ui.text(g, Numbers.pretty(number), this.x + 30, ry + 14, skin.dim());
                    boolean hot = this.phone
                        .hit(this.x + this.w - uw - 12, ry, this.x + this.w, ry + rowH, () -> PhoneClient.act(ActionPacket.Op.UNBLOCK, number));
                    Ui.right(g, undo, this.x + this.w - 7, ry + 9, hot ? skin.accentHot() : skin.accent());
                    skin.separator(g, this.x + 30, ry + rowH - 1, this.x + this.w);
                }
            }

            this.phone.unclip(g);
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
