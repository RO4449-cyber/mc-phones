package com.isacc.phone.client.ui;

import net.minecraft.client.gui.components.MultiLineEditBox;

import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class AnnouncePage extends Page {
    private EditBox fromBox;
    private MultiLineEditBox editor;
    private String from = (String)ClientConfig.ANNOUNCE_FROM.get();
    private String text = "";

    public AnnouncePage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void init() {
        this.fromBox = this.phone.field(this.x + 13, this.y + 45, this.w - 26, this.from, 24);
        this.fromBox.setResponder(s -> this.from = s);
        this.editor = this.phone
            .widget(BirdEditor.create(this.font, this.x + 8, this.y + 79, this.w - 16, 56, this.tr("isaacphone.announce.hint", new Object[0])));
        this.editor.setCharacterLimit(200);
        this.editor.setValue(this.text);
        this.editor.setValueListener(s -> this.text = s);
        this.phone.focus(this.editor);
    }

    public void write(String sender, String message) {
        this.from = sender;
        this.text = message;
        if (this.fromBox != null) {
            this.fromBox.setValue(sender);
        }

        if (this.editor != null) {
            this.editor.setValue(message);
        }
    }

    private void send() {
        if (!this.text.isBlank()) {
            ClientConfig.ANNOUNCE_FROM.set(this.from.trim());
            ClientConfig.SPEC.save();
            PhoneClient.act(ActionPacket.Op.ADMIN_ANNOUNCE, this.from.trim(), this.text.trim());
            this.phone.back();
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        boolean back = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
        skin.back(g, this.x + 7, this.y + 5, back);
        Component send = Ui.strong(this.tr("isaacphone.announce.send", new Object[0]));
        int sw = this.font.width(send);
        boolean ok = !this.text.isBlank();
        boolean hot = ok && this.phone.hit(this.x + this.w - sw - 12, this.y, this.x + this.w, this.y + 20, this::send);
        Ui.right(g, send, this.x + this.w - 7, this.y + 6, !ok ? skin.faint() : (hot ? skin.accentHot() : skin.accent()));
        Component head = Ui.bold(this.tr("isaacphone.admin.announce", new Object[0]).getString());
        if (this.font.width(head) <= this.w - 2 * (sw + 14)) {
            skin.title(g, head, this.x + this.w / 2, this.y + 6);
        }

        Ui.text(g, this.tr("isaacphone.announce.from", new Object[0]), this.x + 9, this.y + 29, skin.dim());
        skin.field(g, this.x + 7, this.y + 40, this.x + this.w - 7, this.y + 56, this.fromBox.isFocused());
        if (this.from.isEmpty()) {
            Ui.text(g, Ui.clip(this.tr("isaacphone.news.title", new Object[0]).getString(), this.w - 30), this.x + 14, this.y + 45, skin.faint());
        }

        Ui.text(g, this.tr("isaacphone.announce.message", new Object[0]), this.x + 9, this.y + 63, skin.dim());
        skin.field(g, this.x + 6, this.y + 74, this.x + this.w - 6, this.y + 137, this.editor.isFocused());
        int ty = this.y + 151;
        Component note = this.tr("isaacphone.announce.note", new Object[0]);
        int pitch = Ui.line(note);

        for (FormattedCharSequence line : this.font.split(note, this.w - 16)) {
            g.drawString(this.font, line, this.x + 9, ty, skin.faint(), false);
            ty += pitch;
        }
    }
}
