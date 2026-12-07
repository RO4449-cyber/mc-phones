package com.isacc.phone.client;

import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.FacePacket;
import com.isacc.phone.net.Net;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

public final class Faces {
    private static final int EVERY = 200;
    private static final long GAP = 32000L;
    private static int clock;
    private static int sent;
    private static long sentAt;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && PhoneClient.synced && ++clock % 200 == 60) {
            byte[] png = capture(Ui.skin(mc.player.getUUID()));
            if (png != null && png.length <= 16384) {
                int hash = Arrays.hashCode(png);
                long now = Util.getMillis();
                if (hash != sent && (sentAt <= 0L || now - sentAt >= 32000L)) {
                    sent = hash;
                    sentAt = now;
                    Net.toServer(new FacePacket(png));
                }
            }
        }
    }

    @Nullable
    private static byte[] capture(Identifier skin) {
        Minecraft mc = Minecraft.getInstance();
        NativeImage full = null;
        boolean closeFull = false;
        try {
            AbstractTexture texture = mc.getTextureManager().getTexture(skin);
            if (texture instanceof DynamicTexture dyn && dyn.getPixels() != null) {
                full = dyn.getPixels();
            } else {
                Optional<Resource> res = mc.getResourceManager().getResource(skin);
                if (res.isPresent()) {
                    try (InputStream in = res.get().open()) {
                        full = NativeImage.read(in);
                        closeFull = true;
                    }
                }
            }
            if (full == null) {
                return null;
            }
            int w = full.getWidth();
            int h = full.getHeight();
            if (w < 64 || w > 4096 || h < w / 2) {
                return null;
            }
            int scale = w / 64;
            int side = scale >= 4 ? 32 : (scale >= 2 ? 16 : 8);
            BufferedImage face = new BufferedImage(side * 2, side, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    int sx = x * 8 * scale / side;
                    int sy = 8 * scale + y * 8 * scale / side;
                    face.setRGB(x, y, full.getPixel(8 * scale + sx, sy));
                    face.setRGB(side + x, y, full.getPixel(40 * scale + sx, sy));
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(face, "png", out);
            return out.toByteArray();
        } catch (RuntimeException | IOException var16) {
            return null;
        } finally {
            if (closeFull && full != null) {
                full.close();
            }
        }
    }

    public static void reset() {
        clock = 0;
        sent = 0;
        sentAt = 0L;
    }

    private Faces() {
    }
}
