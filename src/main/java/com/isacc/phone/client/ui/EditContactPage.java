package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.net.ActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class EditContactPage extends Page {
    private final String original;
    private final boolean fresh;
    private String name;
    private String number;
    private EditBox nameBox;
    private EditBox numberBox;

    public EditContactPage(PhoneScreen phone, String number, String name, boolean fresh) {
        super(phone);
        this.original = number;
        this.number = Numbers.pretty(number);
        this.name = name;
        this.fresh = fresh;
    }

    @Override
    protected void init() {
        this.nameBox = this.phone.field(this.x + 13, this.y + 45, this.w - 26, this.name, 32);
        this.nameBox.setResponder(s -> this.name = s);
        this.numberBox = this.phone.field(this.x + 13, this.y + 81, this.w - 26, this.number, 13);
        this.numberBox.setFilter(s -> s.chars().allMatch(c -> c >= 48 && c <= 57 || c == 45 || c == 32));
        this.numberBox.setResponder(s -> this.number = s);
        this.phone.focus(this.original.isEmpty() ? this.numberBox : this.nameBox);
    }

    private boolean valid() {
        return Numbers.valid(Numbers.clean(this.number));
    }

    private void save() {
        if (this.valid()) {
            String digits = Numbers.clean(this.number);
            if (!this.fresh && !this.original.isEmpty() && !this.original.equals(digits)) {
                PhoneClient.act(ActionPacket.Op.DELETE, this.original);
            }

            PhoneClient.act(ActionPacket.Op.SAVE, digits, this.name.trim());
            this.phone.back();
            if (this.phone.page() instanceof ContactPage page && !page.number.equals(digits) && page.number.equals(this.original)) {
                this.phone.swap(new ContactPage(this.phone, digits));
            }

            this.phone.notice(this.tr("isaacphone.notice.saved", new Object[0]));
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        Component cancel = this.tr("isaacphone.edit.cancel", new Object[0]);
        boolean hotCancel = this.phone.hit(this.x, this.y, this.x + this.font.width(cancel) + 12, this.y + 20, this.phone::back);
        Ui.text(g, cancel, this.x + 7, this.y + 6, hotCancel ? this.skin().accentHot() : this.skin().accent());
        Component save = Ui.strong(this.tr("isaacphone.edit.save", new Object[0]));
        int saveW = this.font.width(save);
        boolean ok = this.valid();
        boolean hotSave = ok && this.phone.hit(this.x + this.w - saveW - 12, this.y, this.x + this.w, this.y + 20, this::save);
        Ui.right(g, save, this.x + this.w - 7, this.y + 6, !ok ? this.skin().faint() : (hotSave ? this.skin().accentHot() : this.skin().accent()));
        int room = this.w - this.font.width(cancel) - saveW - 30;
        String title = this.tr(this.fresh ? "isaacphone.edit.new" : "isaacphone.edit.title", new Object[0]).getString();
        if (this.font.width(title) <= room) {
            this.skin().title(g, Ui.bold(title), this.x + this.w / 2, this.y + 6);
        }

        this.box(g, "isaacphone.edit.name", this.y + 29, this.nameBox, this.name.isEmpty() ? Numbers.pretty(Numbers.clean(this.number)) : "");
        this.box(g, "isaacphone.edit.number", this.y + 65, this.numberBox, "");
    }

    private void box(GuiGraphics g, String label, int top, EditBox box, String hint) {
        Ui.text(g, this.tr(label, new Object[0]), this.x + 9, top, this.skin().dim());
        this.skin().field(g, this.x + 7, top + 11, this.x + this.w - 7, top + 27, box.isFocused());
        if (box.getValue().isEmpty() && !hint.isEmpty()) {
            Ui.text(g, Ui.clip(hint, this.w - 30), this.x + 14, top + 16, this.skin().faint());
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            this.save();
            return true;
        } else if (key == 258) {
            this.phone.focus(this.nameBox.isFocused() ? this.numberBox : this.nameBox);
            return true;
        } else {
            return false;
        }
    }
}
