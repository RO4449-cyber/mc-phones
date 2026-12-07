package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.Glyph;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.CallPacket;
import com.isacc.phone.net.FramePacket;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.PeerPacket;
import com.isacc.phone.server.Calls;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

public final class Video {
    public static final int OFF = 0;
    public static final int FRONT = 1;
    public static final int BACK = 2;
    public static final Glyph[] REACTIONS = new Glyph[]{Glyphs.HEART, Glyphs.THUMB, Glyphs.SMILE, Glyphs.SPARKLE, Glyphs.FLAME, Glyphs.STAR};
    public static final int[] REACTION_COLORS = new int[]{-45715, -15043, -10742, -7351297, -34278, -8090};
    private static final int SEND_W = 224;
    private static final int SEND_H = 126;
    private static final long BACKDROP_GAP = 1500L;
    private static final long POP_MS = 1900L;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "isaacphone-video");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<Integer, Video.Feed> FEEDS = new HashMap<>();
    private static final Map<Integer, Integer> POSES = new HashMap<>();
    private static final Map<UUID, RemotePlayer> PUPPETS = new HashMap<>();
    private static final List<Video.Pop> POPS = new ArrayList<>();
    private static int mine;
    private static boolean wanted;
    private static long askedAt;
    private static long frameAt;
    private static long backdropAt;
    private static boolean busy;
    private static final Identifier SELF_VIEW_ID = IsaacPhone.id("video/self_view");
    private static final Identifier SELF_SOFT_ID = IsaacPhone.id("video/self_soft");
    @Nullable
    private static DynamicTexture selfView;
    @Nullable
    private static DynamicTexture selfSoft;
    @Nullable
    private static ClientLevel puppetLevel;
    private static boolean drawing;

    public static int mine() {
        return mine;
    }

    public static boolean on() {
        return mine != 0;
    }

    public static void set(int mode) {
        if (mode != 0 && !PhoneClient.video) {
            PhoneClient.notice("isaacphone.notice.video_off");
        } else {
            mine = mode;
            askedAt = Util.getMillis();
            frameAt = 0L;
            backdropAt = 0L;
            PhoneClient.act(ActionPacket.Op.VIDEO, String.valueOf(mode));
            if (mode == 0) {
                release();
            }
        }
    }

    public static void toggle() {
        set(mine == 0 ? 1 : 0);
    }

    public static void flip() {
        if (mine != 0) {
            set(mine == 1 ? 2 : 1);
        }
    }

    public static void dialed() {
        wanted = PhoneClient.video;
    }

    public static boolean layout(PhoneClient.CallView call) {
        if (call.active() && call.state() != Calls.State.RECORDING) {
            if (mine != 0) {
                return true;
            } else {
                for (CallPacket.Member m : call.members()) {
                    if (m.video() != 0) {
                        return true;
                    }
                }

                return false;
            }
        } else {
            return false;
        }
    }

    @Nullable
    public static CallPacket.Member showing(PhoneClient.CallView call) {
        for (CallPacket.Member m : call.members()) {
            if (m.video() != 0 && !m.ringing()) {
                return m;
            }
        }

        return null;
    }

    public static void call(PhoneClient.CallView old, PhoneClient.CallView now) {
        if (!now.active()) {
            if (mine != 0 || !FEEDS.isEmpty()) {
                forget();
            }

            wanted = false;
        } else {
            if (wanted && (now.state() == Calls.State.OUTGOING || now.state() == Calls.State.LIVE) && mine == 0) {
                wanted = false;
                set(1);
            }

            if (Util.getMillis() - askedAt > 1500L && now.video() != mine && (now.state() == Calls.State.LIVE || now.state() == Calls.State.OUTGOING)) {
                mine = now.video();
                if (mine == 0) {
                    release();
                }
            }

            List<Integer> keep = new ArrayList<>();

            for (CallPacket.Member m : now.members()) {
                if (m.video() != 0 && m.slot() >= 0) {
                    keep.add(m.slot());
                }
            }

            Iterator<Entry<Integer, Video.Feed>> it = FEEDS.entrySet().iterator();

            while (it.hasNext()) {
                Entry<Integer, Video.Feed> e = it.next();
                if (!keep.contains(e.getKey())) {
                    drop(e.getValue());
                    it.remove();
                }
            }
        }
    }

    public static void answered(PhoneClient.CallView call) {
        CallPacket.Member caller = showing(call);
        if (caller != null && PhoneClient.video) {
            wanted = true;
        }
    }

    public static void react(int kind) {
        PhoneClient.CallView call = PhoneClient.call;
        if (call.state() == Calls.State.LIVE && kind >= 0 && kind < REACTIONS.length) {
            PhoneClient.act(ActionPacket.Op.REACT, String.valueOf(kind));
            pop(call.slot(), kind);
        }
    }

    private static void pop(int slot, int kind) {
        long now = Util.getMillis();

        for (int i = 0; i < 4; i++) {
            POPS.add(new Video.Pop(slot, kind, now + i * 110L, (float)(Math.random() * 2.0 - 1.0), 0.8F + (float)Math.random() * 0.5F));
        }

        Tones.react();
    }

    public static void feed(int slot, int kind, byte[] data) {
        WORK.execute(() -> {
            NativeImage image = Photos.decode(data, 400);
            if (image != null) {
                Minecraft.getInstance().execute(() -> show(slot, kind, image));
            }
        });
    }

    private static void show(int slot, int kind, NativeImage image) {
        if (!PhoneClient.call.active()) {
            image.close();
        } else {
            Video.Feed feed = FEEDS.computeIfAbsent(slot, Video.Feed::new);
            boolean back = kind == 0;
            DynamicTexture texture = back ? feed.frame : feed.backdrop;
            NativeImage pixels = texture == null ? null : texture.getPixels();
            if (texture != null && pixels != null && pixels.getWidth() == image.getWidth() && pixels.getHeight() == image.getHeight()) {
                pixels.copyFrom(image);
                texture.upload();
                image.close();
            } else {
                DynamicTexture made = new DynamicTexture(() -> "isaacphone_video", image);
                Minecraft.getInstance().getTextureManager().register(back ? feed.frameId() : feed.backdropId(), made);
                if (back) {
                    feed.frame = made;
                } else {
                    feed.backdrop = made;
                }
            }

            if (back) {
                feed.frameAt = Util.getMillis();
            } else {
                feed.backdropAt = Util.getMillis();
            }
        }
    }

    public static void peer(int slot, int kind, int value) {
        if (kind == 0) {
            POSES.put(slot, value);
        } else if (kind == 1 && value >= 0 && value < REACTIONS.length) {
            pop(slot, value);
        }
    }

    public static void tick() {
        long now = Util.getMillis();
        POPS.removeIf(p -> now - p.at() > 1900L);
        if (mine != 0 && !PhoneClient.call.active()) {
            forget();
        }
    }

    public static void afterLevel() {
        if (!CameraFx.shaderPack()) {
            capture();
        }
    }

    public static void late() {
        if (CameraFx.shaderPack()) {
            capture();
        }
    }

    private static void capture() {
        if (mine != 0 && PhoneClient.call.active() && !busy) {
            long now = Util.getMillis();
            boolean sendBack = mine == 2 && now - frameAt >= 1000L / Math.max(1, PhoneClient.videoFps);
            boolean sendSoft = mine == 1 && now - backdropAt >= 1500L;
            if (!sendBack && !sendSoft) {
                return;
            }
            if (sendBack) {
                frameAt = now;
            } else {
                backdropAt = now;
            }
            busy = true;
            Minecraft mc = Minecraft.getInstance();
            int kind = sendBack ? 0 : 1;
            int outW = sendBack ? SEND_W : 48;
            int outH = sendBack ? SEND_H : 27;
            int limit = PhoneClient.videoKB * 1024;
            Screenshot.takeScreenshot(mc.getMainRenderTarget(), full -> WORK.execute(() -> {
                byte[] bytes = null;
                NativeImage preview = null;
                try {
                    BufferedImage out = downsample(full, outW, outH);
                    preview = Photos.toNative(out);
                    for (float quality : new float[]{0.72F, 0.6F, 0.45F, 0.3F}) {
                        byte[] encoded = Photos.jpeg(out, quality);
                        if (encoded.length <= limit) {
                            bytes = encoded;
                            break;
                        }
                    }
                } catch (RuntimeException | IOException var9) {
                    IsaacPhone.LOG.debug("Couldn't encode a video frame", var9);
                } finally {
                    full.close();
                }
                byte[] sentBytes = bytes;
                NativeImage localPreview = preview;
                mc.execute(() -> {
                    busy = false;
                    if (localPreview != null && mine != 0 && PhoneClient.call.active()) {
                        if (kind == 0) {
                            selfView = updateSelf(selfView, SELF_VIEW_ID, localPreview);
                        } else {
                            selfSoft = updateSelf(selfSoft, SELF_SOFT_ID, localPreview);
                        }
                    } else if (localPreview != null) {
                        localPreview.close();
                    }
                    if (sentBytes != null && mine != 0 && PhoneClient.call.active()) {
                        Net.toServer(new FramePacket(kind, sentBytes));
                    }
                });
            }));
        }
    }

    private static DynamicTexture updateSelf(@Nullable DynamicTexture existing, Identifier id, NativeImage image) {
        if (existing != null && existing.getPixels() != null
            && existing.getPixels().getWidth() == image.getWidth()
            && existing.getPixels().getHeight() == image.getHeight()) {
            existing.setPixels(image);
            existing.upload();
            return existing;
        }
        DynamicTexture made = new DynamicTexture(() -> "isaacphone_self_video", image);
        Minecraft.getInstance().getTextureManager().register(id, made);
        return made;
    }

    private static BufferedImage downsample(NativeImage full, int outW, int outH) {
        int fw = full.getWidth();
        int fh = full.getHeight();
        int cw = Math.min(fw, fh * 16 / 9);
        int ch = cw * 9 / 16;
        int x0 = (fw - cw) / 2;
        int y0 = (fh - ch) / 2;
        BufferedImage out = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_RGB);
        int[] data = ((DataBufferInt)out.getRaster().getDataBuffer()).getData();
        for (int y = 0; y < outH; y++) {
            int sy = y0 + y * ch / outH;
            for (int x = 0; x < outW; x++) {
                int sx = x0 + x * cw / outW;
                data[y * outW + x] = full.getPixel(sx, sy) & 0xFFFFFF;
            }
        }
        return out;
    }

    public static void tile(GuiGraphics g, CallPacket.Member m, float x0, float y0, float x1, float y1, float r, boolean talking, long now) {
        Video.Feed feed = FEEDS.get(m.slot());
        if (m.video() == 2) {
            if (feed != null && feed.frame != null && feed.frame.getPixels() != null) {
                NativeImage px = feed.frame.getPixels();
                framed(g, new Pictures.Slot(feed.frameId(), px.getWidth(), px.getHeight()), x0, y0, x1, y1, r);
            } else {
                waiting(g, m, x0, y0, x1, y1, r, now);
            }
        } else {
            if (feed != null && feed.backdrop != null && feed.backdrop.getPixels() != null) {
                NativeImage px = feed.backdrop.getPixels();
                Ui.picture(g, new Pictures.Slot(feed.backdropId(), px.getWidth(), px.getHeight()), x0, y0, x1, y1, r);
                Ui.round(g, x0, y0, x1, y1, r, 805306368);
            } else {
                backdrop(g, m.number(), x0, y0, x1, y1, r);
            }

            if (m.id() != null) {
                puppet(g, m.id(), PhoneClient.name(m.number(), m.label()), POSES.get(m.slot()), x0, y0, x1, y1, talking, now);
            } else {
                stranger(g, m, x0, y0, x1, y1);
            }
        }

        pops(g, m.slot(), x0, y0, x1, y1, now);
    }

    public static void self(GuiGraphics g, float x0, float y0, float x1, float y1, float r, int slot, long now) {
        Minecraft mc = Minecraft.getInstance();
        if (mine == 2 && selfView != null && selfView.getPixels() != null) {
            NativeImage px = selfView.getPixels();
            Ui.picture(g, new Pictures.Slot(SELF_VIEW_ID, px.getWidth(), px.getHeight()), x0, y0, x1, y1, r);
        } else {
            if (selfSoft != null && selfSoft.getPixels() != null) {
                NativeImage px = selfSoft.getPixels();
                Ui.picture(g, new Pictures.Slot(SELF_SOFT_ID, px.getWidth(), px.getHeight()), x0, y0, x1, y1, r);
                Ui.round(g, x0, y0, x1, y1, r, 805306368);
            } else {
                backdrop(g, PhoneClient.number, x0, y0, x1, y1, r);
            }

            if (mc.player != null) {
                puppet(g, mc.player, null, x0, y0, x1, y1, false, now);
            }
        }

        pops(g, slot, x0, y0, x1, y1, now);
    }

    private static void framed(GuiGraphics g, Pictures.Slot slot, float x0, float y0, float x1, float y1, float r) {
        float ratio = (float)slot.width() / Math.max(1, slot.height());
        float box = (x1 - x0) / Math.max(1.0F, y1 - y0);
        Ui.picture(g, slot, x0, y0, x1, y1, r);
        if (!(Math.abs(box - ratio) / ratio < 0.35F)) {
            Ui.round(g, x0, y0, x1, y1, r, -1728053248);
            float dw = x1 - x0;
            float dh = dw / ratio;
            if (dh > y1 - y0) {
                dh = y1 - y0;
                dw = dh * ratio;
            }

            float cx = (x0 + x1) / 2.0F;
            float cy = (y0 + y1) / 2.0F;
            Ui.picture(g, slot, cx - dw / 2.0F, cy - dh / 2.0F, cx + dw / 2.0F, cy + dh / 2.0F, Math.min(r, 4.0F));
        }
    }

    private static void waiting(GuiGraphics g, CallPacket.Member m, float x0, float y0, float x1, float y1, float r, long now) {
        backdrop(g, m.number(), x0, y0, x1, y1, r);
        float phase = (float)(now % 1200L) / 1200.0F;
        float cx = (x0 + x1) / 2.0F;
        float cy = (y0 + y1) / 2.0F;

        for (int i = 0; i < 3; i++) {
            float a = 0.35F + 0.65F * (float)Math.max(0.0, Math.sin((phase - i * 0.15F) * Math.PI * 2.0));
            Ui.circle(g, cx - 6.0F + i * 6, cy, 1.8F, Ui.alpha(-1, a));
        }
    }

    private static void stranger(GuiGraphics g, CallPacket.Member m, float x0, float y0, float x1, float y1) {
        int size = Math.round(Math.min(56.0F, Math.min(x1 - x0, y1 - y0) * 0.34F));
        String name = m.number().isEmpty() ? "" : PhoneClient.name(m.number(), m.label());
        Skins.current().threadAvatar(g, m.number(), null, name, Math.round((x0 + x1 - size) / 2.0F), Math.round((y0 + y1 - size) / 2.0F), size, -16250870);
    }

    private static void backdrop(GuiGraphics g, String number, float x0, float y0, float x1, float y1, float r) {
        int hue = Math.floorMod(number.hashCode() * 31, 360);
        Ui.roundGradient(g, x0, y0, x1, y1, r, Ui.hsl(hue, 0.32F, 0.3F), Ui.hsl(hue + 30, 0.4F, 0.12F));
    }

    private static void puppet(GuiGraphics g, UUID id, String name, @Nullable Integer pose, float x0, float y0, float x1, float y1, boolean talking, long now) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != null) {
            if (level.getPlayerByUUID(id) instanceof AbstractClientPlayer player) {
                puppet(g, player, null, x0, y0, x1, y1, talking, now);
            } else if (mc.getConnection() != null && mc.getConnection().getPlayerInfo(id) != null) {
                if (puppetLevel != level) {
                    PUPPETS.clear();
                    puppetLevel = level;
                }

                RemotePlayer fake = PUPPETS.computeIfAbsent(id, k -> new RemotePlayer(level, new GameProfile(id, name)));
                puppet(g, fake, pose, x0, y0, x1, y1, talking, now);
            }
        }
    }

    private static void puppet(
        GuiGraphics g, AbstractClientPlayer player, @Nullable Integer pose, float x0, float y0, float x1, float y1, boolean talking, long now
    ) {
        float h = y1 - y0;
        float w = x1 - x0;
        float turn;
        float pitch;
        boolean crouch;
        if (pose != null) {
            turn = PeerPacket.turn(pose);
            pitch = PeerPacket.pitch(pose);
            crouch = (PeerPacket.flags(pose) & 1) != 0;
        } else {
            turn = Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot);
            pitch = player.getXRot();
            crouch = player.isCrouching();
        }

        pitch = Mth.clamp(pitch, -35.0F, 40.0F);
        turn = Mth.clamp(turn, -45.0F, 45.0F);
        if (talking) {
            pitch += (float)Math.sin(now / 85.0) * 3.5F;
        }

        float body = player.yBodyRot;
        float bodyO = player.yBodyRotO;
        float yaw = player.getYRot();
        float yawO = player.yRotO;
        float xRot = player.getXRot();
        float xRotO = player.xRotO;
        float head = player.yHeadRot;
        float headO = player.yHeadRotO;
        float scale = Math.min(h / 1.45F, w / 0.95F);
        float eye = y0 + Math.min(h * 0.4F, scale * 0.55F) + (crouch ? scale * 0.3F : 0.0F);
        int feet = Math.round(eye + scale * player.getEyeHeight(player.getPose()));
        float sway = (float)Math.sin(now / 1400.0) * 1.6F;
        int left = Math.round(x0);
        int top = Math.round(y0);
        int right = Math.round(x1);
        int bottom = Math.round(y1);
        g.enableScissor(left, top, right, bottom);
        drawing = true;

        try {
            player.yBodyRot = 180.0F;
            player.yBodyRotO = 180.0F;
            player.setYRot(180.0F + turn);
            player.yRotO = player.getYRot();
            player.setXRot(pitch);
            player.xRotO = pitch;
            player.yHeadRot = 180.0F + turn;
            player.yHeadRotO = player.yHeadRot;
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, left, top, right, bottom, Math.round(scale), 0.0625F, (x0 + x1) / 2.0F, (y0 + y1) / 2.0F, player
            );
        } finally {
            drawing = false;
            player.yBodyRot = body;
            player.yBodyRotO = bodyO;
            player.setYRot(yaw);
            player.yRotO = yawO;
            player.setXRot(xRot);
            player.xRotO = xRotO;
            player.yHeadRot = head;
            player.yHeadRotO = headO;
            g.disableScissor();
        }
    }

    public static boolean drawing() {
        return drawing;
    }

    private static void pops(GuiGraphics g, int slot, float x0, float y0, float x1, float y1, long now) {
        for (Video.Pop p : POPS) {
            if (p.slot() == slot && now >= p.at()) {
                float t = (float)(now - p.at()) / 1900.0F;
                float base = y1 - Math.max(14.0F, (y1 - y0) * 0.3F);
                float rise = t * (base - y0) * 0.85F;
                float cx = (x0 + x1) / 2.0F + p.drift() * (x1 - x0) * 0.28F + (float)Math.sin(t * 9.0F + p.drift() * 3.0F) * 3.0F;
                float cy = base - rise;
                float grow = Math.min(1.0F, t * 6.0F);
                float size = (8.0F + 6.0F * p.size()) * (0.6F + 0.4F * grow);
                float fade = t < 0.7F ? 1.0F : 1.0F - (t - 0.7F) / 0.3F;
                if (!(cy < y0 + 4.0F)) {
                    Ui.glow(g, cx, cy, size * 0.35F, size * 0.5F, Ui.alpha(REACTION_COLORS[p.kind()], 0.35F * fade));
                    REACTIONS[p.kind()].center(g, cx, cy, size, Ui.alpha(REACTION_COLORS[p.kind()], fade));
                }
            }
        }
    }

    public static boolean hideNameTag() {
        return drawing || Camera.active();
    }

    private static void drop(Video.Feed feed) {
        Minecraft mc = Minecraft.getInstance();
        if (feed.frame != null) {
            mc.getTextureManager().release(feed.frameId());
        }

        if (feed.backdrop != null) {
            mc.getTextureManager().release(feed.backdropId());
        }
    }

    private static void release() {
        Minecraft mc = Minecraft.getInstance();
        if (selfView != null) {
            mc.getTextureManager().release(SELF_VIEW_ID);
            selfView = null;
        }
        if (selfSoft != null) {
            mc.getTextureManager().release(SELF_SOFT_ID);
            selfSoft = null;
        }
    }

    private static void forget() {
        mine = 0;

        for (Video.Feed feed : FEEDS.values()) {
            drop(feed);
        }

        FEEDS.clear();
        POSES.clear();
        POPS.clear();
        release();
    }

    public static void reset() {
        forget();
        wanted = false;
        PUPPETS.clear();
        puppetLevel = null;
    }

    private Video() {
    }

    private static final class Feed {
        final int slot;
        @Nullable
        DynamicTexture frame;
        @Nullable
        DynamicTexture backdrop;
        long frameAt;
        long backdropAt;

        Feed(int slot) {
            this.slot = slot;
        }

        Identifier frameId() {
            return IsaacPhone.id("video/frame_" + this.slot);
        }

        Identifier backdropId() {
            return IsaacPhone.id("video/backdrop_" + this.slot);
        }
    }

    private record Pop(int slot, int kind, long at, float drift, float size) {
    }
}
