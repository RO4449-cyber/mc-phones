package com.isacc.phone.client.ui;

import com.isacc.phone.client.AdminClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public class AdminNumberPage extends AdminBase {
    private final String key;
    private final int min;
    private final int max;
    private final int step;
    private int value;
    private EditBox box;

    public AdminNumberPage(PhoneScreen phone, String key) {
        super(phone);
        this.key = key;
        AdminPacket.Setting s = AdminClient.setting(key);
        this.min = s == null ? 0 : s.min();
        this.max = s == null ? 0 : s.max();
        this.value = s == null ? 0 : s.value();
        int span = this.max - this.min;
        this.step = span <= 60 ? 1 : (span <= 600 ? 5 : 50);
    }

    @Override
    protected void init() {
        this.box = this.phone.field(this.x + this.w / 2 - 20, this.y + 84, 40, String.valueOf(this.value), 6);
        this.box.setFilter(s -> s.chars().allMatch(Character::isDigit));
        this.box.setResponder(s -> {
            if (!s.isEmpty()) {
                this.value = Integer.parseInt(s);
            }
        });
    }

    private void nudge(int by) {
        this.value = Mth.clamp(this.value + by, this.min, this.max);
        this.box.setValue(String.valueOf(this.value));
    }

    private void save() {
        int clamped = Mth.clamp(this.value, this.min, this.max);
        AdminPacket.Setting s = AdminClient.setting(this.key);
        if (s != null) {
            AdminClient.settings
                .set(AdminClient.settings.indexOf(s), new AdminPacket.Setting(s.key(), s.group(), s.kind(), clamped, s.min(), s.max(), s.list()));
        }

        PhoneClient.act(ActionPacket.Op.ADMIN_SET, this.key, String.valueOf(clamped));
        this.phone.back();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        Component cancel = this.tr("isaacphone.edit.cancel", new Object[0]);
        boolean hotCancel = this.phone.hit(this.x, this.y, this.x + this.font.width(cancel) + 12, this.y + 20, this.phone::back);
        Ui.text(g, cancel, this.x + 7, this.y + 6, hotCancel ? skin.accentHot() : skin.accent());
        Component save = Ui.strong(this.tr("isaacphone.edit.save", new Object[0]));
        int saveW = this.font.width(save);
        boolean hotSave = this.phone.hit(this.x + this.w - saveW - 12, this.y, this.x + this.w, this.y + 20, this::save);
        Ui.right(g, save, this.x + this.w - 7, this.y + 6, hotSave ? skin.accentHot() : skin.accent());
        int cx = this.x + this.w / 2;
        Ui.center(g, Ui.bold(Ui.clip(this.label(this.key), this.w - 12)), cx, this.y + 28, skin.text());
        int ty = this.y + 42;
        String hint = this.hint(this.key);
        int pitch = Ui.line(hint);

        for (FormattedCharSequence line : this.font.split(Component.literal(hint), this.w - 16)) {
            g.drawString(this.font, line, cx - this.font.width(line) / 2, ty, skin.dim(), false);
            ty += pitch;
        }

        int row = this.y + 80;
        skin.field(g, cx - 24, row, cx + 24, row + 16, this.box.isFocused());
        this.round(g, cx - 42, row + 8, "-", () -> this.nudge(-this.step));
        this.round(g, cx + 42, row + 8, "+", () -> this.nudge(this.step));
        Ui.center(g, this.tr("isaacphone.admin.range", new Object[]{this.min, this.max}), cx, row + 24, skin.faint());
        if (this.value < this.min || this.value > this.max) {
            Ui.center(g, this.tr("isaacphone.admin.clamped", new Object[]{Mth.clamp(this.value, this.min, this.max)}), cx, row + 35, skin.warning());
        }
    }

    private void round(GuiGraphics g, int cx, int cy, String sign, Runnable run) {
        boolean hot = this.phone.hit(cx - 10, cy - 10, cx + 10, cy + 10, run);
        this.skin().chip(g, cx - 9, cy - 8, cx + 9, cy + 8, false, hot);
        Ui.center(g, Ui.bold(sign), cx + 1, cy - 4, this.skin().text());
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            this.save();
            return true;
        } else if (key == 265) {
            this.nudge(this.step);
            return true;
        } else if (key == 264) {
            this.nudge(-this.step);
            return true;
        } else {
            return false;
        }
    }
}
