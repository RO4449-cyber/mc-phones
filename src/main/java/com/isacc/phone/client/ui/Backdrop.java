package com.isacc.phone.client.ui;

import com.isacc.phone.IsaacPhone;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class Backdrop {
    private static final int KEEP = 24;
    private static final Map<String, Backdrop.Entry> CACHE = new LinkedHashMap<>(16, 0.75F, true);

    public static void draw(GuiGraphics g, String key, int x, int y, int w, int h, float radius, Backdrop.Painter painter) {
        int k = Ui.scale();
        int pw = Math.max(1, w * k);
        int ph = Math.max(1, h * k);
        int pr = Math.round(radius * k);
        Backdrop.Entry entry = CACHE.get(key);
        if (entry == null || entry.w != pw || entry.h != ph || entry.radius != pr) {
            if (entry != null) {
                Minecraft.getInstance().getTextureManager().release(entry.location);
            }

            entry = bake(key, pw, ph, pr, painter);
            CACHE.put(key, entry);
            trim();
        }

        g.blit(RenderPipelines.GUI_TEXTURED, entry.location, x, y, 0.0F, 0.0F, w, h, pw, ph, pw, ph);
    }

    private static boolean outside(int px, int py, int w, int h, int r) {
        if (r <= 0) {
            return false;
        } else {
            int cx = px < r ? r : (px >= w - r ? w - r : -1);
            int cy = py < r ? r : (py >= h - r ? h - r : -1);
            if (cx >= 0 && cy >= 0) {
                float dx = px + 0.5F - cx;
                float dy = py + 0.5F - cy;
                return dx * dx + dy * dy > r * r;
            } else {
                return false;
            }
        }
    }

    private static Backdrop.Entry bake(String key, int w, int h, int radius, Backdrop.Painter painter) {
        NativeImage image = new NativeImage(w, h, false);
        Random noise = new Random(key.hashCode());

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                if (outside(px, py, w, h, radius)) {
                    image.setPixelABGR(px, py, 0);
                } else {
                    int c = painter.color(px + 0.5F, py + 0.5F, w, h);
                    int d = noise.nextInt(3) - 1;
                    int r = clamp((c >> 16 & 0xFF) + d);
                    int gr = clamp((c >> 8 & 0xFF) + d);
                    int b = clamp((c & 0xFF) + d);
                    image.setPixelABGR(px, py, 0xFF000000 | b << 16 | gr << 8 | r);
                }
            }
        }

        Identifier location = IsaacPhone.id("backdrop/" + key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_"));
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(() -> "isaacphone_backdrop", image));
        return new Backdrop.Entry(location, w, h, radius);
    }

    private static void trim() {
        Iterator<Map.Entry<String, Backdrop.Entry>> it = CACHE.entrySet().iterator();

        while (CACHE.size() > 24 && it.hasNext()) {
            Map.Entry<String, Backdrop.Entry> oldest = it.next();
            Minecraft.getInstance().getTextureManager().release(oldest.getValue().location);
            it.remove();
        }
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public static int glow(int base, float x, float y, float cx, float cy, float radius, int color, float strength) {
        float dx = x - cx;
        float dy = y - cy;
        float t = (float)Math.exp(-(dx * dx + dy * dy) / (radius * radius) * 2.2F) * strength;
        return screen(base, color, t);
    }

    public static int screen(int base, int color, float t) {
        int out = -16777216;

        for (int shift = 0; shift <= 16; shift += 8) {
            float a = (base >> shift & 0xFF) / 255.0F;
            float b = (color >> shift & 0xFF) / 255.0F * Math.max(0.0F, Math.min(1.0F, t));
            out |= Math.round((1.0F - (1.0F - a) * (1.0F - b)) * 255.0F) << shift;
        }

        return out;
    }

    private Backdrop() {
    }

    private record Entry(Identifier location, int w, int h, int radius) {
    }

    public interface Painter {
        int color(float var1, float var2, int var3, int var4);
    }
}
