package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class Ink {
    public static final Ink ICONS = new Ink("icons", IsaacPhone.id("font/phone-icons.ttf"));
    public static final Ink CLOCK = new Ink("clock", IsaacPhone.id("font/space-grotesk-medium.ttf"));
    private final String name;
    private final Identifier file;
    private final Map<Long, Ink.Mark> marks = new HashMap<>();
    @Nullable
    private STBTTFontinfo info;
    @Nullable
    private ByteBuffer data;
    private int ascent;
    private int descent;

    private Ink(String name, Identifier file) {
        this.name = name;
        this.file = file;
    }

    public static void reload(ResourceManager resources) {
        ICONS.load(resources);
        CLOCK.load(resources);
    }

    private void load(ResourceManager resources) {
        this.close();

        byte[] bytes;
        try (InputStream in = resources.open(this.file)) {
            bytes = in.readAllBytes();
        } catch (IOException var13) {
            IsaacPhone.LOG.warn("Couldn't load {}, the phone will draw it the old way", this.file, var13);
            return;
        }

        ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
        buffer.put(bytes).flip();
        STBTTFontinfo font = STBTTFontinfo.malloc();
        if (!STBTruetype.stbtt_InitFont(font, buffer)) {
            font.free();
            MemoryUtil.memFree(buffer);
            IsaacPhone.LOG.warn("{} isn't a TrueType font", this.file);
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            try {
                IntBuffer a = stack.mallocInt(1);
                IntBuffer d = stack.mallocInt(1);
                IntBuffer gap = stack.mallocInt(1);
                STBTruetype.stbtt_GetFontVMetrics(font, a, d, gap);
                this.ascent = a.get(0);
                this.descent = d.get(0);
            } catch (Throwable var11) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var9) {
                        var11.addSuppressed(var9);
                    }
                }

                throw var11;
            }

            if (stack != null) {
                stack.close();
            }

            this.info = font;
            this.data = buffer;
        }
    }

    private void close() {
        for (Ink.Mark m : this.marks.values()) {
            if (m.id() != null) {
                Minecraft.getInstance().getTextureManager().release(m.id());
            }
        }

        this.marks.clear();
        if (this.info != null) {
            this.info.free();
        }

        if (this.data != null) {
            MemoryUtil.memFree(this.data);
        }

        this.info = null;
        this.data = null;
    }

    public boolean has(int c) {
        return this.info != null && STBTruetype.stbtt_FindGlyphIndex(this.info, c) != 0;
    }

    public float em(float pixels) {
        return this.info == null ? 0.0F : STBTruetype.stbtt_ScaleForMappingEmToPixels(this.info, pixels);
    }

    public float advance(int c, float scale) {
        if (this.info == null) {
            return 0.0F;
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            float var6;
            try {
                IntBuffer advance = stack.mallocInt(1);
                IntBuffer left = stack.mallocInt(1);
                STBTruetype.stbtt_GetCodepointHMetrics(this.info, c, advance, left);
                var6 = advance.get(0) * scale;
            } catch (Throwable var8) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                    }
                }

                throw var8;
            }

            if (stack != null) {
                stack.close();
            }

            return var6;
        }
    }

    public int height(int c) {
        if (this.info == null) {
            return 0;
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            int var7;
            try {
                IntBuffer x0 = stack.mallocInt(1);
                IntBuffer y0 = stack.mallocInt(1);
                IntBuffer x1 = stack.mallocInt(1);
                IntBuffer y1 = stack.mallocInt(1);
                STBTruetype.stbtt_GetCodepointBox(this.info, c, x0, y0, x1, y1);
                var7 = y1.get(0) - y0.get(0);
            } catch (Throwable var9) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                    }
                }

                throw var9;
            }

            if (stack != null) {
                stack.close();
            }

            return var7;
        }
    }

    public void square(GuiGraphics g, int c, float x, float y, float size, int color) {
        if (this.info != null) {
            int k = scale();
            float px = size * k;
            float scale = this.em(px);
            float box = (this.ascent - this.descent) * scale;
            float baseline = y * k + (px - box) / 2.0F + this.ascent * scale;
            float left = x * k + (px - this.advance(c, scale)) / 2.0F;
            this.draw(g, c, Math.round(px), scale, left, baseline, color);
        }
    }

    public void text(GuiGraphics g, int c, float x, float baseline, float scale, int color) {
        int k = scale();
        this.draw(g, c, 1073741824 | Math.round(scale * k * 65536.0F), scale * k, x * k, baseline * k, color);
    }

    private void draw(GuiGraphics g, int c, int key, float scale, float x, float baseline, int color) {
        Ink.Mark mark = this.marks.computeIfAbsent((long)c << 32 | key & 4294967295L, kx -> this.bake(c, scale));
        if (mark.id() != null) {
            int k = scale();
            int x0 = Math.round(x) + mark.x();
            int y0 = Math.round(baseline) + mark.y();
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);
            g.blit(RenderPipelines.GUI_TEXTURED, mark.id(), x0, y0, 0.0F, 0.0F, mark.w(), mark.h(), mark.w(), mark.h(), color);
            g.pose().popMatrix();
        }
    }

    private Ink.Mark bake(int c, float scale) {
        if (this.info == null) {
            return new Ink.Mark(null, 0, 0, 0, 0);
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            Ink.Mark var18;
            label66: {
                Ink.Mark bw;
                try {
                    IntBuffer w = stack.mallocInt(1);
                    IntBuffer h = stack.mallocInt(1);
                    IntBuffer xo = stack.mallocInt(1);
                    IntBuffer yo = stack.mallocInt(1);
                    ByteBuffer bitmap = STBTruetype.stbtt_GetCodepointBitmap(this.info, scale, scale, c, w, h, xo, yo);
                    if (bitmap != null && w.get(0) > 0 && h.get(0) > 0) {
                        int bwx = w.get(0);
                        int bh = h.get(0);
                        NativeImage image = new NativeImage(Format.RGBA, bwx, bh, false);

                        for (int y = 0; y < bh; y++) {
                            for (int x = 0; x < bwx; x++) {
                                image.setPixelABGR(x, y, (bitmap.get(y * bwx + x) & 255) << 24 | 16777215);
                            }
                        }

                        STBTruetype.stbtt_FreeBitmap(bitmap);
                        Identifier id = IsaacPhone.id("ink/" + this.name + "/" + c + "_" + this.marks.size());
                        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "isaacphone_" + this.name, image));
                        var18 = new Ink.Mark(id, bwx, bh, xo.get(0), yo.get(0));
                        break label66;
                    }

                    bw = new Ink.Mark(null, 0, 0, 0, 0);
                } catch (Throwable var15) {
                    if (stack != null) {
                        try {
                            stack.close();
                        } catch (Throwable var14) {
                            var15.addSuppressed(var14);
                        }
                    }

                    throw var15;
                }

                if (stack != null) {
                    stack.close();
                }

                return bw;
            }

            if (stack != null) {
                stack.close();
            }

            return var18;
        }
    }

    private static int scale() {
        return (int)Math.max(1L, Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
    }

    private record Mark(@Nullable Identifier id, int w, int h, int x, int y) {
    }
}
