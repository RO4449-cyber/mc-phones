package com.isacc.phone.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class Photos {
    public static final int PHOTO = 160;
    public static final int POST = 512;
    public static final int THUMB = 96;
    private static final long PIXELS = 80000000L;
    private static final ExecutorService WORK = Executors.newFixedThreadPool(2, r -> {
        Thread thread = new Thread(r, "isaacphone-photos");
        thread.setDaemon(true);
        return thread;
    });

    public static CompletableFuture<NativeImage> thumbnail(Path path) {
        return CompletableFuture.supplyAsync(() -> {
            BufferedImage image = read(path, 96);
            return image == null ? null : toNative(square(image, 96));
        }, WORK);
    }

    public static CompletableFuture<Photos.Prepared> prepare(Path path, boolean photo, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            BufferedImage image = read(path, photo ? 160 : 512);
            if (image == null) {
                return null;
            } else {
                BufferedImage shaped = photo ? square(image, 160) : fit(image, 512);

                try {
                    byte[] bytes = shrink(shaped, limit);
                    return bytes == null ? null : new Photos.Prepared(bytes, toNative(shaped));
                } catch (IOException var6) {
                    return null;
                }
            }
        }, WORK);
    }

    public static List<Path> screenshots() {
        Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        if (!Files.isDirectory(dir)) {
            return List.of();
        } else {
            try {
                List var2;
                try (Stream<Path> files = Files.list(dir)) {
                    var2 = files.filter(Photos::supported).sorted(Comparator.comparingLong(Photos::modified).reversed()).limit(60L).toList();
                }

                return var2;
            } catch (IOException var6) {
                return List.of();
            }
        }
    }

    public static boolean supported(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return Files.isRegularFile(path) && (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"));
    }

    private static long modified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException var2) {
            return 0L;
        }
    }

    @Nullable
    public static BufferedImage read(Path path, int side) {
        try {
            BufferedImage var3;
            try (ImageInputStream in = ImageIO.createImageInputStream(path.toFile())) {
                var3 = read(in, side, Integer.MAX_VALUE);
            }

            return var3;
        } catch (RuntimeException | IOException var7) {
            return null;
        }
    }

    @Nullable
    private static BufferedImage read(@Nullable ImageInputStream in, int side, int most) throws IOException {
        if (in == null) {
            return null;
        } else {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return null;
            } else {
                ImageReader reader = readers.next();

                Object step;
                try {
                    reader.setInput(in, true, true);
                    int w = reader.getWidth(0);
                    int h = reader.getHeight(0);
                    if (w >= 1 && h >= 1 && w <= most && h <= most && (long)w * h <= 80000000L) {
                        int stepx = Math.max(1, Math.max(w, h) / (side * 2));
                        ImageReadParam param = reader.getDefaultReadParam();
                        param.setSourceSubsampling(stepx, stepx, 0, 0);
                        return reader.read(0, param);
                    }

                    step = null;
                } finally {
                    reader.dispose();
                }

                return (BufferedImage)step;
            }
        }
    }

    public static BufferedImage square(BufferedImage src, int side) {
        int size = Math.min(src.getWidth(), src.getHeight());
        BufferedImage cut = src.getSubimage((src.getWidth() - size) / 2, (src.getHeight() - size) / 2, size, size);
        return scale(cut, Math.min(side, size), Math.min(side, size));
    }

    public static BufferedImage fit(BufferedImage src, int side) {
        int w = src.getWidth();
        int h = src.getHeight();
        float s = Math.min(1.0F, (float)side / Math.max(w, h));
        return scale(src, Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)));
    }

    private static BufferedImage scale(BufferedImage src, int w, int h) {
        BufferedImage current = flat(src);
        int cw = current.getWidth();

        int ch;
        for (ch = current.getHeight(); cw / 2 >= w && ch / 2 >= h; current = draw(current, cw, ch, RenderingHints.VALUE_INTERPOLATION_BILINEAR)) {
            cw /= 2;
            ch /= 2;
        }

        return cw == w && ch == h ? current : draw(current, w, h, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    private static BufferedImage flat(BufferedImage src) {
        if (src.getType() == 1) {
            return src;
        } else {
            BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), 1);
            Graphics2D g = out.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.drawImage(src, 0, 0, null);
            g.dispose();
            return out;
        }
    }

    private static BufferedImage draw(BufferedImage src, int w, int h, Object hint) {
        BufferedImage out = new BufferedImage(w, h, 1);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    public static byte[] jpeg(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(2);
            param.setCompressionQuality(quality);
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }

        return bytes.toByteArray();
    }

    @Nullable
    public static byte[] shrink(BufferedImage image, int limit) throws IOException {
        BufferedImage current = image;

        for (int round = 0; round < 4; round++) {
            for (float quality : new float[]{0.9F, 0.8F, 0.7F, 0.6F}) {
                byte[] bytes = jpeg(current, quality);
                if (bytes.length <= limit) {
                    return bytes;
                }
            }

            current = scale(current, Math.max(1, current.getWidth() * 3 / 4), Math.max(1, current.getHeight() * 3 / 4));
        }

        return null;
    }

    public static NativeImage toNative(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        NativeImage out = new NativeImage(w, h, false);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = image.getRGB(x, y);
                out.setPixelABGR(x, y, argb & 0xFF000000 | (argb & 0xFF) << 16 | argb & 0xFF00 | argb >> 16 & 0xFF);
            }
        }

        return out;
    }

    @Nullable
    public static NativeImage decode(byte[] data, int most) {
        try {
            NativeImage var4;
            try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                BufferedImage image = read(in, most, most);
                var4 = image == null ? null : toNative(image);
            }

            return var4;
        } catch (RuntimeException | IOException var7) {
            return null;
        }
    }

    public static CompletableFuture<Path> choose(String title) {
        CompletableFuture<Path> result = new CompletableFuture<>();
        Thread thread = new Thread(() -> {
            String picked;
            try {
                MemoryStack stack = MemoryStack.stackPush();

                try {
                    PointerBuffer filters = stack.mallocPointer(3);
                    filters.put(stack.UTF8("*.png"));
                    filters.put(stack.UTF8("*.jpg"));
                    filters.put(stack.UTF8("*.jpeg"));
                    filters.flip();
                    picked = TinyFileDialogs.tinyfd_openFileDialog(title, null, filters, "Images", false);
                } catch (Throwable var7) {
                    if (stack != null) {
                        try {
                            stack.close();
                        } catch (Throwable var6) {
                            var7.addSuppressed(var6);
                        }
                    }

                    throw var7;
                }

                if (stack != null) {
                    stack.close();
                }
            } catch (Throwable var8) {
                picked = null;
            }

            result.complete(picked == null ? null : Path.of(picked));
        }, "isaacphone-file");
        thread.setDaemon(true);
        thread.start();
        return result;
    }

    private Photos() {
    }

    public record Prepared(byte[] bytes, NativeImage preview) {
    }
}
