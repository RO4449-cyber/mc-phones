package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.Glyph;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.PhoneScreen;
import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.ActionPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.util.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class Camera {
    public static final int PHOTO = 0;
    public static final int PORTRAIT = 1;
    public static final String[] FILTERS = new String[]{"none", "vivid", "warm", "cool", "noir", "mono", "vintage", "dreamy", "cinema", "retro"};
    public static final int FLASH_OFF = 0;
    public static final int FLASH_ON = 1;
    public static final int FLASH_AUTO = 2;
    private static final int[] TIMERS = new int[]{0, 3, 10};
    private static final String[] FLASH_KEYS = new String[]{"off", "on", "auto"};
    private static final float SELFIE_LENS = 2.6F;
    private static final int SIDE = 46;
    private static final int YELLOW = -10742;
    private static final Identifier LAST = IsaacPhone.id("camera/last");
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "isaacphone-camera");
        thread.setDaemon(true);
        return thread;
    });
    private static boolean active;
    private static boolean selfie;
    private static float zoom = 1.0F;
    private static float lens = 1.0F;
    private static int filter;
    private static int mode;
    private static int timer;
    private static int flash = 2;
    private static boolean grid;
    @Nullable
    private static CameraType before;
    @Nullable
    private static PhoneScreen parked;
    @Nullable
    private static Consumer<Path> then;
    private static long countdown;
    private static int beeps;
    private static boolean pending;
    private static boolean fired;
    private static boolean saving;
    private static long shotAt;
    private static boolean shotFlash;
    private static long zoomedAt;
    private static long filteredAt;
    private static long savedAt;
    private static long frameAt;
    @Nullable
    private static Path last;
    private static int lastW;
    private static int lastH;
    @Nullable
    private static Path review;
    private static boolean gridKey;
    private static boolean flashKey;
    private static boolean steering;
    private static float yawSet;
    private static float pitchSet;

    public static boolean active() {
        return active;
    }

    public static boolean selfie() {
        return active && selfie;
    }

    public static boolean reviewing() {
        return review != null;
    }

    @Nullable
    public static Path last() {
        return last;
    }

    private static PhoneSkin skin() {
        return Skins.current();
    }

    public static void open(@Nullable PhoneScreen from, @Nullable Consumer<Path> use) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !active) {
            parked = from;
            then = use;
            if (from != null) {
                from.park();
            }

            mc.setScreen(null);
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            active = true;
            selfie = false;
            zoom = 1.0F;
            lens = 1.0F;
            mode = 0;
            countdown = 0L;
            pending = false;
            review = null;
            steering = false;
            frameAt = Util.getMillis();
            Tones.cameraOpen();
        }
    }

    public static void close(boolean home) {
        if (active) {
            active = false;
            pending = false;
            countdown = 0L;
            steering = false;
            review = null;
            Minecraft mc = Minecraft.getInstance();
            if (before != null) {
                mc.options.setCameraType(before);
            }

            before = null;
            CameraFx.close();
            PhoneScreen screen = parked;
            parked = null;
            then = null;
            if (screen != null) {
                if (home && mc.player != null && PhoneClient.hasPhone()) {
                    mc.setScreen(screen);
                    screen.unpark();
                } else {
                    screen.abandon();
                }
            }
        }
    }

    private static void finish(Path path) {
        Consumer<Path> use = then;
        then = null;
        review = null;
        close(true);
        if (use != null) {
            use.accept(path);
        }
    }

    public static void back() {
        if (review != null) {
            retake();
        } else {
            close(true);
        }
    }

    private static void retake() {
        Path shot = review;
        review = null;
        if (shot != null) {
            Gallery.delete(shot);
        }

        last = null;
    }

    public static void shoot() {
        if (active && !saving && !pending) {
            if (review != null) {
                finish(review);
            } else if (countdown > 0L) {
                countdown = 0L;
            } else {
                int seconds = TIMERS[timer];
                if (seconds > 0) {
                    countdown = Util.getMillis() + seconds * 1000L;
                    beeps = seconds + 1;
                } else {
                    fire();
                }
            }
        }
    }

    private static void fire() {
        pending = true;
        fired = flash == 1 || flash == 2 && dark();
    }

    private static boolean dark() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        return player != null && mc.level != null ? mc.level.getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())) < 7 : false;
    }

    public static void flip() {
        if (active) {
            if (review != null) {
                retake();
            } else {
                selfie = !selfie;
                Minecraft.getInstance().options.setCameraType(selfie ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
                zoom = selfie ? 2.6F : 1.0F;
                lens = zoom;
                steering = false;
                zoomedAt = Util.getMillis();
            }
        }
    }

    public static void filter(int index) {
        filter = Math.floorMod(index, FILTERS.length);
        filteredAt = Util.getMillis();
    }

    public static void mode(int value) {
        mode = Math.floorMod(value, 2);
        filteredAt = 0L;
    }

    public static void zoom(float value) {
        float lo = selfie ? 1.5600001F : 1.0F;
        float hi = selfie ? 5.2F : 8.0F;
        zoom = Mth.clamp(value, lo, hi);
        zoomedAt = Util.getMillis();
    }

    public static void grid(boolean on) {
        grid = on;
    }

    public static void flash(int value) {
        flash = Math.floorMod(value, 3);
    }

    public static void timer(int index) {
        timer = Math.floorMod(index, TIMERS.length);
    }

    public static void tick() {
        if (active) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && player.isAlive() && PhoneClient.hasPhone() && mc.screen == null) {
                Options o = mc.options;

                while (o.keyAttack.consumeClick()) {
                    shoot();
                }

                while (o.keyUse.consumeClick()) {
                    flip();
                }

                while (o.keyTogglePerspective.consumeClick()) {
                    flip();
                }

                while (o.keyPickItem.consumeClick()) {
                    zoom(selfie ? 2.6F : 1.0F);
                }

                while (o.keyDrop.consumeClick()) {
                    filter(filter - 1);
                }

                while (o.keyInventory.consumeClick()) {
                    filter(filter + 1);
                }

                while (o.keySwapOffhand.consumeClick()) {
                    mode(mode + 1);
                }

                while (o.keyChat.consumeClick()) {
                    timer(timer + 1);
                }

                boolean g = InputConstants.isKeyDown(mc.getWindow(), 71);
                if (g && !gridKey) {
                    grid = !grid;
                }

                gridKey = g;
                boolean h = InputConstants.isKeyDown(mc.getWindow(), 72);
                if (h && !flashKey) {
                    flash(flash + 1);
                }

                flashKey = h;
                if (countdown > 0L) {
                    long left = countdown - Util.getMillis();
                    int seconds = (int)Math.ceil(left / 1000.0);
                    if (seconds < beeps) {
                        beeps = seconds;
                        if (seconds > 0) {
                            Tones.countdown(seconds);
                        }
                    }

                    if (left <= 0L) {
                        countdown = 0L;
                        fire();
                    }
                }
            } else {
                close(false);
            }
        }
    }

    public static boolean scrolled(double delta) {
        if (!active) {
            return false;
        } else {
            if (review == null) {
                zoom(zoom * (float)Math.pow(1.15, delta));
            }

            return true;
        }
    }

    public static double fov(double fov) {
        return active ? fov / lens : fov;
    }

    public static float[] steer(float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (active && player != null) {
            float scale = 1.0F / (selfie ? lens / 2.6F : lens);
            if (steering && !(scale > 0.98F)) {
                float nowYaw = player.getYRot();
                float nowPitch = player.getXRot();
                float newYaw = yawSet + (nowYaw - yawSet) * scale;
                float newPitch = Mth.clamp(pitchSet + (nowPitch - pitchSet) * scale, -90.0F, 90.0F);
                player.setYRot(newYaw);
                player.setXRot(newPitch);
                yawSet = newYaw;
                pitchSet = newPitch;
                float pitchShift = newPitch - nowPitch;
                return new float[]{yaw + newYaw - nowYaw, pitch + (selfie ? -pitchShift : pitchShift)};
            } else {
                yawSet = player.getYRot();
                pitchSet = player.getXRot();
                steering = true;
                return null;
            }
        } else {
            steering = false;
            return null;
        }
    }

    public static void afterLevel(float partialTick) {
        if (active && !CameraFx.shaderPack()) {
            boolean flashing = pending && fired;
            if (filter != 0 || mode == 1 || flashing) {
                CameraFx.process(partialTick, filter, mode == 1, flashing ? 1.0F : 0.0F, lens);
            }

            if (pending) {
                capture();
            }
        }
    }

    public static void late() {
        if (active && pending) {
            capture();
        }
    }

    private static void capture() {
        pending = false;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), full -> {
            int[] r = crop(full.getWidth(), full.getHeight());
            boolean boost = fired && !CameraFx.usable();
            shotAt = Util.getMillis();
            shotFlash = fired;
            saving = true;
            Tones.shutter();
            PhoneClient.act(ActionPacket.Op.SHUTTER, fired ? "1" : "0");
            WORK.execute(() -> {
                Path saved = null;
                NativeImage preview = null;

                try {
                    BufferedImage image;
                    try {
                        image = pixels(full, r, boost);
                    } finally {
                        full.close();
                    }

                    saved = Gallery.save(image);
                    preview = Photos.toNative(Photos.fit(image, 480));
                } catch (RuntimeException | IOException var11) {
                    IsaacPhone.LOG.warn("Couldn't save a photo", var11);
                }

                Path path = saved;
                NativeImage shown = preview;
                mc.execute(() -> saved(path, shown));
            });
        });
    }

    private static BufferedImage pixels(NativeImage full, int[] r, boolean boost) {
        BufferedImage out = new BufferedImage(r[2], r[3], 1);
        int[] data = ((DataBufferInt)out.getRaster().getDataBuffer()).getData();

        for (int y = 0; y < r[3]; y++) {
            for (int x = 0; x < r[2]; x++) {
                int argb = full.getPixel(r[0] + x, r[1] + y);
                int red = argb >> 16 & 0xFF;
                int green = argb >> 8 & 0xFF;
                int blue = argb & 0xFF;
                if (boost) {
                    red = Math.min(255, red * 3 / 2 + 12);
                    green = Math.min(255, green * 3 / 2 + 12);
                    blue = Math.min(255, blue * 3 / 2 + 12);
                }

                data[y * r[2] + x] = red << 16 | green << 8 | blue;
            }
        }

        return out;
    }

    private static void saved(@Nullable Path path, @Nullable NativeImage preview) {
        saving = false;
        if (path != null && preview != null) {
            Minecraft mc = Minecraft.getInstance();
            DynamicTexture texture = new DynamicTexture(() -> "isaacphone_camera", preview);
            mc.getTextureManager().register(LAST, texture);
            last = path;
            lastW = preview.getWidth();
            lastH = preview.getHeight();
            savedAt = Util.getMillis();
            if (active && then != null) {
                review = path;
            }
        } else {
            if (preview != null) {
                preview.close();
            }
        }
    }

    private static int[] crop(int width, int height) {
        int gui = Math.max(1, Minecraft.getInstance().getWindow().getGuiScaledWidth());
        return frame(width, height, Math.round((float)(46 * width) / gui));
    }

    private static int[] frame(int width, int height, int side) {
        int room = Math.max(1, width - side * 2);
        int w = room;
        int h = room * 3 / 4;
        if (h > height) {
            h = height;
            w = height * 4 / 3;
        }

        return new int[]{(width - w) / 2, (height - h) / 2, w, h};
    }

    public static void render(GuiGraphics g, float partialTick, int width, int height) {
        if (active) {
            long now = Util.getMillis();
            float dt = Mth.clamp((float)(now - frameAt) / 1000.0F, 0.0F, 0.1F);
            frameAt = now;
            lens = lens + (zoom - lens) * (1.0F - (float)Math.exp(-dt * 14.0F));
            if (Math.abs(zoom - lens) < 0.002F) {
                lens = zoom;
            }

            int[] v = frame(width, height, 46);
            int vx = v[0];
            int vy = v[1];
            int vw = v[2];
            int vh = v[3];
            int bar = -16119284;
            g.fill(0, 0, vx, height, bar);
            g.fill(vx + vw, 0, width, height, bar);
            if (vy > 0) {
                g.fill(vx, 0, vx + vw, vy, bar);
                g.fill(vx, vy + vh, vx + vw, height, bar);
            }

            float left = vx / 2.0F;
            float right = vx + vw + (width - vx - vw) / 2.0F;
            float cy = height / 2.0F;
            if (review != null) {
                reviewing(g, vx, vy, vw, vh, right, cy, width);
            } else {
                if (grid) {
                    int line = 1442840575;

                    for (int i = 1; i <= 2; i++) {
                        g.fill(vx + vw * i / 3, vy, vx + vw * i / 3 + 1, vy + vh, line);
                        g.fill(vx, vy + vh * i / 3, vx + vw, vy + vh * i / 3 + 1, line);
                    }
                }

                reticle(g, vx + vw / 2.0F, vy + vh / 2.0F, now);
                top(g, vx, vy, vw, now);
                bottom(g, vx, vy, vw, vh);
                if (countdown > 0L) {
                    long leftMs = countdown - now;
                    int seconds = Math.max(1, (int)Math.ceil(leftMs / 1000.0));
                    float pulse = 1.0F - (float)(leftMs % 1000L) / 1000.0F;
                    int color = Ui.alpha(-1, 0.95F - pulse * 0.5F);
                    Ui.big(g, Component.literal(String.valueOf(seconds)), vx + vw / 2.0F, vy + vh / 2.0F - 16.0F, color, 4);
                }

                settings(g, left, cy, vx);
                controls(g, right, cy, width - vx - vw, now);
                shutterFlash(g, width, height, now);
            }
        }
    }

    private static void reticle(GuiGraphics g, float cx, float cy, long now) {
        float t = Mth.clamp((float)(now - shotAt) / 260.0F, 0.0F, 1.0F);
        float half = 12.0F * (1.35F - 0.35F * t);
        int color = Ui.alpha(-10742, mode == 1 ? 0.95F : 0.7F);
        float arm = 4.5F;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float x = cx + sx * half;
                float y = cy + sy * half;
                Ui.round(g, Math.min(x, x - sx * arm), y - 0.5F, Math.max(x, x - sx * arm), y + 0.5F, 0.5F, color);
                Ui.round(g, x - 0.5F, Math.min(y, y - sy * arm), x + 0.5F, Math.max(y, y - sy * arm), 0.5F, color);
            }
        }
    }

    private static void top(GuiGraphics g, int vx, int vy, int vw, long now) {
        Font font = Ui.font();
        PhoneSkin skin = skin();
        float cx = vx + vw / 2.0F;
        int y = vy + 6;
        if (mode == 1) {
            Component tag = skin.tr("isaacphone.camera.depth");
            int tw = font.width(tag) + 12;
            Ui.round(g, cx - tw / 2.0F, y, cx + tw / 2.0F, y + 12, 6.0F, -10742);
            g.drawString(font, tag, Math.round(cx - font.width(tag) / 2.0F), y + 2, -15066598, false);
            y += 16;
        }

        if ((filter != 0 || mode == 1) && !CameraFx.usable()) {
            Component warn = skin.tr("isaacphone.camera.no_fx");
            PhoneSkin.fit(g, warn, cx, y + 1, vw - 16, -20320, true);
        }

        float fade = 1.0F - Mth.clamp((float)(now - filteredAt - 900L) / 500.0F, 0.0F, 1.0F);
        if (filteredAt > 0L && fade > 0.02F) {
            Component name = skin.tr("isaacphone.camera.filter." + FILTERS[filter]);
            Ui.big(g, name, cx, vy + 34, Ui.alpha(-1, fade), 2);
        }
    }

    private static void bottom(GuiGraphics g, int vx, int vy, int vw, int vh) {
        Font font = Ui.font();
        float cx = vx + vw / 2.0F;
        float shown = selfie ? lens / 2.6F : lens;
        String label = String.format(Locale.ROOT, "%.1f×", shown).replace(".0×", "×");
        int pw = Math.max(22, font.width(label) + 10);
        float py = vy + vh - 30;
        boolean zoomed = Math.abs(shown - 1.0F) > 0.02F;
        Ui.round(g, cx - pw / 2.0F, py, cx + pw / 2.0F, py + 13.0F, 6.5F, -1946157056);
        g.drawString(font, label, Math.round(cx - font.width(label) / 2.0F), Math.round(py + 3.0F), zoomed ? -10742 : -1, false);
        Component hint = skin().tr("isaacphone.camera.hint");
        PhoneSkin.fit(g, hint, cx, vy + vh - 12, vw - 12, -855638017, true);
    }

    private static void settings(GuiGraphics g, float cx, float cy, int room) {
        PhoneSkin skin = skin();
        item(g, cx, cy - 57.0F, Glyphs.BOLT, flash != 0, flash == 0, skin.tr("isaacphone.camera.flash." + FLASH_KEYS[flash]), "H", room);
        Component timed = TIMERS[timer] == 0 ? skin.tr("isaacphone.camera.timer.off") : skin.tr("isaacphone.camera.timer.seconds", TIMERS[timer]);
        item(g, cx, cy - 19.0F, Glyphs.TIMER, timer != 0, false, timed, "T", room);
        item(g, cx, cy + 19.0F, Glyphs.GRID, grid, false, skin.tr("isaacphone.camera.grid"), "G", room);
        item(g, cx, cy + 57.0F, Glyphs.SPARKLE, filter != 0, false, skin.tr("isaacphone.camera.filter." + FILTERS[filter]), "Q/E", room);
    }

    private static void item(GuiGraphics g, float cx, float cy, Glyph glyph, boolean on, boolean crossed, Component label, String key, int room) {
        Ui.circle(g, cx, cy - 4.0F, 9.5F, on ? 1090508298 : 788529151);
        int ink = on ? -10742 : -1;
        glyph.center(g, cx, cy - 4.0F, 10.0F, ink);
        if (crossed) {
            g.pose().pushMatrix();
            g.pose().translate((float)(cx), (float)(cy - 4.0F));
            g.pose().rotate((float)Math.toRadians(45.0F));
            g.fill(-7, 0, 7, 1, -1);
            g.pose().popMatrix();
        }

        PhoneSkin.fit(g, label, cx, cy + 8.0F, room - 6, on ? -10742 : -570425345, false);
        Ui.text(g, key, Math.round(cx + 10.5F), Math.round(cy - 17.0F), -2130706433);
    }

    private static void controls(GuiGraphics g, float cx, float cy, int room, long now) {
        PhoneSkin skin = skin();
        Component photo = skin.tr("isaacphone.camera.photo");
        Component portrait = skin.tr("isaacphone.camera.portrait");
        PhoneSkin.fit(g, photo, cx, cy - 76.0F, room - 6, mode == 0 ? -10742 : -1711276033, false);
        PhoneSkin.fit(g, portrait, cx, cy - 66.0F, room - 6, mode == 1 ? -10742 : -1711276033, false);
        PhoneSkin.fit(g, Component.literal("F"), cx, cy - 56.0F, 20, -2130706433, false);
        Ui.circle(g, cx, cy - 32.0F, 10.0F, 872415231);
        Glyphs.FLIP.center(g, cx, cy - 32.0F, 11.0F, -1);
        float press = Mth.clamp((float)(now - shotAt) / 180.0F, 0.0F, 1.0F);
        float inner = 11.0F - 2.2F * (1.0F - press);
        Ui.ring(g, cx, cy, 14.5F, 12.8F, -218103809);
        int core = countdown > 0L ? -47814 : (saving ? -4473925 : -1);
        Ui.circle(g, cx, cy, inner, core);
        if (countdown > 0L) {
            Glyphs.TIMER.center(g, cx, cy, 10.0F, -1);
        }

        thumbnail(g, cx, cy + 34.0F, now);
    }

    private static void thumbnail(GuiGraphics g, float cx, float cy, long now) {
        float t = Mth.clamp((float)(now - savedAt) / 260.0F, 0.0F, 1.0F);
        float size = 10.0F * (0.55F + 0.45F * (1.0F - (1.0F - t) * (1.0F - t)));
        if (last == null) {
            Ui.round(g, cx - 10.0F, cy - 10.0F, cx + 10.0F, cy + 10.0F, 4.0F, 654311423);
        } else {
            Ui.round(g, cx - size - 1.0F, cy - size - 1.0F, cx + size + 1.0F, cy + size + 1.0F, 5.0F, -419430401);
            Ui.picture(g, new Pictures.Slot(LAST, lastW, lastH), cx - size, cy - size, cx + size, cy + size, 4.0F);
        }
    }

    private static void reviewing(GuiGraphics g, int vx, int vy, int vw, int vh, float cx, float cy, int width) {
        PhoneSkin skin = skin();
        g.fill(vx, vy, vx + vw, vy + vh, -16777216);
        Ui.picture(g, new Pictures.Slot(LAST, lastW, lastH), vx, vy, vx + vw, vy + vh, 0.0F);
        int room = width - vx - vw;
        Ui.circle(g, cx, cy - 26.0F, 13.0F, -13577896);
        Glyphs.CHECK.center(g, cx, cy - 26.0F, 12.0F, -1);
        PhoneSkin.fit(g, skin.tr("isaacphone.camera.use"), cx, cy - 9.0F, room - 6, -1, false);
        Ui.circle(g, cx, cy + 22.0F, 11.0F, 1090519039);
        Glyphs.FLIP.center(g, cx, cy + 22.0F, 12.0F, -1);
        PhoneSkin.fit(g, skin.tr("isaacphone.camera.retake"), cx, cy + 37.0F, room - 6, -570425345, false);
        PhoneSkin.fit(g, skin.tr("isaacphone.camera.review_hint"), vx + vw / 2.0F, vy + vh - 12, vw - 12, -419430401, true);
    }

    private static void shutterFlash(GuiGraphics g, int width, int height, long now) {
        long t = now - shotAt;
        if (t >= 0L && t <= 320L) {
            if (t < 90L) {
                g.fill(0, 0, width, height, Ui.alpha(-16777216, 0.6F * (1.0F - (float)t / 90.0F)));
            }

            if (shotFlash) {
                g.fill(0, 0, width, height, Ui.alpha(-1, 0.9F * (1.0F - (float)t / 320.0F)));
            }
        }
    }

    public static void reset() {
        close(false);
        last = null;
    }

    private Camera() {
    }
}
