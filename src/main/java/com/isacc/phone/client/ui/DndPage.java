package com.isacc.phone.client.ui;

import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import com.isacc.phone.SimpleConfig.BooleanValue;
import com.isacc.phone.SimpleConfig.IntValue;

public class DndPage extends Page {
    private static final int ROW = 20;
    private static final int STEP = 30;

    public DndPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.dnd.title", new Object[0]).getString(), true);
        int yy = top + 4;
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 60, 9.0F, false);
        this.toggle(g, yy, "isaacphone.dnd.scheduled", ClientConfig.DND, true);
        yy += 20;
        this.time(g, yy, "isaacphone.dnd.from", ClientConfig.DND_FROM, true);
        yy += 20;
        this.time(g, yy, "isaacphone.dnd.to", ClientConfig.DND_TO, false);
        yy += 27;
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
        this.toggle(g, yy, "isaacphone.dnd.favorites", ClientConfig.DND_FAVORITES, false);
        yy += 27;
        Component note = this.tr("isaacphone.dnd.note", new Object[0]);
        int pitch = Math.max(10, Ui.line(note));

        for (FormattedCharSequence line : this.font.split(note, this.w - 20)) {
            g.drawString(this.font, line, this.x + 10, yy, skin.faint(), false);
            yy += pitch;
        }

        if (PhoneClient.dnd()) {
            yy += 4;
            Glyphs.MOON.center(g, this.x + 14, yy + 3.5F, 7.0F, skin.accent());
            Ui.text(g, this.tr("isaacphone.dnd.active", new Object[0]), this.x + 22, yy, skin.accent());
        }
    }

    private void toggle(GuiGraphics g, int ry, String key, BooleanValue value, boolean line) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, () -> {
            value.set(!(Boolean)value.get());
            ClientConfig.SPEC.save();
        });
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        Ui.text(g, Ui.clip(this.tr(key, new Object[0]).getString(), this.w - 44), this.x + 13, ry + 6, skin.text());
        skin.toggle(g, this.x + this.w - 28, ry + 4, (Boolean)value.get());
        if (line) {
            skin.panelSeparator(g, this.x + 13, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    private void time(GuiGraphics g, int ry, String key, IntValue value, boolean line) {
        PhoneSkin skin = this.skin();
        boolean on = (Boolean)ClientConfig.DND.get();
        int minutes = (Integer)value.get();
        Component shown = Component.literal(String.format("%02d:%02d", minutes / 60, minutes % 60));
        int tw = this.font.width(shown);
        int right = this.x + this.w - 12;
        int left = right - tw - 22;
        boolean less = this.phone.hit(left - 4, ry, left + 8, ry + 20, () -> step(value, -30));
        boolean more = this.phone.hit(right - 8, ry, right + 5, ry + 20, () -> step(value, 30));
        Ui.text(g, Ui.clip(this.tr(key, new Object[0]).getString(), left - this.x - 20), this.x + 13, ry + 6, on ? skin.text() : skin.dim());
        Glyphs.BACK.center(g, left + 2, ry + 10.0F, 7.0F, less ? skin.accentHot() : skin.accent());
        Ui.right(g, shown, right - 9, ry + 6, on ? skin.text() : skin.dim());
        Glyphs.NEXT.center(g, right - 1, ry + 10.0F, 7.0F, more ? skin.accentHot() : skin.accent());
        if (line) {
            skin.panelSeparator(g, this.x + 13, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    private static void step(IntValue value, int delta) {
        value.set(Math.floorMod((Integer)value.get() + delta, 1440));
        ClientConfig.SPEC.save();
    }
}
