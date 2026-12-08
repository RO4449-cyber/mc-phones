package com.mcphones.client.ui;

import com.mcphones.client.Camera;
import com.mcphones.client.ClientConfig;
import com.mcphones.client.PhoneClient;
import com.mcphones.client.Tones;
import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.net.ActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

/**
 * Control Center: pulled down over any screen from the top-right of the status bar.
 * Quick toggles for the phone's existing settings plus shortcuts to common apps.
 */
final class ControlCenter {
    private static final long OPEN_MS = 220L;
    private static final long CLOSE_MS = 160L;
    private final PhoneScreen phone;
    private long openedAt;
    private long closingAt;
    private boolean open;

    ControlCenter(PhoneScreen phone) {
        this.phone = phone;
    }

    boolean visible() {
        return this.open;
    }

    /** True while it should swallow input (open, or still animating closed). */
    boolean blocking() {
        return this.open && this.closingAt == 0L;
    }

    void show() {
        if (!this.open || this.closingAt != 0L) {
            this.open = true;
            this.closingAt = 0L;
            this.openedAt = Util.getMillis();
        }
    }

    void hide() {
        if (this.open && this.closingAt == 0L) {
            this.closingAt = Util.getMillis();
        }
    }

    void render(GuiGraphics g, int sx, int sy, int sw, int sh, long now) {
        if (!this.open) {
            return;
        }

        float shown;
        if (this.closingAt != 0L) {
            float t = Mth.clamp((float)(now - this.closingAt) / CLOSE_MS, 0.0F, 1.0F);
            if (t >= 1.0F) {
                this.open = false;
                this.closingAt = 0L;
                return;
            }

            shown = 1.0F - t * t;
        } else {
            float t = Mth.clamp((float)(now - this.openedAt) / OPEN_MS, 0.0F, 1.0F);
            float u = 1.0F - t;
            shown = 1.0F - u * u * u;
        }

        PhoneSkin skin = this.phone.skin();
        // Dim everything behind; any click outside a tile closes the panel.
        g.fill(sx, sy, sx + sw, sy + sh, Ui.alpha(0xD9000000, shown));
        this.phone.hit(sx, sy, sx + sw, sy + sh, this::hide);
        int drop = Math.round((1.0F - shown) * -40.0F);
        g.pose().pushMatrix();
        g.pose().translate(0.0F, (float)drop);
        int pad = 8;
        int gap = 6;
        int x0 = sx + pad;
        int x1 = sx + sw - pad;
        int unit = (x1 - x0 - gap * 3) / 4;
        int top = sy + 20;
        int big = unit * 2 + gap;

        // Connectivity-style block: four round toggles.
        skin.controlTile(g, x0, top, x0 + big, top + big, 14.0F, false, false);
        float r = unit * 0.34F;
        float[][] at = {{x0 + big * 0.28F, top + big * 0.3F}, {x0 + big * 0.72F, top + big * 0.3F}, {x0 + big * 0.28F, top + big * 0.72F}, {x0 + big * 0.72F, top + big * 0.72F}};
        this.round(g, at[0], r, Glyphs.BELL_OFF, 0xFFFF453A, ClientConfig.SILENT.get(), "mcphones.cc.silent", () -> flip(ClientConfig.SILENT));
        this.round(g, at[1], r, Glyphs.MOON, 0xFFBF5AF2, ClientConfig.FOCUS.get(), "mcphones.cc.focus", () -> flip(ClientConfig.FOCUS));
        this.round(g, at[2], r, Glyphs.CHAT, 0xFF0A84FF, ClientConfig.POPUPS.get(), "mcphones.cc.banners", () -> flip(ClientConfig.POPUPS));
        this.round(g, at[3], r, Glyphs.HIDE, 0xFF30D158, PhoneClient.hidden, "mcphones.cc.hidden", () -> {
            PhoneClient.hidden = !PhoneClient.hidden;
            PhoneClient.act(PhoneClient.hidden ? ActionPacket.Op.HIDE_ON : ActionPacket.Op.HIDE_OFF);
        });

        // World block: in-game day, time and where you are. Opens Weather.
        int wx = x0 + big + gap;
        boolean worldHot = this.phone.hit(wx, top, x1, top + big, () -> this.open(new WeatherPage(this.phone)));
        skin.controlTile(g, wx, top, x1, top + big, 14.0F, false, worldHot);
        this.world(g, wx, top, x1, top + big);

        // Ringtone tile spans two columns; tapping cycles and previews the tone.
        int row = top + big + gap;
        int tone = ClientConfig.RINGTONE.get();
        boolean toneHot = this.phone.hit(x0, row, x0 + big, row + unit, () -> {
            int next = (ClientConfig.RINGTONE.get() + 1) % 3;
            ClientConfig.RINGTONE.set(next);
            ClientConfig.SPEC.save();
            Tones.ringtone(next);
        });
        skin.controlTile(g, x0, row, x0 + big, row + unit, 14.0F, false, toneHot);
        Glyphs.BELL.center(g, x0 + 12, row + unit / 2.0F, 9.0F, 0xFFFFFFFF);
        Ui.text(g, Ui.bold(Ui.clip(skin.tr("mcphones.cc.ringtone").getString(), big - 26)), x0 + 22, row + unit / 2 - 8, 0xFFFFFFFF);
        Ui.text(g, Ui.clip(skin.tr(skin.sounds().ringtoneKey(tone)).getString(), big - 26), x0 + 22, row + unit / 2 + 1, 0xB3FFFFFF);

        // Two app shortcuts next to it.
        this.square(g, x0 + big + gap, row, unit, Glyphs.CAMERA, () -> this.launch(phone -> Camera.open(phone, null)));
        this.square(g, x0 + big + gap * 2 + unit, row, unit, Glyphs.ALARM, () -> this.open(new ClockPage(this.phone)));

        // Bottom row: four square shortcuts.
        row += unit + gap;
        this.square(g, x0, row, unit, Glyphs.PHOTO, () -> this.open(new PhotosPage(this.phone)));
        this.square(g, x0 + (unit + gap), row, unit, Glyphs.MAP, () -> this.open(new MapPage(this.phone)));
        this.square(g, x0 + (unit + gap) * 2, row, unit, Glyphs.SPARKLE, () -> this.open(new WallpaperPage(this.phone)));
        this.square(g, x0 + (unit + gap) * 3, row, unit, Glyphs.GEAR, () -> this.open(new SettingsPage(this.phone)));

        int hint = row + unit + 10;
        if (hint + 9 < sy + sh - 14) {
            PhoneSkin.fit(g, skin.tr("mcphones.cc.hint"), sx + sw / 2.0F, hint, sw - 16, 0x80FFFFFF, false);
        }

        g.pose().popMatrix();
        // Grabber at the bottom, like the system sheet handle.
        Ui.round(g, sx + sw / 2.0F - 14, sy + sh - 16 + drop, sx + sw / 2.0F + 14, sy + sh - 14.5F + drop, 0.75F, Ui.alpha(0x99FFFFFF, shown));
    }

    private void round(GuiGraphics g, float[] at, float r, Glyph glyph, int color, boolean on, String key, Runnable action) {
        boolean hot = this.phone.hit(Math.round(at[0] - r), Math.round(at[1] - r), Math.round(at[0] + r), Math.round(at[1] + r), action);
        this.phone.skin().controlToggle(g, at[0], at[1], r, glyph, color, on, hot);
    }

    private void square(GuiGraphics g, int x, int y, int size, Glyph glyph, Runnable action) {
        boolean hot = this.phone.hit(x, y, x + size, y + size, action);
        this.phone.skin().controlTile(g, x, y, x + size, y + size, Math.min(12.0F, size * 0.3F), false, hot);
        glyph.center(g, x + size / 2.0F, y + size / 2.0F, size * 0.42F, 0xFFFFFFFF);
    }

    private void world(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        PhoneSkin skin = this.phone.skin();
        int room = x1 - x0 - 14;
        if (level == null || mc.player == null) {
            Glyphs.GLOBE.center(g, (x0 + x1) / 2.0F, (y0 + y1) / 2.0F, 16.0F, 0xFFFFFFFF);
            return;
        }

        long time = level.getDayTime();
        int ticks = (int)(time % 24000L);
        boolean night = ticks >= 12300 && ticks <= 23500;
        Glyph icon = level.dimension() == Level.NETHER ? Glyphs.FLAME
            : level.dimension() == Level.END ? Glyphs.STAR
            : level.isThundering() ? Glyphs.STORM
            : level.isRaining() ? Glyphs.RAIN
            : night ? Glyphs.MOON : Glyphs.SUN;
        int tint = icon == Glyphs.SUN ? 0xFFFFD60A : icon == Glyphs.FLAME ? 0xFFFF9F0A : 0xFFFFFFFF;
        icon.center(g, x0 + 13, y0 + 13, 11.0F, tint);
        String clock = String.format("%02d:%02d", (ticks / 1000 + 6) % 24, ticks % 1000 * 60 / 1000);
        Ui.numerals(g, clock, (x0 + x1) / 2.0F, y0 + 24, 15.0F, 0xFFFFFFFF);
        Component day = Ui.bold(skin.tr("mcphones.home.day", time / 24000L + 1L).getString());
        Ui.text(g, Ui.clip(day.getString(), room), x0 + 7, y1 - 21, 0xFFFFFFFF);
        String dim = PhoneClient.dimension(level.dimension().identifier().toString());
        Ui.text(g, Ui.clip(dim, room), x0 + 7, y1 - 11, 0xB3FFFFFF);
    }

    private static void flip(com.mcphones.SimpleConfig.BooleanValue value) {
        value.set(!value.get());
        ClientConfig.SPEC.save();
    }

    private void open(Page page) {
        this.hide();
        this.phone.push(page);
    }

    private void launch(java.util.function.Consumer<PhoneScreen> action) {
        this.hide();
        action.accept(this.phone);
    }
}
