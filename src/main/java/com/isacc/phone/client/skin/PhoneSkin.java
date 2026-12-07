package com.isacc.phone.client.skin;

import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.PhoneLang;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.ui.Backdrop;
import com.isacc.phone.client.ui.Glyph;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.Ui;
import com.mojang.math.Axis;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

public class PhoneSkin {
    private static final int BEZEL = -16448250;
    private static final float CORNER = 17.0F;
    private static final int FRAME_TOP = -11117978;
    private static final int FRAME_BOTTOM = -14408405;
    private static final int SURFACE = -14868952;
    private static final int SURFACE_HI = -14079433;
    private static final int TEXT = -526340;
    private static final int DIM = -6184008;
    private static final int FAINT = -9736830;
    private static final int ACCENT = -7500801;
    private static final int ACCENT_HOT = -5527041;
    private static final int ON_ACCENT = -15461599;
    private static final int BLUE_A = -8949276;
    private static final int BLUE_B = -8949276;
    private static final int GREEN = -11486069;
    private static final int GREEN_A = -12007538;
    private static final int GREEN_B = -12007538;
    private static final int ON_GREEN = -16243431;
    private static final int RED = -827532;
    private static final int RED_A = -827532;
    private static final int RED_B = -827532;
    private static final int BADGE = -301961;
    private static final int LINE = -13618882;
    private static final Map<Long, long[]> SWITCHES = new HashMap<>();
    private final Identifier id;
    @Nullable
    private final String lang;
    private final PhoneSounds sounds;
    private final Dialer dialer;
    private boolean compact;

    public PhoneSkin(Identifier id) {
        this(id, null, new NoteSounds(), new Keypad());
    }

    protected PhoneSkin(Identifier id, @Nullable String lang, PhoneSounds sounds, Dialer dialer) {
        this.id = id;
        this.lang = lang;
        this.sounds = sounds;
        this.dialer = dialer;
        if (lang != null) {
            PhoneLang.prefix(lang);
        }
    }

    public final Identifier id() {
        return this.id;
    }

    public final PhoneSounds sounds() {
        return this.sounds;
    }

    public final Dialer dialer() {
        return this.dialer;
    }

    public MutableComponent tr(String key, Object... args) {
        String code = PhoneLang.code();
        if (this.lang != null && key.startsWith("isaacphone.")) {
            String own = this.lang + key.substring("isaacphone".length());
            if (PhoneLang.has(code, own)) {
                return PhoneLang.tr(code, own, args);
            }
        }

        return PhoneLang.tr(code, key, args);
    }

    protected static Font font() {
        return Ui.font();
    }

    public int text() {
        return -526340;
    }

    public int dim() {
        return -6184008;
    }

    public int faint() {
        return -9736830;
    }

    public int accent() {
        return -7500801;
    }

    public int accentHot() {
        return -5527041;
    }

    public int positive() {
        return -11486069;
    }

    public int negative() {
        return -827532;
    }

    public int warning() {
        return -15801;
    }

    public int hover() {
        return 318767103;
    }

    public int line() {
        return -13618882;
    }

    public int rule() {
        return -13618882;
    }

    public int page() {
        return -15724265;
    }

    public int homeText() {
        return -1;
    }

    public int homeDim() {
        return -2764562;
    }

    public int callText() {
        return -1;
    }

    public int callDim() {
        return -3420454;
    }

    public int callBad() {
        return -30060;
    }

    public int statusText(boolean dark) {
        return -1;
    }

    public int toastBackground() {
        return -15197920;
    }

    public int toastText() {
        return -526340;
    }

    public int toastDim() {
        return -6184008;
    }

    public int pillText() {
        return -1;
    }

    public int pillDim() {
        return -922746881;
    }

    public boolean labelShadow() {
        return !this.dashboard();
    }

    public String signature() {
        return "Isaac Phone " + FabricLoader.getInstance().getModContainer("isaacphone").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    public int bezel() {
        return 3;
    }

    public int margin() {
        return 16;
    }

    public int offset() {
        return 0;
    }

    public float aspect() {
        return 0.51F;
    }

    public void body(GuiGraphics g, int px, int py, int pw, int ph, long now) {
        Ui.round(g, px - 2.5F, py - 0.5F, px + pw + 2.5F, py + ph + 4.0F, 20.0F, 939524096);
        side(g, px - 2.4F, py + 44, px + 0.5F, py + 54);
        side(g, px - 2.4F, py + 62, px + 0.5F, py + 80);
        side(g, px - 2.4F, py + 84, px + 0.5F, py + 102);
        side(g, px + pw - 0.5F, py + 66, px + pw + 2.4F, py + 92);
        Ui.roundGradient(g, px - 1.5F, py - 1.5F, px + pw + 1.5F, py + ph + 1.5F, 18.5F, -11117978, -14408405);
        Ui.outline(g, px - 1.5F, py - 1.5F, px + pw + 1.5F, py + ph + 1.5F, 18.5F, 0.5F, 956301311);
        Ui.round(g, px, py, px + pw, py + ph, 17.0F, -16448250);
    }

    private static void side(GuiGraphics g, float x0, float y0, float x1, float y1) {
        Ui.roundGradient(g, x0, y0, x1, y1, 1.0F, -9802118, -13947853);
    }

    public void mask(GuiGraphics g, int sx, int sy, int sw, int sh) {
        int b = this.bezel();
        Ui.outline(g, sx - b, sy - b, sx + sw + b, sy + sh + b, 17.0F, b, -16448250);
    }

    public void statusBar(GuiGraphics g, int sx, int sy, int sw, String time, @Nullable int[] pill, boolean pillHot, boolean dark, long now) {
        int y = sy + 3;
        int ink = this.statusText(dark);
        if (pill != null) {
            Ui.roundGradient(g, pill[0], pill[1], pill[2], pill[3], 5.5F, pillHot ? -8851282 : -12007538, -12007538);
        }

        Ui.text(g, Ui.bold(time), sx + 11, y, ink);
        float cx = sx + sw / 2.0F;
        Ui.round(g, cx - 16.0F, sy + 2, cx + 16.0F, sy + 10.5F, 4.25F, -16777216);
        Ui.circle(g, cx + 11.0F, sy + 6.25F, 1.5F, -15329506);
        int rx = sx + sw - 9;
        Ui.outline(g, rx - 13, y, rx - 1.5F, y + 6.5F, 2.0F, 0.5F, -1711276033);
        Ui.round(g, rx - 12, y + 1, rx - 4.5F, y + 5.5F, 1.2F, ink);
        Ui.round(g, rx - 1, y + 2.2F, rx - 0.2F, y + 4.3F, 0.3F, -1711276033);

        for (int i = 0; i < 4; i++) {
            float bx = rx - 25 + i * 2.6F;
            Ui.round(g, bx, y + 5.5F - (i + 2), bx + 1.7F, y + 6.5F, 0.5F, ink);
        }

        if (PhoneClient.dnd()) {
            Glyphs.MOON.center(g, rx - 31, y + 3.3F, 6.5F, ink);
        } else if ((Boolean)ClientConfig.SILENT.get()) {
            Glyphs.BELL_OFF.center(g, rx - 31, y + 3.3F, 6.5F, ink);
        }
    }

    public int[] pillRect(int sx, int sy, String time) {
        int x = sx + 7;
        int y = sy + 1;
        return new int[]{x, y, x + font().width(Ui.bold(time)) + 8, y + 11};
    }

    public void homeIndicator(GuiGraphics g, int cx, int y, boolean hot, boolean dark) {
        Ui.round(g, cx - 17, y + 5.4F, cx + 17, y + 7.2F, 0.9F, Ui.alpha(-1, hot ? 1.0F : 0.72F));
    }

    public void notice(GuiGraphics g, int x0, int y0, int x1, int y1, Component text) {
        Ui.round(g, x0, y0 + 1.5F, x1, y1 + 1.5F, 7.0F, 1342177280);
        Ui.round(g, x0, y0, x1, y1, 7.0F, -1118727);
        Ui.center(g, text, (x0 + x1) / 2, y0 + 4, -14277321);
    }

    public void wallpaper(GuiGraphics g, int x, int y, int w, int h, long now) {
        Wallpapers.Wallpaper wall = Wallpapers.get((String)ClientConfig.WALLPAPER.get());
        Backdrop.draw(g, "wall_" + wall.id(), x, y, w, h, 17.0F - this.bezel(), wall.painter());
    }

    public void wallpaperPreview(GuiGraphics g, Wallpapers.Wallpaper wall, int x, int y, int w, int h) {
        Backdrop.draw(g, "mini_" + wall.id(), x, y, w, h, 5.0F, wall.painter());
    }

    public void appBackground(GuiGraphics g, int x, int y, int w, int h) {
        Backdrop.draw(g, "page", x, y, w, h, 17.0F - this.bezel(), PhoneSkin::pageTone);
    }

    private static int pageTone(float x, float y, int w, int h) {
        return Ui.mix(-15592672, -15790059, y / h);
    }

    public void callBackground(GuiGraphics g, int x, int y, int w, int h, long now) {
        Backdrop.draw(g, "call", x, y, w, h, 17.0F - this.bezel(), PhoneSkin::callTone);
    }

    private static int callTone(float x, float y, int w, int h) {
        float dx = (x - w / 2.0F) / (w * 0.85F);
        float dy = y / (h * 0.85F);
        return Ui.mix(-13355685, -15262933, (float)Math.sqrt(dx * dx + dy * dy) / 0.6F);
    }

    public int callBackgroundAt(int y0, int h, int py) {
        return Ui.mix(-13355685, -15262933, (py - y0) / (h * 0.85F) / 0.6F);
    }

    public int clock(GuiGraphics g, int x, int y, int w, long now) {
        int cx = x + w / 2;
        String date = DateTimeFormatter.ofPattern("EEEE d MMMM", Ui.locale()).format(LocalDate.now());
        fit(g, Component.literal(date), cx, y + 6, w - 16, this.homeDim(), true);
        String time = Ui.clock(now);
        Ui.numerals(g, time, cx + 0.6F, y + 16.8F, 26.0F, 1342177280);
        Ui.numerals(g, time, cx, y + 16, 26.0F, this.homeText());
        return this.compact ? y + 48 : this.world(g, x + 6, y + 48, x + w - 6);
    }

    public void compact(boolean on) {
        this.compact = on;
    }

    private int world(GuiGraphics g, int x0, int y0, int x1) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != null && mc.player != null) {
            int y1 = y0 + 26;
            this.glass(g, x0, y0, x1, y1, 12.0F, false);
            long time = level.getDayTime();
            int days = (int)(time / 24000L) + 1;
            int ticks = (int)(time % 24000L);
            String clock = String.format("%02d:%02d", (ticks / 1000 + 6) % 24, ticks % 1000 * 60 / 1000);
            float ix = x0 + 14;
            float iy = y0 + 13;
            if (level.dimension() == Level.NETHER) {
                Glyphs.FLAME.center(g, ix, iy, 13.0F, -30147);
            } else if (level.dimension() == Level.END) {
                Glyphs.STAR.center(g, ix, iy, 12.0F, -2644225);
            } else if (level.isThundering()) {
                cloud(g, ix, iy - 1.5F);
                Glyphs.BOLT.center(g, ix + 1.0F, iy + 5.0F, 8.0F, -11443);
            } else if (level.isRaining()) {
                cloud(g, ix, iy - 1.5F);

                for (int i = -1; i <= 1; i++) {
                    Ui.bar(g, ix + i * 3.5F, iy + 5.5F, 20.0F, -1.5F, 1.5F, 1.1F, -8599297);
                }
            } else if (ticks >= 12300 && ticks <= 23500) {
                Glyphs.MOON.center(g, ix, iy, 13.0F, -1512193);
            } else {
                Ui.glow(g, ix, iy, 4.2F, 4.0F, -15283);
                Ui.circle(g, ix, iy, 4.2F, -11428);

                for (int i = 0; i < 8; i++) {
                    Ui.bar(g, ix, iy, i * 45, 6.0F, 8.0F, 1.2F, -11428);
                }
            }

            Component title = this.tr("isaacphone.home.day", days);
            Ui.text(g, Ui.bold(title.getString()), x0 + 28, y0 + 4, -1);
            String place = level.getBiome(mc.player.blockPosition())
                .unwrapKey()
                .map(k -> Component.translatable("biome." + k.identifier().getNamespace() + "." + k.identifier().getPath()).getString())
                .orElse("");
            String sub = place.isEmpty() ? clock : place + " · " + clock;
            Ui.text(g, Ui.clip(sub, x1 - x0 - 34), x0 + 28, y0 + 14, -1056964609);
            return y1 + 5;
        } else {
            return y0;
        }
    }

    private static void cloud(GuiGraphics g, float cx, float cy) {
        int c = -219024129;
        Ui.circle(g, cx - 3.0F, cy + 1.0F, 3.2F, c);
        Ui.circle(g, cx + 1.0F, cy - 1.2F, 4.0F, c);
        Ui.circle(g, cx + 4.3F, cy + 1.4F, 2.8F, c);
        Ui.round(g, cx - 6.0F, cy + 1.2F, cx + 7.0F, cy + 4.2F, 1.5F, c);
    }

    protected void glass(GuiGraphics g, float x0, float y0, float x1, float y1, float r, boolean hot) {
        Ui.round(g, x0, y0, x1, y1, r, hot ? -584637110 : -870770642);
        Ui.outline(g, x0, y0, x1, y1, r, 0.5F, 335544319);
    }

    public void card(GuiGraphics g, int x0, int y0, int x1, int y1, PhoneSkin.App app, String title, String text, int count, boolean hot) {
        this.glass(g, x0, y0, x1, y1, 12.0F, hot);
        this.appIcon(g, app, x0 + 15, (y0 + y1) / 2.0F, 18.0F, false);
        Ui.text(g, Ui.bold(Ui.clip(title, x1 - x0 - (count > 0 ? 50 : 36))), x0 + 29, y0 + 6, -1);
        Ui.text(g, Ui.clip(text, x1 - x0 - 36), x0 + 29, y0 + 17, -855638017);
        if (count > 0) {
            this.badge(g, x1 - 10, y0 + 10, count, false);
        }
    }

    public boolean dashboard() {
        return this.getClass() == PhoneSkin.class;
    }

    public int greeting(GuiGraphics g, int x, int y, int w, long now, boolean tight, boolean brand) {
        Minecraft mc = Minecraft.getInstance();
        int top = y;
        if (brand && !tight) {
            Ui.spaced(g, "ISAAC PHONE", x + 10, y + 4, 3.6F, 1.4F, Ui.alpha(this.homeText(), 0.67F));
            top = y + 9;
        }

        if (!tight) {
            String name = mc.player != null ? mc.player.getGameProfile().name() : mc.getUser().getName();
            int hour = LocalTime.now().getHour();
            String part = hour >= 5 && hour < 22 ? (hour < 12 ? "morning" : (hour < 17 ? "afternoon" : "evening")) : "night";
            this.homeLine(g, Ui.clip(this.tr("isaacphone.home." + part, name).getString(), w - 20), x + 10, top + 4, this.homeDim());
            top += 12;
        }

        float size = tight ? 22.0F : 26.0F;
        String time = Ui.clock(now);
        float cx = x + 9 + Ui.numeralWidth(time, size) / 2.0F;
        Ui.numerals(g, time, cx + 0.6F, top + 4.8F, size, 1342177280);
        Ui.numerals(g, time, cx, top + 4, size, this.homeText());
        top += Math.round(size) + 9;
        this.homeLine(g, this.date(mc, w - 18), x + 10, top, this.homeDim());
        return top + (tight ? 12 : 14);
    }

    private String date(Minecraft mc, int room) {
        if (mc.level == null) {
            return Ui.clip(DateTimeFormatter.ofPattern("EEEE d MMMM", Ui.locale()).format(LocalDate.now()), room);
        } else {
            String day = this.tr("isaacphone.home.day", mc.level.getDayTime() / 24000L + 1L).getString();
            return Ui.clip(day + " · " + PhoneClient.dimension(mc.level.dimension().identifier().toString()), room);
        }
    }

    private void homeLine(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font(), s, x, y, color, this.labelShadow());
    }

    public void section(GuiGraphics g, int x0, int y0, int x1, int y1, Component title, String side, @Nullable Glyph glyph) {
        this.glass(g, x0, y0, x1, y1, 11.0F, false);
        Ui.text(g, title, x0 + 8, y0 + 4, this.homeDim());
        int free = x1 - x0 - 16 - font().width(title) - 6;
        if (glyph != null) {
            glyph.center(g, x1 - 11, y0 + 8, 7.0F, this.homeDim());
        } else if (!side.isEmpty() && font().width(side) <= free) {
            Ui.right(g, Component.literal(side), x1 - 8, y0 + 4, this.homeDim());
        }
    }

    public void quickContact(GuiGraphics g, float cx, int top, int cell, String thread, @Nullable UUID id, String name, boolean online, int unread, boolean hot) {
        int size = 18;
        int ax = Math.round(cx - size / 2.0F);
        if (hot) {
            Ui.round(g, cx - cell / 2.0F + 2.0F, top - 3, cx + cell / 2.0F - 2.0F, top + 31, 8.0F, 402653183);
        }

        this.threadAvatar(g, thread, id, name, ax, top, size, 0);
        if (online) {
            this.online(g, ax + size - 2.5F, top + size - 2.5F, 2.2F, 0);
        }

        if (unread > 0) {
            this.badge(g, ax + size - 1, top + 1, unread, false);
        }

        String label = name;
        if (font().width(name) > cell - 4) {
            int space = name.indexOf(32);
            label = space > 0 && font().width(name.substring(0, space)) <= cell - 4 ? name.substring(0, space) : Ui.clip(name, cell - 4);
        }

        Ui.center(g, Component.literal(label), Math.round(cx), top + 21, this.homeText());
    }

    public void update(
        GuiGraphics g, int x0, int y0, int x1, int y1, @Nullable PhoneSkin.App app, String title, String extra, String text, String when, boolean hot
    ) {
        if (hot) {
            Ui.round(g, x0 + 3, y0, x1 - 3, y1, 8.0F, 402653183);
        }

        float cy = (y0 + y1) / 2.0F;
        if (app == null) {
            this.newsIcon(g, x0 + 14, cy, 16.0F);
        } else if (app == PhoneSkin.App.PHONE) {
            this.appTile(g, x0 + 14, cy, 16.0F, this.appColor(app), Glyphs.MISSED, false);
        } else {
            this.appIcon(g, app, x0 + 14, cy, 16.0F, false);
        }

        int ww = font().width(when);
        int right = x1 - 8 - ww;
        Component head = Ui.bold(Ui.clip(title, right - x0 - 34));
        Ui.text(g, head, x0 + 27, y0 + 2, this.homeText());
        int hx = x0 + 27 + font().width(head);
        if (!extra.isEmpty() && font().width(" · " + extra) <= right - hx - 4) {
            Ui.text(g, " · " + extra, hx, y0 + 2, this.accentHot());
        }

        Ui.text(g, when, right, y0 + 2, this.homeDim());
        Ui.text(g, Ui.clip(text, x1 - x0 - 35), x0 + 27, y0 + 12, -855638017);
    }

    public int dockHeight() {
        return 40;
    }

    public void dock(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0, y0, x1, y1, 12.0F, 553648127);
        Ui.outline(g, x0, y0, x1, y1, 12.0F, 0.5F, 469762047);
    }

    public int appColor(PhoneSkin.App app) {
        return switch (app) {
            case PHONE -> -13189243;
            case MESSAGES -> -9728273;
            case CONTACTS -> -2250156;
            case SETTINGS -> -9406324;
        };
    }

    public Glyph appGlyph(PhoneSkin.App app) {
        return switch (app) {
            case PHONE -> Glyphs.PHONE;
            case MESSAGES -> Glyphs.CHAT;
            case CONTACTS -> Glyphs.CONTACTS;
            case SETTINGS -> Glyphs.GEAR;
        };
    }

    protected void appIcon(GuiGraphics g, PhoneSkin.App app, float cx, float cy, float size, boolean hot) {
        this.appTile(g, cx, cy, size, this.appColor(app), this.appGlyph(app), hot);
    }

    protected void appTile(GuiGraphics g, float cx, float cy, float size, int color, Glyph glyph, boolean hot) {
        float h = size / 2.0F;
        float r = size * 0.31F;
        int top = hot ? Ui.mix(color, -1, 0.12F) : color;
        Ui.round(g, cx - h, cy - h + 1.2F, cx + h, cy + h + 1.2F, r, 603979776);
        Ui.roundGradient(g, cx - h, cy - h, cx + h, cy + h, r, top, Ui.mix(top, -14870980, 0.28F));
        glyph.center(g, cx, cy, size * 0.5F, -1);
    }

    public void app(GuiGraphics g, PhoneSkin.App app, float cx, int top, int cell, Component label, int badge, boolean hot) {
        if (this.dashboard()) {
            float cy = top + 16;
            this.appIcon(g, app, cx, cy, 22.0F, hot);
            if (badge > 0) {
                this.badge(g, cx + 9.5F, cy - 9.5F, badge, false);
            }

            fit(g, label, cx, top + 30, cell - 4, this.homeText(), this.labelShadow());
        } else {
            float cy = top + this.dockHeight() / 2.0F;
            this.appIcon(g, app, cx, cy, 26.0F, hot);
            if (badge > 0) {
                this.badge(g, cx + 11.0F, cy - 11.0F, badge, false);
            }
        }
    }

    public int bird() {
        return -41830;
    }

    public void birdIcon(GuiGraphics g, float cx, float cy, float size, boolean hot) {
        this.appTile(g, cx, cy, size, -3902040, Glyphs.BIRD, hot);
    }

    public void homeApp(GuiGraphics g, float cx, int top, int cell, Component label, int badge, boolean hot) {
        float size = this.dashboard() ? 22.0F : 26.0F;
        float cy = top + (this.dashboard() ? 12 : 13);
        this.birdIcon(g, cx, cy, size, hot);
        if (badge > 0) {
            this.badge(g, cx + size / 2.0F - 2.0F, cy - size / 2.0F + 2.0F, badge, false);
        }

        fit(g, label, cx, top + (this.dashboard() ? 26 : 29), cell - 2, this.homeText(), this.labelShadow());
    }

    public void heart(GuiGraphics g, float cx, float cy, boolean on, boolean hot) {
        (on ? Glyphs.HEART : Glyphs.HEART_LINE).center(g, cx, cy, 7.0F, on ? this.bird() : (hot ? -526340 : -6184008));
    }

    public void birdAvatar(GuiGraphics g, int photo, String name, int x, int y, int size, int bg) {
        float r = size / 2.0F;
        float c = this.corner(size);
        Pictures.Slot slot = Pictures.image(photo);
        if (slot != null) {
            Ui.photo(g, slot, x + r, y + r, r, c);
        } else {
            int hue = Math.floorMod(name.hashCode() * 37, 360);
            Ui.round(g, x, y, x + size, y + size, c, Ui.hsl(hue, 0.35F, 0.55F));
            Glyphs.BIRD.center(g, x + r, y + r, size * 0.52F, -218103809);
        }

        Ui.outline(g, x, y, x + size, y + size, c, 0.5F, 486539263);
    }

    public void newsIcon(GuiGraphics g, float cx, float cy, float size) {
        this.appTile(g, cx, cy, size, -2518438, Glyphs.MEGAPHONE, false);
    }

    public void newsCard(GuiGraphics g, int x0, int y0, int x1, int y1, String title, String text, int count, boolean hot) {
        this.glass(g, x0, y0, x1, y1, 12.0F, hot);
        this.newsIcon(g, x0 + 15, (y0 + y1) / 2.0F, 18.0F);
        Ui.text(g, Ui.bold(Ui.clip(title, x1 - x0 - (count > 0 ? 50 : 36))), x0 + 29, y0 + 6, -1);
        Ui.text(g, Ui.clip(text, x1 - x0 - 36), x0 + 29, y0 + 17, -855638017);
        if (count > 0) {
            this.badge(g, x1 - 10, y0 + 10, count, false);
        }
    }

    public void adminIcon(GuiGraphics g, float cx, float cy, float size, boolean hot) {
        this.appTile(g, cx, cy, size, -7896616, Glyphs.SHIELD, hot);
    }

    public void adminApp(GuiGraphics g, float cx, int top, int cell, Component label, int badge, boolean hot) {
        float size = this.dashboard() ? 22.0F : 26.0F;
        float cy = top + (this.dashboard() ? 12 : 13);
        this.adminIcon(g, cx, cy, size, hot);
        if (badge > 0) {
            this.badge(g, cx + size / 2.0F - 2.0F, cy - size / 2.0F + 2.0F, badge, false);
        }

        fit(g, label, cx, top + (this.dashboard() ? 26 : 29), cell - 2, this.homeText(), this.labelShadow());
    }

    public void cameraIcon(GuiGraphics g, float cx, float cy, float size, boolean hot) {
        this.appTile(g, cx, cy, size, -11183247, Glyphs.CAMERA, hot);
    }

    public void cameraApp(GuiGraphics g, float cx, int top, int cell, Component label, int badge, boolean hot) {
        float size = this.dashboard() ? 22.0F : 26.0F;
        float cy = top + (this.dashboard() ? 12 : 13);
        this.cameraIcon(g, cx, cy, size, hot);
        if (badge > 0) {
            this.badge(g, cx + size / 2.0F - 2.0F, cy - size / 2.0F + 2.0F, badge, false);
        }

        fit(g, label, cx, top + (this.dashboard() ? 26 : 29), cell - 2, this.homeText(), this.labelShadow());
    }

    public void photosIcon(GuiGraphics g, float cx, float cy, float size, boolean hot) {
        this.appTile(g, cx, cy, size, -10245988, Glyphs.PHOTO, hot);
    }

    public void photosApp(GuiGraphics g, float cx, int top, int cell, Component label, int badge, boolean hot) {
        float size = this.dashboard() ? 22.0F : 26.0F;
        float cy = top + (this.dashboard() ? 12 : 13);
        this.photosIcon(g, cx, cy, size, hot);
        if (badge > 0) {
            this.badge(g, cx + size / 2.0F - 2.0F, cy - size / 2.0F + 2.0F, badge, false);
        }

        fit(g, label, cx, top + (this.dashboard() ? 26 : 29), cell - 2, this.homeText(), this.labelShadow());
    }

    public void homeApp(GuiGraphics g, float cx, int top, int cell, int color, Glyph glyph, Component label, int badge, boolean hot) {
        float size = this.dashboard() ? 22.0F : 26.0F;
        float cy = top + (this.dashboard() ? 12 : 13);
        this.appTile(g, cx, cy, size, color, glyph, hot);
        if (badge > 0) {
            this.badge(g, cx + size / 2.0F - 2.0F, cy - size / 2.0F + 2.0F, badge, false);
        }

        fit(g, label, cx, top + (this.dashboard() ? 26 : 29), cell - 2, this.homeText(), this.labelShadow());
    }

    public void appIcon(GuiGraphics g, float cx, float cy, float size, int color, Glyph glyph) {
        this.appTile(g, cx, cy, size, color, glyph, false);
    }

    public void pageDots(GuiGraphics g, float cx, float cy, int count, float at) {
        float gap = 7.0F;
        float x = cx - gap * (count - 1) / 2.0F;

        for (int i = 0; i < count; i++) {
            float near = Math.max(0.0F, 1.0F - Math.abs(at - i));
            Ui.circle(g, x + gap * i, cy, 1.6F + near * 0.4F, Ui.alpha(this.homeText(), 0.32F + near * 0.6F));
        }
    }

    public void segment(GuiGraphics g, int x0, int y0, int x1, int y1, Component label, boolean on, boolean hot) {
        Ui.round(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, on ? -7500801 : (hot ? -14079433 : -14868952));
        fit(g, label, (x0 + x1) / 2.0F, y0 + (y1 - y0 - 8) / 2.0F, x1 - x0 - 4, on ? -15461599 : -526340, false);
    }

    public void wideButton(GuiGraphics g, int x0, int y0, int x1, int y1, Component label, boolean primary, boolean hot) {
        if (primary) {
            int top = hot ? -5527041 : -7500801;
            Ui.roundGradient(g, x0, y0, x1, y1, 8.0F, top, Ui.mix(top, -10790951, 0.35F));
        } else {
            Ui.round(g, x0, y0, x1, y1, 8.0F, hot ? -14079433 : -14868952);
        }

        fit(g, label, (x0 + x1) / 2.0F, y0 + (y1 - y0 - 8) / 2.0F, x1 - x0 - 6, primary ? -15461599 : -526340, false);
    }

    public void weatherHero(GuiGraphics g, int x0, int y0, int x1, int y1, int condition, boolean night) {
        int from = switch (condition) {
            case 1 -> -13283217;
            case 2 -> -12962727;
            case 3 -> -10850676;
            default -> night ? -14800302 : -12813360;
        };

        int to = switch (condition) {
            case 1 -> -14734531;
            case 2 -> -14935506;
            case 3 -> -13747633;
            default -> night ? -15460821 : -13873258;
        };
        Ui.roundGradient(g, x0, y0, x1, y1, 12.0F, from, to);
        Ui.outline(g, x0, y0, x1, y1, 12.0F, 0.5F, 536870911);
    }

    public void mapCard(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0, y0 + 1, x1, y1 + 1, 11.0F, 1157627904);
        Ui.round(g, x0, y0, x1, y1, 11.0F, -182970078);
        Ui.outline(g, x0, y0, x1, y1, 11.0F, 0.5F, 654311423);
    }

    public void mapButton(GuiGraphics g, float cx, float cy, float r, boolean hot) {
        Ui.circle(g, cx, cy + 1.0F, r + 0.4F, 1157627904);
        Ui.circle(g, cx, cy, r, hot ? -13881798 : -182970078);
        Ui.ring(g, cx, cy, r, r - 0.5F, 654311423);
    }

    public void mapPin(GuiGraphics g, float cx, float cy, float r, int color, @Nullable Glyph glyph, boolean picked) {
        Ui.circle(g, cx, cy + 1.0F, r + 1.4F, 1342177280);
        Ui.circle(g, cx, cy, r + 1.3F, picked ? -7500801 : -1);
        Ui.circle(g, cx, cy, r, color);
        if (glyph != null) {
            glyph.center(g, cx, cy, r * 1.05F, -1);
        }
    }

    public void mapMe(GuiGraphics g, float cx, float cy, float degrees) {
        Ui.circle(g, cx, cy, 11.0F, 641567743);
        Ui.circle(g, cx, cy + 0.8F, 6.6F, 1342177280);
        Ui.circle(g, cx, cy, 6.4F, -1);
        Ui.circle(g, cx, cy, 5.0F, -12743681);
        g.pose().pushMatrix();
        g.pose().translate((float)(cx), (float)(cy));
        g.pose().rotate((float)Math.toRadians(degrees));
        Glyphs.NAV.center(g, 0.0F, -0.3F, 5.6F, -1);
        g.pose().popMatrix();
    }

    public void libraryTitle(GuiGraphics g, Component title, int x, int y) {
        if (this.dashboard()) {
            this.heading(g, title, x, y);
        } else {
            Ui.text(g, title, x, y, this.homeText());
        }
    }

    public void speaking(GuiGraphics g, float cx, float cy, float r, long now) {
        float pulse = (float)(0.5 + 0.5 * Math.sin(now / 140.0));
        float c = r * 0.66F;
        float a = r + 1.6F;
        float b = r + 3.4F + pulse * 1.2F;
        Ui.outline(g, cx - a, cy - a, cx + a, cy + a, c + 1.6F, 1.1F, Ui.alpha(-11486069, 0.95F));
        Ui.outline(g, cx - b, cy - b, cx + b, cy + b, c + 3.4F, 1.0F, Ui.alpha(-11486069, 0.2F + pulse * 0.2F));
    }

    public void speakingRing(GuiGraphics g, float cx, float cy, float r, long now) {
        if (!this.dashboard()) {
            this.speaking(g, cx, cy, r, now);
        } else {
            float pulse = (float)(0.5 + 0.5 * Math.sin(now / 140.0));
            Ui.ring(g, cx, cy, r + 2.4F + pulse * 0.6F, r + 1.0F, Ui.alpha(-11486069, 0.95F));
            Ui.ring(g, cx, cy, r + 4.4F + pulse * 1.6F, r + 3.0F + pulse * 0.6F, Ui.alpha(-11486069, 0.2F + pulse * 0.2F));
        }
    }

    public void soundBars(GuiGraphics g, float x, float cy, long now, int color) {
        for (int i = 0; i < 3; i++) {
            float t = (float)(0.5 + 0.5 * Math.sin(now / 110.0 + i * 1.9));
            float h = 1.2F + t * 2.6F;
            Ui.round(g, x + i * 2.6F, cy - h, x + i * 2.6F + 1.6F, cy + h, 0.8F, color);
        }
    }

    public int speakingColor() {
        return -11486069;
    }

    public void callOption(GuiGraphics g, float cx, float cy, float r, Glyph glyph, boolean lit, boolean hot) {
        Ui.circle(g, cx, cy, r, lit ? -5988097 : (hot ? 620756991 : 352321535));
        glyph.center(g, cx, cy, r * 0.8F, lit ? -15329753 : -1);
    }

    public void banner(GuiGraphics g, int x0, int y0, int x1, int y1, Component text) {
        float r = (y1 - y0) / 2.0F;
        Ui.round(g, x0, y0 + 1, x1, y1 + 1, r, 1073741824);
        Ui.round(g, x0, y0, x1, y1, r, -351136999);
        Ui.outline(g, x0, y0, x1, y1, r, 0.5F, 654311423);
        Ui.center(g, text, (x0 + x1) / 2, y0 + (y1 - y0) / 2 - 4, -526340);
    }

    public void picture(GuiGraphics g, int x0, int y0, int x1, int y1, @Nullable Pictures.Slot picture) {
        if (picture == null) {
            Ui.round(g, x0, y0, x1, y1, 8.0F, -14934746);
            Glyphs.PHOTO.center(g, (x0 + x1) / 2.0F, (y0 + y1) / 2.0F, 10.0F, -12960696);
        } else {
            Ui.picture(g, picture, x0, y0, x1, y1, 8.0F);
            Ui.outline(g, x0, y0, x1, y1, 8.0F, 0.5F, 452984831);
        }
    }

    public void tile(GuiGraphics g, int x0, int y0, int x1, int y1, boolean selected, boolean hot) {
        Ui.outline(g, x0 - 2, y0 - 2, x1 + 2, y1 + 2, 7.0F, selected ? 1.2F : 0.5F, selected ? this.accent() : (hot ? 1090519039 : 452984831));
    }

    public void title(GuiGraphics g, Component text, int cx, int y) {
        Ui.center(g, text, cx, y, this.text());
    }

    public void heading(GuiGraphics g, Component text, int x, int y) {
        g.pose().pushMatrix();
        g.pose().translate((float)(x), (float)(y));
        g.pose().scale(1.15F, 1.15F);
        g.drawString(font(), text, 0, 0, this.text(), false);
        g.pose().popMatrix();
    }

    public void back(GuiGraphics g, int x, int y, boolean hot) {
        Glyphs.BACK.draw(g, x, y, 10.0F, hot ? this.accentHot() : this.accent());
    }

    public void icon(GuiGraphics g, Glyph glyph, float cx, float cy, float size, boolean hot) {
        glyph.center(g, cx, cy, size, hot ? this.accentHot() : this.accent());
    }

    public void callIcon(GuiGraphics g, float cx, float cy, boolean hot) {
        Ui.circle(g, cx, cy, 8.0F, hot ? 1028179854 : 642303886);
        Glyphs.PHONE.center(g, cx, cy, 8.0F, -12007538);
    }

    protected float corner(int size) {
        return size * 0.33F;
    }

    public void avatar(GuiGraphics g, @Nullable UUID id, String name, int x, int y, int size, int bg) {
        if (id != null && Pictures.image(Pictures.photo(id)) == null) {
            int hue = Math.floorMod(id.hashCode() * 31, 360);
            Ui.round(g, x, y, x + size, y + size, this.corner(size), Ui.hsl(hue, 0.2F, 0.56F));
            int face = Math.round(size * 0.64F);
            int inset = (size - face) / 2;
            Ui.avatar(g, id, name, x + inset, y + inset, face, bg, size * 0.04F);
        } else {
            Ui.avatar(g, id, name, x, y, size, bg, this.corner(size));
            Ui.outline(g, x, y, x + size, y + size, this.corner(size), 0.5F, 486539263);
        }
    }

    public void groupAvatar(GuiGraphics g, String name, int x, int y, int size, int bg) {
        int hue = Math.floorMod(name.hashCode() * 53, 360);
        int base = Ui.mix(-11775108, Ui.hsl(hue, 0.45F, 0.5F), 0.35F);
        Ui.round(g, x, y, x + size, y + size, this.corner(size), base);
        Glyphs.GROUP.center(g, x + size / 2.0F, y + size / 2.0F, size * 0.52F, -1119233);
    }

    public void serviceAvatar(GuiGraphics g, int x, int y, int size, int bg) {
        Ui.round(g, x, y, x + size, y + size, this.corner(size), -827532);
        Glyphs.SIREN.center(g, x + size / 2.0F, y + size / 2.0F, size * 0.52F, -1);
    }

    public void officialBadge(GuiGraphics g, float x, float cy) {
        Ui.circle(g, x + 3.5F, cy, 3.5F, -1558449);
        Glyphs.CHECK.center(g, x + 3.5F, cy, 4.0F, -1);
    }

    public void threadAvatar(GuiGraphics g, String thread, @Nullable UUID id, String name, int x, int y, int size, int bg) {
        if (thread.startsWith("g")) {
            this.groupAvatar(g, name, x, y, size, bg);
        } else if (id == null && PhoneClient.serviceName(thread) != null) {
            this.serviceAvatar(g, x, y, size, bg);
        } else {
            this.avatar(g, id, name, x, y, size, bg);
        }
    }

    public int senderColor(String number) {
        int hue = Math.floorMod(number.hashCode() * 71, 360);
        return Ui.hsl(hue, 0.7F, 0.72F);
    }

    public void online(GuiGraphics g, float cx, float cy, float r, int bg) {
        Ui.circle(g, cx, cy, r + 1.2F, this.page());
        Ui.circle(g, cx, cy, r, -11093623);
    }

    public void badge(GuiGraphics g, float cx, float cy, int n, boolean quiet) {
        String s = n > 99 ? "99+" : String.valueOf(n);
        float w = Math.max(9, font().width(s) + 5);
        Ui.round(g, cx - w / 2.0F, cy - 4.5F, cx + w / 2.0F, cy + 4.5F, 4.5F, quiet ? -7500801 : -301961);
        g.drawString(font(), s, Math.round(cx - font().width(s) / 2.0F), Math.round(cy - 3.5F), quiet ? -15461599 : -1, false);
    }

    public void panel(GuiGraphics g, int x0, int y0, int x1, int y1, float r, boolean hot) {
        Ui.round(g, x0, y0, x1, y1, r, hot ? -14079433 : -14868952);
    }

    public void numberCard(GuiGraphics g, int x0, int y0, int x1, int y1, Component label, String number, boolean hot) {
        Ui.roundGradient(g, x0, y0, x1, y1, 9.0F, hot ? 980906468 : 712471012, 175600100);
        Ui.outline(g, x0, y0, x1, y1, 9.0F, 0.5F, 781028351);
        Ui.text(g, label, x0 + 8, y0 + 5, -6184008);
        Ui.spaced(g, number, x0 + 8, y0 + 18, 8.0F, 0.4F, -526340);
    }

    public void rowHover(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0 + 3, y0 + 1, x1 - 3, y1 - 1, 8.0F, this.hover());
    }

    public void tabBar(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, -233828073);
        Ui.hairline(g, x0, y0 - 1, x1, this.rule());
    }

    public void settingIcon(GuiGraphics g, Glyph glyph, int color, float cx, float cy) {
        glyph.center(g, cx, cy, 9.0F, -7500801);
    }

    public void action(GuiGraphics g, int x0, int y0, int x1, int y1, PhoneSkin.Button kind, Component label, boolean hot) {
        this.panel(g, x0, y0, x1, y1, 10.0F, hot);
        float cx = (x0 + x1) / 2.0F;
        boolean call = kind == PhoneSkin.Button.CALL;
        int color = call ? -11486069 : -7500801;
        (call ? Glyphs.PHONE : Glyphs.CHAT).center(g, cx, y0 + 11, 11.0F, color);
        fit(g, label, cx, y0 + 20, x1 - x0 - 4, hot ? -526340 : color, false);
    }

    public void videoAction(GuiGraphics g, int x0, int y0, int x1, int y1, Component label, boolean hot) {
        this.panel(g, x0, y0, x1, y1, 10.0F, hot);
        float cx = (x0 + x1) / 2.0F;
        Glyphs.VIDEO.center(g, cx, y0 + 11, 12.0F, -11486069);
        fit(g, label, cx, y0 + 20, x1 - x0 - 4, hot ? -526340 : -11486069, false);
    }

    public void videoButton(GuiGraphics g, float cx, float cy, float r, Glyph glyph, boolean lit, boolean hot) {
        Ui.circle(g, cx, cy + 1.0F, r + 0.4F, 1073741824);
        Ui.circle(g, cx, cy, r, lit ? -218103809 : (hot ? 1728053247 : 1294608944));
        glyph.center(g, cx, cy, r * 0.95F, lit ? -15395300 : -1);
    }

    public void videoBar(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, -1290463975);
        Ui.outline(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, 0.5F, 654311423);
    }

    public void field(GuiGraphics g, int x0, int y0, int x1, int y1, boolean focused) {
        Ui.round(g, x0, y0, x1, y1, 6.0F, -14868952);
        Ui.outline(g, x0, y0, x1, y1, 6.0F, focused ? 0.75F : 0.5F, focused ? -7500801 : -13618882);
    }

    public void toggle(GuiGraphics g, int x, int y, boolean on) {
        long key = (long)x << 32 | y & 4294967295L;
        long now = Util.getMillis();
        long[] state = SWITCHES.computeIfAbsent(key, k -> new long[]{on ? 1L : 0L, 0L});
        if (state[0] == 1L != on) {
            state[0] = on ? 1L : 0L;
            state[1] = now;
        }

        float t = Math.min(1.0F, (float)(now - state[1]) / 160.0F);
        float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        float pos = on ? e : 1.0F - e;
        Ui.round(g, x, y, x + 20, y + 11, 5.5F, Ui.mix(-13355446, -11486069, pos));
        float kx = x + 5.5F + pos * 9.0F;
        Ui.circle(g, kx, y + 6.2F, 4.6F, 939524096);
        Ui.circle(g, kx, y + 5.5F, 4.5F, -1);
    }

    public void separator(GuiGraphics g, int x0, int y, int x1) {
        Ui.hairline(g, x0, y, x1, this.line());
    }

    public void panelSeparator(GuiGraphics g, int x0, int y, int x1) {
        Ui.hairline(g, x0, y, x1, this.line());
    }

    public void scrollbar(GuiGraphics g, int x, int y0, int y1) {
        Ui.round(g, x + 0.5F, y0, x + 2, y1, 0.75F, 1442840575);
    }

    public void chip(GuiGraphics g, int x0, int y0, int x1, int y1, boolean danger, boolean hot) {
        if (danger) {
            Ui.roundGradient(g, x0, y0, x1, y1, 7.0F, hot ? -31856 : -827532, -827532);
        } else {
            Ui.round(g, x0, y0, x1, y1, 7.0F, hot ? -13355446 : -14079433);
        }
    }

    public int chipText(boolean danger) {
        return -1;
    }

    public void bubble(GuiGraphics g, int x0, int y0, int x1, int y1, boolean mine) {
        if (mine) {
            Ui.round(g, x0, y0, x1, y1, 7.5F, -8949276);
        } else {
            Ui.round(g, x0, y0, x1, y1, 7.5F, -14079433);
        }
    }

    public int bubbleText(boolean mine) {
        return mine ? -1 : -526340;
    }

    public int bubbleDim(boolean mine) {
        return mine ? -1493172225 : -6184008;
    }

    public void voiceNote(GuiGraphics g, int x0, int y0, int x1, int y1, boolean mine, float progress, int seed, String length, boolean hot) {
        float cy = (y0 + y1) / 2.0F;
        float px = x0 + 11;
        int ink = this.bubbleText(mine);
        int disc = mine ? (hot ? 1308622847 : 872415231) : (hot ? -12697514 : -13355446);
        Ui.circle(g, px, cy, 7.0F, disc);
        if (progress >= 0.0F) {
            Glyphs.PAUSE.center(g, px, cy, 6.0F, ink);
        } else {
            Glyphs.PLAY.center(g, px + 0.7F, cy, 6.5F, ink);
        }

        int lw = font().width(length);
        float left = x0 + 22;
        float right = x1 - lw - 9;
        int bars = Math.max(4, (int)((right - left) / 2.6F));
        float step = (right - left) / bars;

        for (int i = 0; i < bars; i++) {
            double wave = Math.abs(Math.sin(seed * 0.73 + i * 0.9) * Math.sin(i * 0.37 + seed * 1.7));
            float height = 2.0F + (float)wave * 7.0F;
            float bx = left + i * step + step / 2.0F;
            float alpha = progress < 0.0F ? 0.75F : ((i + 0.5F) / bars <= progress ? 1.0F : 0.35F);
            Ui.round(g, bx - 0.6F, cy - height / 2.0F, bx + 0.6F, cy + height / 2.0F, 0.6F, Ui.alpha(ink, alpha));
        }

        Ui.text(g, length, x1 - lw - 5, Math.round(cy - 3.5F), this.bubbleDim(mine));
    }

    public void attachIcon(GuiGraphics g, Glyph glyph, float cx, float cy, boolean mine, boolean on) {
        if (on) {
            gradientDisc(g, cx, cy, 7.0F, -12007538, -12007538);
        } else {
            Ui.circle(g, cx, cy, 7.0F, mine ? 872415231 : -13355446);
        }

        glyph.center(g, cx, cy, 8.0F, !on && !mine ? -7500801 : -1);
    }

    public void typingBubble(GuiGraphics g, int x0, int y0, int x1, int y1, long now) {
        this.bubble(g, x0, y0, x1, y1, false);
        float cx = (x0 + x1) / 2.0F;
        float cy = (y0 + y1) / 2.0F;

        for (int k = 0; k < 3; k++) {
            double phase = (now / 900.0 - k * 0.18) % 1.0;
            float lift = phase < 0.35 ? (float)Math.sin(phase / 0.35 * Math.PI) : 0.0F;
            Ui.circle(g, cx + (k - 1) * 5, cy - lift * 1.6F, 1.5F, Ui.alpha(-526340, 0.45F + lift * 0.5F));
        }
    }

    public void attach(GuiGraphics g, float cx, float cy, boolean open, boolean hot) {
        int color = open ? this.accent() : (hot ? -526340 : -6184008);
        if (open) {
            Glyphs.CROSS.center(g, cx, cy, 6.0F, color);
        } else {
            Glyphs.PLUS.center(g, cx, cy, 7.0F, color);
        }
    }

    public void mic(GuiGraphics g, float cx, float cy, boolean hot) {
        Ui.circle(g, cx, cy, 8.5F, hot ? -5527041 : -7500801);
        Glyphs.MIC.center(g, cx, cy, 9.0F, -15461599);
    }

    public void recordBar(GuiGraphics g, int x0, int y0, int x1, int y1, long now) {
        float r = (y1 - y0) / 2.0F;
        Ui.round(g, x0, y0, x1, y1, r, -14018015);
        Ui.outline(g, x0, y0, x1, y1, r, 0.5F, 1090473310);
        float pulse = (float)(0.55 + 0.45 * Math.sin(now / 260.0));
        Ui.circle(g, x0 + 21, (y0 + y1) / 2.0F, 2.6F, Ui.alpha(-827532, pulse));
    }

    public void menu(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0, y0 + 1.5F, x1, y1 + 1.5F, 8.0F, 1493172224);
        Ui.round(g, x0, y0, x1, y1, 8.0F, -98755032);
        Ui.outline(g, x0, y0, x1, y1, 8.0F, 0.5F, -13618882);
    }

    public void menuRow(GuiGraphics g, int x0, int y0, int x1, int y1, Glyph glyph, Component label, boolean hot) {
        if (hot) {
            Ui.round(g, x0, y0, x1, y1, 6.0F, 402653183);
        }

        float cy = (y0 + y1) / 2.0F;
        glyph.center(g, x0 + 9, cy, 8.0F, -7500801);
        Ui.text(g, Ui.clip(label.getString(), x1 - x0 - 22), x0 + 18, Math.round(cy - 3.5F), -526340);
    }

    public void reportChip(GuiGraphics g, float cx, float cy, boolean armed, boolean hot) {
        this.iconChip(g, cx, cy, Glyphs.FLAG, armed, hot);
    }

    public void reactChip(GuiGraphics g, float cx, float cy, boolean open, boolean hot) {
        this.iconChip(g, cx, cy, Glyphs.SMILE, false, hot || open);
    }

    public void reactionPill(GuiGraphics g, float x0, float y0, float x1, float y1, boolean mine, boolean hot) {
        Ui.round(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, hot ? -12697514 : -13882052);
        Ui.outline(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, 1.0F, this.page());
    }

    public void reactionTray(GuiGraphics g, int x0, int y0, int x1, int y1) {
        this.menu(g, x0, y0, x1, y1);
    }

    public void iconChip(GuiGraphics g, float cx, float cy, Glyph glyph, boolean armed, boolean hot) {
        if (armed) {
            gradientDisc(g, cx, cy, 6.0F, -827532, -827532);
        } else {
            Ui.circle(g, cx, cy, 6.0F, hot ? -12697514 : -14079433);
        }

        glyph.center(g, cx + 0.4F, cy, 6.5F, !armed && !hot ? -6184008 : -1);
    }

    public void check(GuiGraphics g, float cx, float cy, boolean on, boolean hot) {
        if (on) {
            Ui.circle(g, cx, cy, 5.5F, -7500801);
            Glyphs.CHECK.center(g, cx, cy, 6.0F, -15461599);
        } else {
            Ui.ring(g, cx, cy, 5.5F, 4.7F, hot ? -6184008 : -9736830);
        }
    }

    public void waypoint(GuiGraphics g, int cx, int y, float angle, String title, String distance) {
        Font font = font();
        Component head = Ui.bold(title);
        int w = 30 + Math.max(font.width(head), font.width(distance)) + 8;
        int x0 = cx - w / 2;
        Ui.round(g, x0, y + 1.5F, x0 + w, y + 25.5F, 12.0F, 1073741824);
        Ui.round(g, x0, y, x0 + w, y + 24, 12.0F, -300081624);
        Ui.outline(g, x0, y, x0 + w, y + 24, 12.0F, 0.5F, -13618882);
        float ax = x0 + 13;
        float ay = y + 12;
        Ui.circle(g, ax, ay, 8.5F, -10302820);
        g.pose().pushMatrix();
        g.pose().translate((float)(ax), (float)(ay));
        g.pose().rotate((float)Math.toRadians(angle));
        Glyphs.NAV.center(g, 0.0F, 0.0F, 9.0F, -1);
        g.pose().popMatrix();
        Ui.text(g, head, x0 + 27, y + 3, -526340);
        Ui.text(g, distance, x0 + 27, y + 13, -6184008);
    }

    public int stampText() {
        return -9736830;
    }

    public void inputBar(GuiGraphics g, int x0, int y0, int x1, int y1) {
        Ui.round(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, -14868952);
        Ui.outline(g, x0, y0, x1, y1, (y1 - y0) / 2.0F, 0.5F, -13618882);
    }

    public void send(GuiGraphics g, float cx, float cy, boolean enabled, boolean hot) {
        Ui.circle(g, cx, cy, 8.5F, enabled ? (hot ? -5527041 : -7500801) : -14079433);
        Glyphs.SEND.center(g, cx, cy, 9.0F, enabled ? -15461599 : -9736830);
    }

    public void button(GuiGraphics g, float cx, float cy, float r, PhoneSkin.Button kind, boolean hot) {
        switch (kind) {
            case ACCEPT:
            case CALL:
            case SEND:
                Ui.circle(g, cx, cy, r, hot ? -10299743 : -12007538);
                break;
            case DECLINE:
            case END:
                Ui.circle(g, cx, cy, r, hot ? -34163 : -827532);
                break;
            case MUTE:
            case SPEAKER:
            case ADD:
            case CANCEL:
                Ui.circle(g, cx, cy, r, hot ? 620756991 : 352321535);
                break;
            case MUTED:
            case SPEAKER_ON:
                Ui.circle(g, cx, cy, r, -5988097);
                break;
            case MESSAGE:
            case VOICEMAIL:
                Ui.circle(g, cx, cy, r, hot ? -5527041 : -7500801);
        }
        int ink = switch (kind) {
            case ACCEPT, CALL, SEND -> -16243431;
            default -> -1;
            case MUTED, SPEAKER_ON -> -15329753;
            case MESSAGE, VOICEMAIL -> -15461599;
        };
        switch (kind) {
            case SEND:
                Glyphs.SEND.center(g, cx, cy, r * 0.85F, ink);
                break;
            case DECLINE:
            case END:
                Glyphs.HANGUP.center(g, cx, cy, r * 1.07F, ink);
                break;
            case MUTE:
            case MUTED:
                Glyphs.MIC.center(g, cx, cy, r * 0.87F, ink);
                break;
            case SPEAKER:
            case SPEAKER_ON:
                Glyphs.SPEAKER.center(g, cx, cy, r * 0.8F, ink);
                break;
            case ADD:
                Glyphs.PLUS.center(g, cx, cy, r * 0.75F, ink);
                break;
            case CANCEL:
                Glyphs.CROSS.center(g, cx, cy, r * 0.6F, ink);
                break;
            case MESSAGE:
                Glyphs.CHAT.center(g, cx, cy, r * 0.9F, ink);
                break;
            case VOICEMAIL:
                Glyphs.VOICEMAIL.center(g, cx, cy, r * 0.55F, ink);
                break;
            default:
                Glyphs.PHONE.center(g, cx, cy, r * 0.87F, ink);
        }
    }

    private static void gradientDisc(GuiGraphics g, float cx, float cy, float r, int top, int bottom) {
        Ui.roundGradient(g, cx - r, cy - r, cx + r, cy + r, r, top, bottom);
    }

    public int buttonLabel(boolean hot) {
        return hot ? -1 : -2959906;
    }

    public void halo(GuiGraphics g, float cx, float cy, float r, boolean ringing, long now) {
        if (ringing) {
            for (int k = 0; k < 3; k++) {
                float phase = ((float)now / 1700.0F + k / 3.0F) % 1.0F;
                float rr = r + 3.0F + phase * 16.0F;
                Ui.outline(g, cx - rr, cy - rr, cx + rr, cy + rr, r * 0.66F + 3.0F + phase * 16.0F, 1.0F, Ui.alpha(-5988097, (1.0F - phase) * 0.45F));
            }
        }
    }

    public void pill(GuiGraphics g, int x0, int y0, int x1, int y1, boolean ended) {
        Ui.round(g, x0, y0, x1, y1, 8.0F, -300081624);
        Ui.outline(g, x0, y0, x1, y1, 8.0F, 0.5F, -13618882);
        float cy = (y0 + y1) / 2.0F;
        Ui.circle(g, x0 + 10.5F, cy, 5.5F, ended ? -14079433 : -12007538);
        Glyphs.PHONE.center(g, x0 + 10.5F, cy, 6.5F, ended ? -6184008 : -16243431);
    }

    public void toast(GuiGraphics g, int w, int h) {
        Ui.round(g, 0.0F, 1.5F, w, h + 1.5F, 11.0F, 1342177280);
        Ui.round(g, 0.0F, 0.0F, w, h, 11.0F, -232972760);
        Ui.outline(g, 0.0F, 0.0F, w, h, 11.0F, 0.5F, -13618882);
    }

    public void toastIcon(GuiGraphics g, PhoneSkin.App app, float cx, float cy) {
        this.appIcon(g, app, cx, cy, 20.0F, false);
    }

    public void empty(GuiGraphics g, Glyph glyph, float cx, float cy) {
        Ui.circle(g, cx, cy, 16.0F, 268435455);
        glyph.center(g, cx, cy, 15.0F, -11578784);
    }

    public void tab(GuiGraphics g, Glyph glyph, Component label, float cx, int top, int cell, boolean selected, boolean hot) {
        int color = selected ? this.accent() : (hot ? -526340 : -6184008);
        boolean bare = label.getString().isEmpty();
        float cy = bare ? top + 12 : top + 9;
        glyph.center(g, cx, cy, Math.min(bare ? 11.0F : 10.0F, 16.0F / glyph.width(1.0F)), color);
        if (!bare) {
            fit(g, label, cx, top + 16.5F, cell - 2, color, false);
        }
    }

    public static void fit(GuiGraphics g, Component text, float cx, float top, int maxWidth, int color, boolean shadow) {
        Font font = font();
        int width = font.width(text);
        float s = width > maxWidth ? Math.max(0.6F, (float)maxWidth / width) : 1.0F;
        g.pose().pushMatrix();
        g.pose().translate((float)(cx), (float)(top));
        g.pose().scale(s, s);
        g.drawString(font, text, -width / 2, 0, color, shadow);
        g.pose().popMatrix();
    }

    public static enum App {
        PHONE,
        MESSAGES,
        CONTACTS,
        SETTINGS;
    }

    public static enum Button {
        ACCEPT,
        DECLINE,
        END,
        MUTE,
        MUTED,
        MESSAGE,
        CALL,
        SPEAKER,
        SPEAKER_ON,
        ADD,
        VOICEMAIL,
        SEND,
        CANCEL;
    }
}
