package com.isacc.phone.client.ui;

import com.isacc.phone.client.Ink;
import com.isacc.phone.client.PhoneFont;
import com.isacc.phone.client.PhoneLang;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.Thai;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public final class Ui {
    public static final int BG = -16777216;
    public static final int PANEL = -14935010;
    public static final int PANEL_HI = -13882322;
    public static final int TEXT = -1;
    public static final int DIM = -7434605;
    public static final int BLUE = -16087809;
    public static final int GREEN = -13577896;
    public static final int RED = -47814;
    public static final int ORANGE = -24822;
    private static final int[] AVATARS = new int[]{-10593050, -4236558, -51361, -1535698, -13455898, -13586233, -7435048, -5468568};
    private static final Map<UUID, Identifier> SKINS = new HashMap<>();
    private static final float[] FACE = new float[]{0.125F, 0.125F, 0.25F, 0.25F};
    private static final float[] HAT = new float[]{0.625F, 0.125F, 0.75F, 0.25F};
    private static final Glyph[] DIGITS = new Glyph[]{
        Glyphs.D0, Glyphs.D1, Glyphs.D2, Glyphs.D3, Glyphs.D4, Glyphs.D5, Glyphs.D6, Glyphs.D7, Glyphs.D8, Glyphs.D9
    };

    public static int scale() {
        return (int)Math.max(1L, Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
    }

    private static int inset(int r, int row) {
        double dy = r - row - 0.5;
        return (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
    }

    public static void round(GuiGraphics g, float x0, float y0, float x1, float y1, float r, int color) {
        int k = scale();
        int ax = Math.round(x0 * k);
        int ay = Math.round(y0 * k);
        int bx = Math.round(x1 * k);
        int by = Math.round(y1 * k);
        if (bx > ax && by > ay) {
            int rr = Math.min(Math.round(r * k), Math.min((bx - ax) / 2, (by - ay) / 2));
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);
            if (by - rr > ay + rr) {
                g.fill(ax, ay + rr, bx, by - rr, color);
            }

            for (int i = 0; i < rr; i++) {
                int in = inset(rr, i);
                g.fill(ax + in, ay + i, bx - in, ay + i + 1, color);
                g.fill(ax + in, by - i - 1, bx - in, by - i, color);
            }
            g.pose().popMatrix();
        }
    }

    public static void roundGradient(GuiGraphics g, float x0, float y0, float x1, float y1, float r, int top, int bottom) {
        int k = scale();
        int ax = Math.round(x0 * k);
        int ay = Math.round(y0 * k);
        int bx = Math.round(x1 * k);
        int by = Math.round(y1 * k);
        int h = by - ay;
        if (bx > ax && h > 0) {
            int rr = Math.min(Math.round(r * k), Math.min((bx - ax) / 2, h / 2));
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);
            for (int row = 0; row < h; row++) {
                int in = row < rr ? inset(rr, row) : (row >= h - rr ? inset(rr, h - 1 - row) : 0);
                g.fill(ax + in, ay + row, bx - in, ay + row + 1, mix(top, bottom, (row + 0.5F) / h));
            }
            g.pose().popMatrix();
        }
    }

    public static void corners(GuiGraphics g, float x0, float y0, float x1, float y1, float r, int color) {
        int k = scale();
        int ax = Math.round(x0 * k);
        int ay = Math.round(y0 * k);
        int bx = Math.round(x1 * k);
        int by = Math.round(y1 * k);
        int rr = Math.min(Math.round(r * k), Math.min((bx - ax) / 2, (by - ay) / 2));
        g.pose().pushMatrix();
        g.pose().scale(1.0F / k, 1.0F / k);
        for (int i = 0; i < rr; i++) {
            int in = inset(rr, i);
            if (in > 0) {
                g.fill(ax, ay + i, ax + in, ay + i + 1, color);
                g.fill(bx - in, ay + i, bx, ay + i + 1, color);
                g.fill(ax, by - i - 1, ax + in, by - i, color);
                g.fill(bx - in, by - i - 1, bx, by - i, color);
            }
        }
        g.pose().popMatrix();
    }

    public static void circle(GuiGraphics g, float cx, float cy, float r, int color) {
        round(g, cx - r, cy - r, cx + r, cy + r, r, color);
    }

    public static void ring(GuiGraphics g, float cx, float cy, float outer, float inner, int color) {
        int k = scale();
        float ox = cx * k;
        float oy = cy * k;
        float ro = outer * k;
        float ri = inner * k;
        int top = Math.round(oy - ro);
        int bottom = Math.round(oy + ro);
        g.pose().pushMatrix();
        g.pose().scale(1.0F / k, 1.0F / k);
        for (int row = top; row < bottom; row++) {
            float dy = row + 0.5F - oy;
            float wo = (float)Math.sqrt(Math.max(0.0F, ro * ro - dy * dy));
            float wi = Math.abs(dy) < ri ? (float)Math.sqrt(ri * ri - dy * dy) : 0.0F;
            int l0 = Math.round(ox - wo);
            int r0 = Math.round(ox + wo);
            if (wi <= 0.0F) {
                g.fill(l0, row, r0, row + 1, color);
            } else {
                g.fill(l0, row, Math.round(ox - wi), row + 1, color);
                g.fill(Math.round(ox + wi), row, r0, row + 1, color);
            }
        }
        g.pose().popMatrix();
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int out = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            int ca = a >>> shift & 0xFF;
            int cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * t) << shift;
        }

        return out;
    }

    public static int alpha(int color, float a) {
        int base = color >>> 24 & 0xFF;
        return Math.round(base * Math.max(0.0F, Math.min(1.0F, a))) << 24 | color & 16777215;
    }

    public static Font font() {
        return PhoneFont.get();
    }

    public static int line(String text) {
        return PhoneFont.active() && Thai.has(text) ? 11 : 9;
    }

    public static int line(Component text) {
        return line(text.getString());
    }

    public static int paragraph(GuiGraphics g, Component text, int x, int y, int room, int color) {
        Font font = font();
        int pitch = line(text);

        for (FormattedCharSequence part : font.split(text, room)) {
            g.drawString(font, part, x, y, color, false);
            y += pitch;
        }

        return y;
    }

    public static int centered(GuiGraphics g, Component text, int cx, int y, int room, int color) {
        Font font = font();
        int pitch = line(text);

        for (FormattedCharSequence part : font.split(text, room)) {
            g.drawString(font, part, cx - font.width(part) / 2, y, color, false);
            y += pitch;
        }

        return y;
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font(), s, x, y, color, false);
    }

    public static void text(GuiGraphics g, Component c, int x, int y, int color) {
        g.drawString(font(), c, x, y, color, false);
    }

    public static void center(GuiGraphics g, Component c, int cx, int y, int color) {
        g.drawString(font(), c, cx - font().width(c) / 2, y, color, false);
    }

    public static void right(GuiGraphics g, Component c, int rx, int y, int color) {
        g.drawString(font(), c, rx - font().width(c), y, color, false);
    }

    public static void big(GuiGraphics g, Component c, float cx, float y, int color, int scale) {
        g.pose().pushMatrix();
        g.pose().translate((float)(cx), (float)(y));
        g.pose().scale(scale, scale);
        g.drawString(font(), c, -font().width(c) / 2, 0, color, false);
        g.pose().popMatrix();
    }

    public static String clip(String s, int width) {
        Font font = font();
        if (font.width(s) <= width) {
            return s;
        } else {
            String dots = "...";
            return font.plainSubstrByWidth(s, Math.max(0, width - font.width(dots))) + dots;
        }
    }

    public static Component bold(String s) {
        return strong(Component.literal(s));
    }

    public static MutableComponent strong(MutableComponent c) {
        return PhoneFont.active() ? c.withStyle(s -> s.withFont(new FontDescription.Resource(PhoneFont.STRONG))) : c.withStyle(ChatFormatting.BOLD);
    }

    public static void badge(GuiGraphics g, float cx, float cy, int n, int color) {
        String s = n > 99 ? "99+" : String.valueOf(n);
        int w = Math.max(9, font().width(s) + 4);
        round(g, cx - w / 2.0F, cy - 4.5F, cx + w / 2.0F, cy + 4.5F, 4.5F, color);
        g.drawString(font(), s, Math.round(cx - font().width(s) / 2.0F), Math.round(cy - 3.5F), -1, false);
    }

    public static void toggle(GuiGraphics g, int x, int y, boolean on) {
        round(g, x, y, x + 20, y + 11, 5.5F, on ? -13577896 : -12961220);
        circle(g, on ? x + 14.5F : x + 5.5F, y + 5.5F, 4.5F, -1);
    }

    @Nullable
    public static Identifier known(UUID id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getPlayerByUUID(id) instanceof AbstractClientPlayer player) {
            Identifier skin = player.getSkin().body().texturePath();
            SKINS.put(id, skin);
            return skin;
        } else {
            ClientPacketListener connection = mc.getConnection();
            PlayerInfo info = connection == null ? null : connection.getPlayerInfo(id);
            if (info != null) {
                Identifier skin = info.getSkin().body().texturePath();
                SKINS.put(id, skin);
                return skin;
            } else {
                return SKINS.get(id);
            }
        }
    }

    public static Identifier skin(UUID id) {
        Identifier known = known(id);
        return known != null ? known : DefaultPlayerSkin.get(id).body().texturePath();
    }

    public static void avatar(GuiGraphics g, @Nullable UUID id, String name, int x, int y, int size, int bg) {
        avatar(g, id, name, x, y, size, bg, size / 2.0F);
    }

    public static void avatar(GuiGraphics g, @Nullable UUID id, String name, int x, int y, int size, int bg, float corner) {
        float r = size / 2.0F;
        if (id != null) {
            Pictures.Slot photo = Pictures.image(Pictures.photo(id));
            if (photo != null) {
                disc(g, photo.location(), x + r, y + r, r, corner, cover(photo.width(), photo.height(), 1.0F, 1.0F));
            } else {
                Identifier skin = known(id);
                Pictures.Slot face = skin == null ? Pictures.image(Pictures.face(id)) : null;
                if (face != null) {
                    disc(g, face.location(), x + r, y + r, r, corner, new float[]{0.0F, 0.0F, 0.5F, 1.0F}, new float[]{0.5F, 0.0F, 1.0F, 1.0F});
                } else {
                    disc(g, skin != null ? skin : DefaultPlayerSkin.get(id).body().texturePath(), x + r, y + r, r, corner, FACE, HAT);
                }
            }
        } else {
            int base = AVATARS[Math.floorMod(name.hashCode(), AVATARS.length)];
            roundGradient(g, x, y, x + size, y + size, corner, mix(base, -1, 0.16F), mix(base, -16777216, 0.16F));
            String letter = initial(name);
            if (letter.isEmpty()) {
                Glyphs.PERSON.center(g, x + size / 2.0F, y + size / 2.0F, size * 0.56F, -419430401);
            } else {
                int s = size >= 30 ? 2 : 1;
                big(g, Component.literal(letter), x + size / 2.0F, y + size / 2.0F - 3.5F * s, -1, s);
            }
        }
    }

    private static String initial(String name) {
        int i = 0;

        while (i < name.length()) {
            int cp = name.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp < 3648 || cp > 3652) && Character.getType(cp) != 6) {
                if (Character.isLetter(cp)) {
                    return new String(Character.toChars(cp)).toUpperCase(Locale.ROOT);
                }

                return "";
            }
        }

        return "";
    }

    public static Locale locale() {
        return PhoneLang.locale();
    }

    private static LocalDateTime local(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    public static String clock(long millis) {
        return DateTimeFormatter.ofPattern("HH:mm").format(local(millis));
    }

    public static Component when(long millis) {
        LocalDateTime time = local(millis);
        LocalDate day = time.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.equals(today)) {
            return Component.literal(clock(millis));
        } else if (day.equals(today.minusDays(1L))) {
            return PhoneLang.tr("isaacphone.time.yesterday");
        } else {
            return day.isAfter(today.minusDays(7L))
                ? Component.literal(DateTimeFormatter.ofPattern("EEE", locale()).format(time))
                : Component.literal(DateTimeFormatter.ofPattern("d/M/yy").format(time));
        }
    }

    public static String brief(long millis) {
        LocalDateTime time = local(millis);
        LocalDate day = time.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.equals(today)) {
            return clock(millis);
        } else {
            return day.isAfter(today.minusDays(7L))
                ? DateTimeFormatter.ofPattern("EEE", locale()).format(time)
                : DateTimeFormatter.ofPattern("d/M").format(time);
        }
    }

    public static String ago(long millis) {
        long seconds = Math.max(0L, (System.currentTimeMillis() - millis) / 1000L);
        if (seconds < 60L) {
            return PhoneLang.tr("isaacphone.ago.now").getString();
        } else if (seconds < 3600L) {
            return PhoneLang.tr("isaacphone.ago.m", seconds / 60L).getString();
        } else if (seconds < 86400L) {
            return PhoneLang.tr("isaacphone.ago.h", seconds / 3600L).getString();
        } else {
            return seconds < 604800L
                ? PhoneLang.tr("isaacphone.ago.d", seconds / 86400L).getString()
                : DateTimeFormatter.ofPattern("d/M").format(local(millis));
        }
    }

    public static String duration(int seconds) {
        return seconds >= 3600
            ? String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
            : String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    public static void outline(GuiGraphics g, float x0, float y0, float x1, float y1, float r, float t, int color) {
        int k = scale();
        int ax = Math.round(x0 * k);
        int ay = Math.round(y0 * k);
        int bx = Math.round(x1 * k);
        int by = Math.round(y1 * k);
        int h = by - ay;
        if (bx > ax && h > 0) {
            int tt = Math.max(1, Math.round(t * k));
            int rr = Math.min(Math.round(r * k), Math.min((bx - ax) / 2, h / 2));
            int ri = Math.max(0, rr - tt);
            int ih = h - 2 * tt;
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);
            for (int row = 0; row < h; row++) {
                int outer = row < rr ? inset(rr, row) : (row >= h - rr ? inset(rr, h - 1 - row) : 0);
                if (row >= tt && row < h - tt) {
                    int irow = row - tt;
                    int inner = irow < ri ? inset(ri, irow) : (irow >= ih - ri ? inset(ri, ih - 1 - irow) : 0);
                    int left = ax + tt + inner;
                    int right = bx - tt - inner;
                    if (left > ax + outer) {
                        g.fill(ax + outer, ay + row, left, ay + row + 1, color);
                    }

                    if (bx - outer > right) {
                        g.fill(right, ay + row, bx - outer, ay + row + 1, color);
                    }
                } else {
                    g.fill(ax + outer, ay + row, bx - outer, ay + row + 1, color);
                }
            }
            g.pose().popMatrix();
        }
    }

    public static void hairline(GuiGraphics g, float x0, float y, float x1, int color) {
        int k = scale();
        int row = Math.round(y * k) + k - 1;
        g.pose().pushMatrix();
        g.pose().scale(1.0F / k, 1.0F / k);
        g.fill(Math.round(x0 * k), row, Math.round(x1 * k), row + 1, color);
        g.pose().popMatrix();
    }

    public static void bar(GuiGraphics g, float cx, float cy, float degrees, float from, float to, float width, int color) {
        int k = scale();
        g.pose().pushMatrix();
        g.pose().translate((float)(cx), (float)(cy));
        g.pose().rotate((float)Math.toRadians(degrees));
        g.pose().scale(1.0F / k, 1.0F / k);
        int half = Math.max(1, Math.round(width * k / 2.0F));
        g.fill(-half, Math.round(-to * k), half, Math.round(-from * k), color);
        g.pose().popMatrix();
    }

    public static void glow(GuiGraphics g, float cx, float cy, float r, float spread, int color) {
        int steps = 6;

        for (int i = steps; i >= 1; i--) {
            float t = (float)i / steps;
            circle(g, cx, cy, r + spread * t, alpha(color, (1.0F - t) * 0.5F + 0.08F));
        }
    }

    public static void face(GuiGraphics g, Identifier skin, float cx, float cy, float r) {
        disc(g, skin, cx, cy, r, r, FACE, HAT);
    }

    public static void photo(GuiGraphics g, Pictures.Slot photo, float cx, float cy, float r) {
        photo(g, photo, cx, cy, r, r);
    }

    public static void photo(GuiGraphics g, Pictures.Slot photo, float cx, float cy, float r, float corner) {
        disc(g, photo.location(), cx, cy, r, corner, cover(photo.width(), photo.height(), 1.0F, 1.0F));
    }

    public static float[] cover(int w, int h, float boxW, float boxH) {
        float image = (float)w / Math.max(1, h);
        float box = boxW / Math.max(0.001F, boxH);
        if (image > box) {
            float span = box / image;
            return new float[]{(1.0F - span) / 2.0F, 0.0F, (1.0F + span) / 2.0F, 1.0F};
        } else {
            float span = image / box;
            return new float[]{0.0F, (1.0F - span) / 2.0F, 1.0F, (1.0F + span) / 2.0F};
        }
    }

    private static void disc(GuiGraphics g, Identifier texture, float cx, float cy, float r, float corner, float[]... layers) {
        int k = scale();
        float ox = cx * k;
        float oy = cy * k;
        float rr = r * k;
        float cc = Math.min(rr, corner * k);
        float left = ox - rr;
        float top = oy - rr;
        int first = Math.round(top);
        int last = Math.round(oy + rr);
        g.pose().pushMatrix();
        g.pose().scale(1.0F / k, 1.0F / k);

        for (float[] uv : layers) {
            for (int row = first; row < last; row++) {
                float edge = Math.min(row + 0.5F - top, oy + rr - row - 0.5F);
                float dy = cc - edge;
                float half = dy > 0.0F ? rr - cc + (float)Math.sqrt(Math.max(0.0F, cc * cc - dy * dy)) : rr;
                int x0 = Math.round(ox - half);
                int x1 = Math.round(ox + half);
                if (x1 > x0) {
                    float ua = uv[0] + (x0 - left) / (2.0F * rr) * (uv[2] - uv[0]);
                    float ub = uv[0] + (x1 - left) / (2.0F * rr) * (uv[2] - uv[0]);
                    float va = uv[1] + (row - top) / (2.0F * rr) * (uv[3] - uv[1]);
                    float vb = uv[1] + (row + 1 - top) / (2.0F * rr) * (uv[3] - uv[1]);
                    g.blit(texture, x0, row, x1, row + 1, ua, ub, va, vb);
                }
            }
        }

        g.pose().popMatrix();
    }

    public static void picture(GuiGraphics g, Pictures.Slot picture, float x0, float y0, float x1, float y1, float r) {
        rounded(g, picture.location(), picture.width(), picture.height(), x0, y0, x1, y1, r, false);
    }

    public static void surface(GuiGraphics g, Identifier texture, int tw, int th, float x0, float y0, float x1, float y1, float r) {
        rounded(g, texture, tw, th, x0, y0, x1, y1, r, true);
    }

    public static void region(GuiGraphics g, Identifier texture, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        int k = scale();
        g.pose().pushMatrix();
        g.pose().scale(1.0F / k, 1.0F / k);
        g.blit(texture, Math.round(x0 * k), Math.round(y0 * k), Math.round(x1 * k), Math.round(y1 * k), u0, u1, v0, v1);
        g.pose().popMatrix();
    }

    private static void rounded(GuiGraphics g, Identifier texture, int tw, int th, float x0, float y0, float x1, float y1, float r, boolean flip) {
        int k = scale();
        int ax = Math.round(x0 * k);
        int ay = Math.round(y0 * k);
        int bx = Math.round(x1 * k);
        int by = Math.round(y1 * k);
        int w = bx - ax;
        int h = by - ay;
        if (w > 0 && h > 0) {
            float[] uv = cover(tw, th, w, h);
            if (flip) {
                uv = new float[]{uv[0], 1.0F - uv[1], uv[2], 1.0F - uv[3]};
            }

            int rr = Math.min(Math.round(r * k), Math.min(w / 2, h / 2));
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);

            for (int row = 0; row < h; row++) {
                int in = row < rr ? inset(rr, row) : (row >= h - rr ? inset(rr, h - 1 - row) : 0);
                float ua = uv[0] + (uv[2] - uv[0]) * in / w;
                float ub = uv[0] + (uv[2] - uv[0]) * (w - in) / w;
                float va = uv[1] + (uv[3] - uv[1]) * row / h;
                float vb = uv[1] + (uv[3] - uv[1]) * (row + 1) / h;
                g.blit(texture, ax + in, ay + row, bx - in, ay + row + 1, ua, ub, va, vb);
            }

            g.pose().popMatrix();
        }
    }

    private static Glyph digit(char c) {
        return c >= '0' && c <= '9' ? DIGITS[c - '0'] : Glyphs.COLON;
    }

    public static void spaced(GuiGraphics g, String s, float x, float top, float height, float tracking, int color) {
        if (!Ink.CLOCK.has(72)) {
            text(g, s, Math.round(x), Math.round(top), color);
        } else {
            float scale = height / Ink.CLOCK.height(72);

            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c != ' ') {
                    Ink.CLOCK.text(g, c, x, top + height, scale, color);
                }

                x += Ink.CLOCK.advance(c, scale) + tracking;
            }
        }
    }

    public static float numeralWidth(String s, float height) {
        if (Ink.CLOCK.has(48)) {
            float scale = height / Ink.CLOCK.height(48);
            float w = 0.0F;

            for (int i = 0; i < s.length(); i++) {
                w += Ink.CLOCK.advance(s.charAt(i), scale) - (i > 0 ? height * 0.055F : 0.0F);
            }

            return w;
        } else {
            float gap = height * 0.14F;
            float w = 0.0F;

            for (int i = 0; i < s.length(); i++) {
                w += digit(s.charAt(i)).width(height) + (i > 0 ? gap : 0.0F);
            }

            return w;
        }
    }

    public static void numerals(GuiGraphics g, String s, float cx, float top, float height, int color) {
        if (Ink.CLOCK.has(48)) {
            float scale = height / Ink.CLOCK.height(48);
            float x = cx - numeralWidth(s, height) / 2.0F;

            for (int i = 0; i < s.length(); i++) {
                Ink.CLOCK.text(g, s.charAt(i), x, top + height, scale, color);
                x += Ink.CLOCK.advance(s.charAt(i), scale) - height * 0.055F;
            }
        } else {
            float gap = height * 0.14F;
            float x = cx - numeralWidth(s, height) / 2.0F;

            for (int i = 0; i < s.length(); i++) {
                Glyph glyph = digit(s.charAt(i));
                glyph.draw(g, x, top, height, color);
                x += glyph.width(height) + gap;
            }
        }
    }

    public static int hsl(float h, float s, float l) {
        float a = s * Math.min(l, 1.0F - l);
        return 0xFF000000 | channel(0, h, a, l) << 16 | channel(8, h, a, l) << 8 | channel(4, h, a, l);
    }

    private static int channel(int n, float h, float a, float l) {
        float k = ((n + h / 30.0F) % 12.0F + 12.0F) % 12.0F;
        float v = l - a * Math.max(-1.0F, Math.min(Math.min(k - 3.0F, 9.0F - k), 1.0F));
        return Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
    }

    private Ui() {
    }
}
