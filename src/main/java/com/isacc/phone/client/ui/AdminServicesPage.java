package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AdminPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class AdminServicesPage extends AdminBase {
    private static final int TALL = 28;

    public AdminServicesPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        AdminClient.open();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.admin.services", new Object[0]).getString(), true);
        if (!this.loading(g, top)) {
            this.action(g, Glyphs.PLUS, 9.0F, () -> this.phone.push(new AdminServicePage(this.phone, "")));
            int bottom = this.y + this.h;
            List<AdminPacket.Service> list = AdminClient.services;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            int start = top + 4 - this.scroll.at();
            int yy = start;
            if (list.isEmpty()) {
                Ui.center(g, this.tr("isaacphone.admin.services.empty", new Object[0]), this.x + this.w / 2, start + 14, skin.faint());
                yy = start + 32;
            } else {
                skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + 28 * list.size(), 9.0F, false);

                for (int i = 0; i < list.size(); i++) {
                    AdminPacket.Service s = list.get(i);
                    boolean hot = this.phone
                        .hit(this.x + 6, yy, this.x + this.w - 6, yy + 28, () -> this.phone.push(new AdminServicePage(this.phone, s.number())));
                    if (hot) {
                        skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 28);
                    }

                    skin.serviceAvatar(g, this.x + 10, yy + 5, 18, skin.page());
                    Ui.text(g, Ui.bold(Ui.clip(s.name(), this.w - 56)), this.x + 33, yy + 5, skin.text());
                    if (!s.clash().isEmpty()) {
                        Ui.text(
                            g,
                            Ui.clip(this.tr("isaacphone.admin.clash_short", new Object[]{Numbers.pretty(s.number())}).getString(), this.w - 56),
                            this.x + 33,
                            yy + 16,
                            skin.negative()
                        );
                    } else {
                        String count = String.valueOf(s.staff().size());
                        String number = Ui.clip(Numbers.pretty(s.number()), this.w - 70 - this.font.width(count));
                        Ui.text(g, number, this.x + 33, yy + 16, skin.dim());
                        int px = this.x + 39 + this.font.width(number);
                        Glyphs.PERSON.center(g, px + 3.5F, yy + 19.5F, 7.0F, skin.dim());
                        Ui.text(g, count, px + 9, yy + 16, skin.dim());
                    }

                    Glyphs.NEXT.center(g, this.x + this.w - 13, yy + 14.0F, 7.0F, hot ? skin.text() : skin.faint());
                    if (i < list.size() - 1) {
                        skin.panelSeparator(g, this.x + 33, yy + 28 - 1, this.x + this.w - 6);
                    }

                    yy += 28;
                }

                yy += 8;
            }

            yy = this.paragraph(g, this.tr("isaacphone.admin.services.hint", new Object[0]).getString(), 12, yy, skin.faint());
            this.phone.unclip(g);
            this.scroll.content = yy + 4 - start;
            this.scroll.view = bottom - top;
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }
}
