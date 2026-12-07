package com.isacc.phone.client.skin;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.ui.EditContactPage;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.PhoneScreen;
import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.SyncPacket;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class Keypad implements Dialer {
    private static final String KEYS = "123456789*0#";
    private static final String[] LETTERS = new String[]{"", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ", "", "+", ""};

    public static void display(GuiGraphics g, PhoneScreen phone, PhoneSkin skin, String dialed, int cx, int top, int w, int ink) {
        if (!dialed.isEmpty()) {
            Font font = Ui.font();
            Component shown = Component.literal(Numbers.pretty(dialed));
            if (font.width(shown) * 2 <= w - 10) {
                Ui.big(g, shown, cx, top + 3, ink, 2);
            } else {
                Ui.center(g, shown, cx, top + 6, ink);
            }

            String digits = Numbers.clean(dialed);
            String who = PhoneClient.contactName(digits);
            if (who == null) {
                for (SyncPacket.Person p : PhoneClient.people) {
                    if (p.number().equals(digits)) {
                        who = p.name();
                    }
                }
            }

            if (who != null) {
                Ui.center(g, Component.literal(Ui.clip(who, w - 12)), cx, top + 20, skin.dim());
            } else if (Numbers.valid(digits)) {
                Component add = skin.tr("isaacphone.keypad.add");
                int aw = font.width(add);
                boolean hot = phone.hit(cx - aw / 2 - 3, top + 18, cx + aw / 2 + 3, top + 30, () -> phone.push(new EditContactPage(phone, digits, "", true)));
                Ui.center(g, add, cx, top + 20, hot ? skin.accentHot() : skin.accent());
            }
        }
    }

    @Override
    public void render(GuiGraphics g, PhoneScreen phone, PhoneSkin skin, Dialer.Dial dial, int x, int top, int w, int bottom) {
        int cx = x + w / 2;
        String dialed = dial.digits();
        display(g, phone, skin, dialed, cx, top, w, skin.text());
        int avail = bottom - top;
        int r = Math.max(6, Math.min(12, Math.min((avail - 45) / 10, (w - 36) / 7)));
        float gapX = r * 2 + 8;
        float gapY = r * 2 + 3;
        float gy = top + 32 + r;

        for (int i = 0; i < "123456789*0#".length(); i++) {
            float kx = cx + (i % 3 - 1) * gapX;
            float ky = gy + i / 3 * gapY;
            char c = "123456789*0#".charAt(i);
            boolean hot = phone.hit(Math.round(kx - r), Math.round(ky - r), Math.round(kx + r), Math.round(ky + r), () -> dial.press(c));
            Ui.circle(g, kx, ky, r, hot ? 872415231 : 452984831);
            int scale = r >= 10 ? 2 : 1;
            String letters = r >= 9 ? LETTERS[i] : "";
            float lift = letters.isEmpty() ? 0.0F : 2.2F;
            Ui.big(g, Component.literal(String.valueOf(c)), kx + (scale == 2 ? 1.0F : 0.5F), ky - 3.5F * scale - lift, skin.text(), scale);
            if (!letters.isEmpty()) {
                g.pose().pushMatrix();
                g.pose().translate((float)(kx), (float)(ky + 3.6F * scale - lift + 1.5F));
                g.pose().scale(0.5F, 0.5F);
                Font font = Ui.font();
                g.drawString(font, letters, -font.width(letters) / 2, 0, skin.dim(), false);
                g.pose().popMatrix();
            }
        }

        float by = gy + 4.0F * gapY;
        float br = r + 1;
        boolean can = !Numbers.clean(dialed).isEmpty();
        boolean hot = can && phone.hit(Math.round(cx - br), Math.round(by - br), Math.round(cx + br), Math.round(by + br), dial::call);
        skin.button(g, cx, by, br, PhoneSkin.Button.CALL, hot);
        if (!dialed.isEmpty()) {
            float bx = cx + gapX;
            boolean del = phone.hit(Math.round(bx - r), Math.round(by - r), Math.round(bx + r), Math.round(by + r), dial::erase);
            Glyphs.BKSP.center(g, bx, by, r * 0.8F, del ? skin.text() : skin.dim());
        }
    }
}
