package com.mcphones.client.ui;

import com.mcphones.client.skin.PhoneSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

public abstract class Page {
    protected final PhoneScreen phone;
    protected Font font = Ui.font();
    protected int x;
    protected int y;
    protected int w;
    protected int h;

    protected Page(PhoneScreen phone) {
        this.phone = phone;
    }

    protected PhoneSkin skin() {
        return this.phone.skin();
    }

    protected MutableComponent tr(String key, Object... args) {
        return this.phone.skin().tr(key, args);
    }

    void layout(int x, int y, int w, int h) {
        this.font = Ui.font();
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    protected void init() {
    }

    protected void shown() {
    }

    protected void hidden() {
    }

    protected void tick() {
    }

    protected boolean dark() {
        return false;
    }

    /** Pages that use WASD themselves (games) stop you walking while they're open. */
    protected boolean usesMoveKeys() {
        return false;
    }

    protected abstract void render(GuiGraphics var1, int var2, int var3, float var4);

    protected boolean scrolled(double mx, double my, double delta) {
        return false;
    }

    protected boolean dragged(double mx, double my, double dx, double dy) {
        return false;
    }

    protected void released() {
    }

    protected boolean key(int key, int scan, int mods) {
        return false;
    }

    protected boolean typed(char c) {
        return false;
    }

    protected void paint(GuiGraphics g, int x0, int y0, int w0, int h0) {
        this.skin().appBackground(g, x0, y0, w0, h0);
    }

    protected int header(GuiGraphics g, String title, boolean back) {
        if (back) {
            boolean hot = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
            this.skin().back(g, this.x + 7, this.y + 5, hot);
        }

        if (this.skin().dashboard()) {
            int left = back ? this.x + 21 : this.x + 9;
            this.skin().heading(g, this.fitted(title, Math.round((this.x + this.w - 26 - left) / 1.15F)), left, this.y + 5);
            return this.y + 20;
        } else {
            this.skin().title(g, this.fitted(title, this.w - 50), this.x + this.w / 2, this.y + 6);
            return this.y + 20;
        }
    }

    protected Component fitted(String text, int room) {
        Component bold = Ui.bold(text);
        return (Component)(this.font.width(bold) <= room ? bold : Component.literal(Ui.clip(text, room)));
    }

    protected void action(GuiGraphics g, Glyph glyph, float size, Runnable run) {
        boolean hot = this.phone.hit(this.x + this.w - 24, this.y, this.x + this.w, this.y + 20, run);
        this.skin().icon(g, glyph, this.x + this.w - 12, this.y + 10, size, hot);
    }

    protected void empty(GuiGraphics g, Glyph glyph, String key, int top, int bottom) {
        int cy = (top + bottom) / 2;
        this.skin().empty(g, glyph, this.x + this.w / 2.0F, cy - 10);
        Ui.center(g, this.tr(key), this.x + this.w / 2, cy + 6, this.skin().dim());
    }

    protected void fit(GuiGraphics g, Component text, float cx, float top, int maxWidth, int color, boolean shadow) {
        PhoneSkin.fit(g, text, cx, top, maxWidth, color, shadow);
    }

    protected static final class Scroll {
        private float pos;
        private float target;
        int content;
        int view;

        void wheel(double delta) {
            this.target = Mth.clamp(this.target - (float)delta * 24.0F, 0.0F, this.max());
        }

        int max() {
            return Math.max(0, this.content - this.view);
        }

        void top() {
            this.target = 0.0F;
        }

        int at() {
            this.target = Mth.clamp(this.target, 0.0F, this.max());
            this.pos = this.pos + (this.target - this.pos) * 0.35F;
            if (Math.abs(this.target - this.pos) < 0.5F) {
                this.pos = this.target;
            }

            return Math.round(this.pos);
        }

        void bar(GuiGraphics g, PhoneSkin skin, int x, int top, int height) {
            if (this.content > this.view && this.max() != 0) {
                int bh = Math.max(12, Math.round((float)(height * this.view) / this.content));
                int by = top + Math.round((height - bh) * (this.pos / this.max()));
                skin.scrollbar(g, x, by, by + bh);
            }
        }
    }
}
