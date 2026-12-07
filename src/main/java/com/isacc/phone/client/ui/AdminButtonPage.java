package com.isacc.phone.client.ui;

import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.AppsPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

public class AdminButtonPage extends AdminBase {
    private final AdminAppPage app;
    private final int index;
    private String label = "";
    private String value = "";
    private int kind = 0;
    private EditBox labelBox;
    private EditBox valueBox;

    public AdminButtonPage(PhoneScreen phone, AdminAppPage app, int index) {
        super(phone);
        this.app = app;
        this.index = index;
        if (index >= 0 && index < app.buttons.size()) {
            AppsPacket.Button b = app.buttons.get(index);
            this.label = b.label();
            this.value = b.value();
            this.kind = b.kind();
        }
    }

    @Override
    protected void init() {
        this.labelBox = this.phone.field(this.x + 13, this.y + 39, this.w - 26, this.label, 24);
        this.labelBox.setResponder(s -> this.label = s);
        this.valueBox = this.phone.field(this.x + 13, this.y + 92, this.w - 26, this.value, 256);
        this.valueBox.setResponder(s -> this.value = s);
        if (this.index < 0) {
            this.phone.focus(this.labelBox);
        }
    }

    private boolean ready() {
        return !this.label.isBlank() && !this.value.isBlank();
    }

    private void save() {
        if (this.ready()) {
            this.app.put(this.index, new AppsPacket.Button(this.label.trim(), this.kind, this.value.trim()));
            this.phone.focus(null);
            this.phone.back();
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr(this.index < 0 ? "isaacphone.admin.app_add_button" : "isaacphone.admin.app_button", new Object[0]).getString(), true);
        boolean ok = this.ready();
        boolean hot = ok && this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, this::save);
        skin.check(g, this.x + this.w - 13, this.y + 10, ok, hot);
        Ui.text(g, this.tr("isaacphone.admin.app_label", new Object[0]), this.x + 9, top + 3, skin.dim());
        skin.field(g, this.x + 7, top + 14, this.x + this.w - 7, top + 30, this.labelBox.isFocused());
        int sy = top + 35;
        float cell = (this.w - 12 - 4) / 3.0F;

        for (int i = 0; i < 3; i++) {
            int a = Math.round(this.x + 6 + i * (cell + 2.0F));
            int b = Math.round(a + cell);
            int pick = i;
            boolean on = this.phone.hit(a, sy, b, sy + 14, () -> this.kind = pick);
            skin.segment(g, a, sy, b, sy + 14, AdminAppPage.kind(i), this.kind == i, on);
        }

        skin.field(g, this.x + 7, top + 67, this.x + this.w - 7, top + 83, this.valueBox.isFocused());
        Ui.text(g, this.tr(this.kind == 2 ? "isaacphone.admin.app_url" : "isaacphone.admin.app_command", new Object[0]), this.x + 9, top + 56, skin.dim());
        int yy = top + 89;
        yy = this.paragraph(g, this.tr("isaacphone.admin.app_kind_hint." + AdminAppPage.KINDS[this.kind], new Object[0]).getString(), 6, yy, skin.faint()) + 8;
        if (this.index >= 0) {
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
            boolean kill = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> {
                this.app.drop(this.index);
                this.phone.back();
            });
            if (kill) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Ui.text(g, Ui.clip(this.tr("isaacphone.admin.app_button_delete", new Object[0]).getString(), this.w - 26), this.x + 13, yy + 6, skin.negative());
        }
    }
}
