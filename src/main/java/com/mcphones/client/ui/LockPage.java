package com.mcphones.client.ui;

import com.mcphones.client.Camera;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** iPhone-style lock screen: padlock, date, big clock, torch and camera shortcuts. Click to unlock. */
public class LockPage extends Page {
    private static boolean torch;
    private double lift;

    public LockPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected boolean dark() {
        return true;
    }

    @Override
    protected void paint(GuiGraphics g, int x0, int y0, int w0, int h0) {
        this.skin().wallpaper(g, x0, y0, w0, h0, Util.getMillis());
        // Darken the top a little so the clock reads on bright wallpapers.
        g.fillGradient(x0, y0, x0 + w0, y0 + h0 / 2, 0x55000000, 0);
    }

    private void unlock() {
        this.phone.replace(new HomePage(this.phone));
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        int cx = this.x + this.w / 2;
        int top = this.y - (int)Math.round(this.lift);

        // Anything that isn't a shortcut unlocks.
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h, this::unlock);

        Glyphs.LOCK.center(g, cx, top + 6, 8.0F, 0xFFFFFFFF);

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Ui.locale()));
        fitText(g, Component.literal(date), cx, top + 16, this.w - 12, 0xF2FFFFFF);

        String time = Ui.clock(System.currentTimeMillis());
        float height = Mth.clamp(this.w * 0.26F, 18.0F, 34.0F);
        Ui.numerals(g, time, cx, top + 27, height, 0xFFFFFFFF);

        // Torch and camera in the bottom corners.
        int by = this.y + this.h - 16;
        this.shortcut(g, this.x + 20, by, Glyphs.TORCH, torch, () -> torch = !torch);
        this.shortcut(g, this.x + this.w - 20, by, Glyphs.CAMERA, false, () -> Camera.open(this.phone, null));

        fitText(g, this.tr("mcphones.lock.hint"), cx, by - 3, this.w - 70, 0x99FFFFFF);
    }

    private void shortcut(GuiGraphics g, float cx, float cy, Glyph glyph, boolean on, Runnable run) {
        boolean hot = this.phone.hit(Math.round(cx - 11), Math.round(cy - 11), Math.round(cx + 11), Math.round(cy + 11), run);
        Ui.circle(g, cx, cy, 11.0F, on ? 0xF2FFFFFF : (hot ? 0x80303030 : 0x66202020));
        glyph.center(g, cx, cy, 9.0F, on ? 0xFF1C1C1E : 0xFFFFFFFF);
    }

    private static void fitText(GuiGraphics g, Component text, float cx, float top, int room, int color) {
        com.mcphones.client.skin.PhoneSkin.fit(g, text, cx, top, room, color, false);
    }

    @Override
    protected boolean dragged(double mx, double my, double dx, double dy) {
        this.lift = Math.max(0.0, this.lift - dy);
        if (this.lift > 25.0) {
            this.lift = 0.0;
            this.unlock();
        }
        return true;
    }

    @Override
    protected void released() {
        this.lift = 0.0;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 257) {
            this.unlock();
            return true;
        }
        return false;
    }
}
