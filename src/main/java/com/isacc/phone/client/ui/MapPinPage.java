package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.SavedPins;
import com.isacc.phone.client.skin.PhoneSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class MapPinPage extends Page {
    private final int px;
    private final int py;
    private final int pz;
    private final String dimension;
    private String name;
    private EditBox box;

    public MapPinPage(PhoneScreen phone, int px, int py, int pz, String dimension, String name) {
        super(phone);
        this.px = px;
        this.py = py;
        this.pz = pz;
        this.dimension = dimension;
        this.name = name.length() > 24 ? name.substring(0, 24) : name;
    }

    @Override
    protected void init() {
        this.box = this.phone.field(this.x + 13, this.y + 39, this.w - 26, this.name, 24);
        this.box.setResponder(s -> this.name = s);
        this.phone.focus(this.box);
    }

    private void save() {
        if (!this.name.isBlank()) {
            boolean ok = SavedPins.add(new SavedPins.Pin(this.name.trim(), this.px, this.py, this.pz, this.dimension));
            this.phone.focus(null);
            this.phone.notice(this.tr(ok ? "isaacphone.map.saved" : "isaacphone.map.full", new Object[0]));
            this.phone.back();
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            this.save();
            return true;
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.map.save_title", new Object[0]).getString(), true);
        boolean ok = !this.name.isBlank();
        boolean hot = ok && this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, this::save);
        skin.check(g, this.x + this.w - 13, this.y + 10, ok, hot);
        Ui.text(g, this.tr("isaacphone.map.pin_name", new Object[0]), this.x + 9, top + 3, skin.dim());
        skin.field(g, this.x + 7, top + 14, this.x + this.w - 7, top + 30, this.box.isFocused());
        skin.appIcon(g, this.x + this.w / 2.0F, top + 62, 26.0F, -7896616, Glyphs.STAR);
        Ui.center(g, Component.literal(this.px + ", " + this.py + ", " + this.pz), this.x + this.w / 2, top + 82, skin.dim());
        Ui.center(g, Component.literal(Ui.clip(PhoneClient.dimension(this.dimension), this.w - 16)), this.x + this.w / 2, top + 93, skin.faint());
    }
}
