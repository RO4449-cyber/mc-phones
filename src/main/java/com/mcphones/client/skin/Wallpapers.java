package com.mcphones.client.skin;

import com.mcphones.client.ui.Backdrop;
import com.mcphones.client.ui.Ui;
import java.util.List;

public final class Wallpapers {
    public static final List<Wallpapers.Wallpaper> ALL = List.of(
        new Wallpapers.Wallpaper("cave", Wallpapers::cave),
        new Wallpapers.Wallpaper("bloom", Wallpapers::bloom),
        new Wallpapers.Wallpaper("glass", Wallpapers::glass),
        new Wallpapers.Wallpaper("violet", Wallpapers::violet),
        new Wallpapers.Wallpaper("aurora", Wallpapers::aurora),
        new Wallpapers.Wallpaper("dusk", Wallpapers::dusk),
        new Wallpapers.Wallpaper("ocean", Wallpapers::ocean),
        new Wallpapers.Wallpaper("meadow", Wallpapers::meadow),
        new Wallpapers.Wallpaper("nether", Wallpapers::nether),
        new Wallpapers.Wallpaper("end", Wallpapers::end),
        new Wallpapers.Wallpaper("graphite", Wallpapers::graphite)
    );

    public static Wallpapers.Wallpaper get(String id) {
        for (Wallpapers.Wallpaper wallpaper : ALL) {
            if (wallpaper.id().equals(id)) {
                return wallpaper;
            }
        }

        return ALL.get(0);
    }

    private static int vertical(float y, int h, int top, int middle, int bottom, float split) {
        float v = y / h;
        return v < split ? Ui.mix(top, middle, v / split) : Ui.mix(middle, bottom, (v - split) / (1.0F - split));
    }

    private static boolean speck(float x, float y, int w, int rarity) {
        int ix = (int)(x / w * 220.0F);
        int iy = (int)(y / w * 220.0F);
        int hash = ix * 73856093 ^ iy * 19349663;
        hash ^= hash >>> 13;
        hash *= 1540483477;
        hash ^= hash >>> 15;
        return (hash & rarity - 1) == 0;
    }

    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 1540483477;
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }

    private static int shade(int color, float f) {
        int r = Math.min(255, Math.round((color >> 16 & 255) * f));
        int g = Math.min(255, Math.round((color >> 8 & 255) * f));
        int b = Math.min(255, Math.round((color & 255) * f));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Blocky lush cave: mossy walls framing a bright opening, a tree on a grass ledge, and a pool below. */
    static int cave(float x, float y, int w, int h) {
        float block = w / 22.0F;
        int bx = (int)(x / block);
        int by = (int)(y / block);
        float u = (bx + 0.5F) * block / w;
        float v = (by + 0.5F) * block / h;
        int n = hash(bx, by);
        float jitter = 0.88F + (n % 100) / 100.0F * 0.24F;
        int edge = hash(by, 7) % 3 - 1;

        // Pool along the bottom.
        if (v > 0.8F) {
            float depth = (v - 0.8F) / 0.2F;
            int water = Ui.mix(0xFF3FB5C0, 0xFF16566A, depth);
            if (hash(bx, by * 3) % 7 == 0) {
                water = Ui.mix(water, 0xFFBFF4F0, 0.35F);
            }
            return Backdrop.glow(shade(water, 0.95F + (n % 10) / 100.0F), x, y, w * 0.5F, h * 0.55F, w * 0.6F, 0xFFFFF6C8, 0.25F);
        }

        // Grass ledge with dirt under it.
        if (v > 0.7F) {
            int top = v < 0.735F ? 0xFF5FA83A : 0xFF7A5634;
            return shade(top, jitter);
        }

        // The opening: a jagged oval of sky and leaves.
        float dx = (u - 0.5F) / 0.36F;
        float dy = (v - 0.4F) / 0.33F;
        boolean open = dx * dx + dy * dy < 1.0F + edge * 0.08F;
        if (open) {
            int sky = Ui.mix(0xFFFFF8D8, 0xFFD8F0C0, Math.min(1.0F, v * 1.4F));
            // Tree: trunk and a round canopy.
            if (Math.abs(u - 0.5F) < 0.045F && v > 0.46F) {
                return shade(0xFF6B4A2B, jitter);
            }
            float cx = (u - 0.5F) / 0.24F;
            float cy = (v - 0.4F) / 0.14F;
            if (cx * cx + cy * cy < 1.0F + edge * 0.15F) {
                return shade(Ui.mix(0xFF4E9A2E, 0xFF2E6B1E, (n % 100) / 100.0F), 1.0F);
            }
            // Distant bushes low in the opening.
            if (v > 0.6F && hash(bx, 3) % 3 == 0) {
                return shade(0xFF6DB847, jitter);
            }
            return Backdrop.glow(sky, x, y, w * 0.5F, h * 0.3F, w * 0.4F, 0xFFFFFFFF, 0.5F);
        }

        // Cave walls: stone, with moss and hanging vines near the opening.
        float near = dx * dx + dy * dy;
        int stone = Ui.mix(0xFF6E6E6A, 0xFF3C3E3B, Math.min(1.0F, (near - 1.0F) * 0.6F));
        boolean moss = near < 1.6F && n % 5 < 3 || n % 13 == 0;
        int wall = moss ? Ui.mix(0xFF5B8F2E, 0xFF3D6A22, (n % 100) / 100.0F) : stone;
        if (n % 41 == 0) {
            wall = 0xFFE0A33A; // glow berries
        }
        return shade(wall, jitter);
    }

    /** Soft colour bloom in the style of modern phone lock screens. */
    static int bloom(float x, float y, int w, int h) {
        int base = vertical(y, h, 0xFF0B1030, 0xFF120C2A, 0xFF05040C, 0.55F);
        base = Backdrop.glow(base, x, y, w * 0.05F, h * 0.12F, w * 1.05F, 0xFF0A6CFF, 0.85F);
        base = Backdrop.glow(base, x, y, w * 1.0F, h * 0.38F, w * 0.95F, 0xFFB45CFF, 0.75F);
        base = Backdrop.glow(base, x, y, w * 0.25F, h * 0.72F, w * 0.9F, 0xFFFF5F8A, 0.55F);
        base = Backdrop.glow(base, x, y, w * 0.95F, h * 0.95F, w * 0.8F, 0xFFFF9A3C, 0.45F);
        return Backdrop.glow(base, x, y, w * 0.55F, h * 0.5F, w * 0.45F, 0xFFFFFFFF, 0.06F);
    }

    /** Layered translucent ribbons, a nod to "liquid glass" wallpapers. */
    static int glass(float x, float y, int w, int h) {
        float u = x / w;
        float v = y / h;
        int base = vertical(y, h, 0xFF04122E, 0xFF061A3C, 0xFF01040E, 0.5F);
        for (int i = 0; i < 4; i++) {
            float wave = 0.22F + i * 0.2F + 0.07F * (float)Math.sin(u * 5.2F + i * 1.7F);
            float d = Math.abs(v - wave);
            float band = (float)Math.exp(-d * d * 260.0F);
            int tint = switch (i) {
                case 0 -> 0xFF3B82FF;
                case 1 -> 0xFF8A5CFF;
                case 2 -> 0xFF2FD3FF;
                default -> 0xFF1A4BFF;
            };
            base = Backdrop.screen(base, tint, band * 0.5F);
            float edge = (float)Math.exp(-(v - wave + 0.012F) * (v - wave + 0.012F) * 9000.0F);
            base = Backdrop.screen(base, 0xFFFFFFFF, edge * 0.22F);
        }

        return Backdrop.glow(base, x, y, w * 0.8F, h * 0.08F, w * 0.6F, 0xFF9FB4FF, 0.3F);
    }

    static int violet(float x, float y, int w, int h) {
        float s = 0.4226F;
        float c = 0.9063F;
        float t = ((x - w / 2.0F) * s + (y - h / 2.0F) * c) / (w * s + h * c) + 0.5F;
        int base = t < 0.4F ? Ui.mix(-15257767, -13291160, t / 0.4F) : Ui.mix(-13291160, -10275721, (t - 0.4F) / 0.6F);
        base = Backdrop.glow(base, x, y, w * 1.05F, h * 0.28F, w * 0.85F, -7624961, 0.14F);
        return Backdrop.glow(base, x, y, w * 0.9F, h * 0.7F, w * 0.7F, -4359944, 0.08F);
    }

    static int aurora(float x, float y, int w, int h) {
        int base = vertical(y, h, -15722952, -16052699, -14938833, 0.55F);
        base = Backdrop.glow(base, x, y, w * 0.15F, h * 0.18F, w * 0.9F, -11572225, 0.55F);
        base = Backdrop.glow(base, x, y, w * 1.0F, h * 0.52F, w * 0.8F, -4961025, 0.42F);
        base = Backdrop.glow(base, x, y, w * 0.15F, h * 0.98F, w * 0.75F, -15087168, 0.3F);
        return Backdrop.glow(base, x, y, w * 0.78F, 0.0F, w * 0.5F, -45158, 0.2F);
    }

    static int dusk(float x, float y, int w, int h) {
        int base = vertical(y, h, -15068104, -10870958, -14020834, 0.6F);
        base = Backdrop.glow(base, x, y, w * 0.5F, h * 0.66F, w * 0.75F, -30132, 0.62F);
        base = Backdrop.glow(base, x, y, w * 0.5F, h * 0.66F, w * 0.28F, -11654, 0.5F);
        base = Backdrop.glow(base, x, y, 0.0F, h * 0.35F, w * 0.7F, -2079365, 0.3F);
        return Backdrop.glow(base, x, y, w, h * 0.12F, w * 0.6F, -9741313, 0.22F);
    }

    static int ocean(float x, float y, int w, int h) {
        int base = vertical(y, h, -16373697, -16508372, -16643050, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.85F, h * 0.06F, w * 0.95F, -14695728, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.1F, h * 0.78F, w * 0.8F, -13673473, 0.36F);
        return Backdrop.glow(base, x, y, w * 0.55F, h * 0.45F, w * 0.35F, -8392480, 0.12F);
    }

    static int meadow(float x, float y, int w, int h) {
        int base = vertical(y, h, -15320542, -15784425, -16247796, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.2F, h * 0.2F, w * 0.85F, -8595113, 0.36F);
        base = Backdrop.glow(base, x, y, w * 0.95F, h * 0.75F, w * 0.7F, -1519014, 0.24F);
        return Backdrop.glow(base, x, y, w * 0.55F, h * 0.5F, w * 0.5F, -13645920, 0.18F);
    }

    static int nether(float x, float y, int w, int h) {
        int base = vertical(y, h, -13891576, -15071995, -15990270, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.3F, h * 1.02F, w * 0.95F, -42465, 0.62F);
        base = Backdrop.glow(base, x, y, w * 0.95F, h * 0.18F, w * 0.6F, -53683, 0.3F);
        if (y > h * 0.35F && speck(x, y, w, 512)) {
            base = Ui.mix(base, -19878, 0.75F);
        }

        return base;
    }

    static int end(float x, float y, int w, int h) {
        int base = vertical(y, h, -15463640, -16054759, -16448756, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.5F, h * 0.3F, w * 0.8F, -7447305, 0.45F);
        base = Backdrop.glow(base, x, y, w * 0.15F, h * 0.98F, w * 0.7F, -1449050, 0.16F);
        if (y < h * 0.8F && speck(x, y, w, 1024)) {
            base = Ui.mix(base, -1, 0.7F);
        }

        return base;
    }

    static int graphite(float x, float y, int w, int h) {
        int base = vertical(y, h, -14013388, -15263715, -16053233, 0.5F);
        base = Backdrop.glow(base, x, y, w * 0.85F, 0.0F, w * 0.8F, -10785905, 0.32F);
        return Backdrop.glow(base, x, y, 0.0F, h, w * 0.7F, -12959921, 0.25F);
    }

    private Wallpapers() {
    }

    public record Wallpaper(String id, Backdrop.Painter painter) {
    }
}
