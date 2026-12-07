package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.lang.ref.WeakReference;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import org.jetbrains.annotations.Nullable;

public final class MapTiles {
    public static final Identifier ID = IsaacPhone.id("map");
    public static final int TEX = 384;
    public static final int UNKNOWN = -14014684;
    private static final int VOID = -15462640;
    private static final int KEEP = 3072;
    private static final long STALE = 15000L;
    private static final long COMPOSE_MS = 250L;
    private static final int NO_TOP = Integer.MIN_VALUE;
    private static final Long2ObjectLinkedOpenHashMap<MapTiles.Tile> TILES = new Long2ObjectLinkedOpenHashMap();
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    @Nullable
    private static DynamicTexture texture;
    private static int originX;
    private static int originZ;
    private static int step = 1;
    private static boolean dirty = true;
    private static boolean moved = true;
    private static long composedAt;

    public static void prepare(ClientLevel level, double vx0, double vz0, double vx1, double vz1, int scaleStep, int budget, int playerY) {
        if (world.get() != level) {
            TILES.clear();
            world = new WeakReference<>(level);
            dirty = true;
            moved = true;
        }

        int top = level.dimensionType().hasCeiling() ? playerY + 2 : Integer.MIN_VALUE;
        long now = Util.getMillis();
        int c0x = (int)Math.floor(vx0) >> 4;
        int c0z = (int)Math.floor(vz0) >> 4;
        int c1x = (int)Math.floor(vx1) >> 4;
        int c1z = (int)Math.floor(vz1) >> 4;
        int mx = (c0x + c1x) / 2;
        int mz = (c0z + c1z) / 2;
        int reach = Math.max(Math.max(mx - c0x, c1x - mx), Math.max(mz - c0z, c1z - mz)) + 1;

        for (int r = 0; r <= reach && budget > 0; r++) {
            for (int dz = -r; dz <= r && budget > 0; dz++) {
                for (int dx = -r; dx <= r && budget > 0; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        int cx = mx + dx;
                        int cz = mz + dz;
                        if (cx >= c0x - 1 && cx <= c1x + 1 && cz >= c0z - 1 && cz <= c1z + 1) {
                            long key = ChunkPos.asLong(cx, cz);
                            MapTiles.Tile tile = (MapTiles.Tile)TILES.getAndMoveToLast(key);
                            if (tile == null || now - tile.at >= 15000L || top != Integer.MIN_VALUE && Math.abs(tile.top - top) > 6) {
                                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
                                if (chunk != null) {
                                    TILES.putAndMoveToLast(key, bake(level, chunk, top, now));
                                    dirty = true;
                                    budget--;
                                }
                            }
                        }
                    }
                }
            }
        }

        while (TILES.size() > 3072) {
            TILES.removeFirst();
        }

        int span = 384 * scaleStep;
        boolean inside = scaleStep == step && vx0 >= originX && vz0 >= originZ && vx1 < originX + span && vz1 < originZ + span;
        if (!inside) {
            step = scaleStep;
            originX = Math.floorDiv((int)Math.floor((vx0 + vx1) / 2.0) - span / 2, 16) * 16;
            originZ = Math.floorDiv((int)Math.floor((vz0 + vz1) / 2.0) - span / 2, 16) * 16;
            moved = true;
        }

        if (moved || dirty && now - composedAt >= 250L) {
            compose(now);
        }
    }

    public static void forget() {
        TILES.clear();
        world = new WeakReference<>(null);
        dirty = true;
        moved = true;
    }

    public static float u(double wx) {
        return (float)((wx - originX) / (384.0 * step));
    }

    public static float v(double wz) {
        return (float)((wz - originZ) / (384.0 * step));
    }

    public static int heightAt(int wx, int wz) {
        MapTiles.Tile tile = (MapTiles.Tile)TILES.get(ChunkPos.asLong(wx >> 4, wz >> 4));
        return tile == null ? Integer.MIN_VALUE : tile.heights[(wz & 15) * 16 + (wx & 15)];
    }

    public static boolean known(int wx, int wz) {
        return TILES.containsKey(ChunkPos.asLong(wx >> 4, wz >> 4));
    }

    private static void compose(long now) {
        if (texture == null) {
            texture = new DynamicTexture("isaacphone_map", 384, 384, false);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }

        NativeImage image = texture.getPixels();
        if (image != null) {
            int per = 16 / step;
            int chunks = 384 / per;
            int bx = originX >> 4;
            int bz = originZ >> 4;

            for (int j = 0; j < chunks; j++) {
                for (int i = 0; i < chunks; i++) {
                    MapTiles.Tile tile = (MapTiles.Tile)TILES.get(ChunkPos.asLong(bx + i, bz + j));

                    for (int dz = 0; dz < per; dz++) {
                        for (int dx = 0; dx < per; dx++) {
                            int color = tile == null ? -14014684 : tile.colors[dz * step * 16 + dx * step];
                            image.setPixelABGR(i * per + dx, j * per + dz, color);
                        }
                    }
                }
            }

            texture.upload();
            composedAt = now;
            dirty = false;
            moved = false;
        }
    }

    private static MapTiles.Tile bake(ClientLevel level, LevelChunk chunk, int top, long now) {
        int[] colors = new int[256];
        short[] heights = new short[256];
        int[] out = new int[2];
        MutableBlockPos pos = new MutableBlockPos();
        ChunkPos at = chunk.getPos();
        LevelChunk north = level.getChunkSource().getChunk(at.x, at.z - 1, false);
        int[] above = new int[16];

        for (int lx = 0; lx < 16; lx++) {
            above[lx] = north == null ? Integer.MIN_VALUE : column(level, north, at.getMinBlockX() + lx, at.getMinBlockZ() - 1, top, pos, out);
        }

        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int wx = at.getMinBlockX() + lx;
                int wz = at.getMinBlockZ() + lz;
                int h = column(level, chunk, wx, wz, top, pos, out);
                int i = lz * 16 + lx;
                heights[i] = (short)h;
                int before = lz == 0 ? above[lx] : heights[i - 16];
                if (before == Integer.MIN_VALUE) {
                    before = h;
                }

                MapColor color = MapColor.byId(out[0]);
                if (color == MapColor.NONE) {
                    colors[i] = -15462640;
                } else {
                    int odd = lx + lz & 1;
                    Brightness light;
                    if (out[1] > 0) {
                        double d = out[1] * 0.1 + odd * 0.2;
                        light = d < 0.5 ? Brightness.HIGH : (d > 0.9 ? Brightness.LOW : Brightness.NORMAL);
                    } else {
                        double d = (h - before) * 0.8 + (odd - 0.5) * 0.4;
                        light = d > 0.6 ? Brightness.HIGH : (d < -0.6 ? Brightness.LOW : Brightness.NORMAL);
                    }

                    colors[i] = color == MapColor.WATER ? water(light) : argbToAbgr(color.calculateARGBColor(light));
                }
            }
        }

        return new MapTiles.Tile(colors, heights, top, now);
    }

    private static int water(Brightness light) {
        int m = light.modifier;
        return 0xFF000000 | 210 * m / 255 << 16 | 124 * m / 255 << 8 | 64 * m / 255;
    }

    private static int column(ClientLevel level, LevelChunk chunk, int wx, int wz, int top, MutableBlockPos pos, int[] out) {
        int min = level.getMinY();
        out[0] = MapColor.NONE.id;
        out[1] = 0;
        BlockState state = null;
        int y;
        if (top == Integer.MIN_VALUE) {
            y = chunk.getHeight(Types.WORLD_SURFACE, wx & 15, wz & 15);
            if (y <= min) {
                return min;
            }

            while (y > min) {
                pos.set(wx, y, wz);
                state = chunk.getBlockState(pos);
                if (state.getMapColor(level, pos) != MapColor.NONE) {
                    break;
                }

                y--;
            }
        } else {
            boolean open = false;
            y = Math.min(top, level.getMaxY() - 1);

            for (int stop = Math.max(min, y - 72); y > stop; y--) {
                pos.set(wx, y, wz);
                BlockState s = chunk.getBlockState(pos);
                boolean empty = s.getMapColor(level, pos) == MapColor.NONE;
                if (empty) {
                    open = true;
                } else if (open) {
                    state = s;
                    break;
                }
            }

            if (state == null) {
                pos.set(wx, top, wz);
                state = chunk.getBlockState(pos);
                MapColor rock = state.getMapColor(level, pos);
                out[0] = rock == MapColor.NONE ? MapColor.COLOR_BLACK.id : rock.id;
                out[1] = 0;
                return top;
            }
        }

        if (state == null) {
            return y;
        } else {
            pos.set(wx, y, wz);
            out[0] = state.getMapColor(level, pos).id;
            if (!state.getFluidState().isEmpty()) {
                int depth = 0;

                for (int d = y - 1; d > min && depth < 16; d--) {
                    pos.set(wx, d, wz);
                    if (chunk.getBlockState(pos).getFluidState().isEmpty()) {
                        break;
                    }

                    depth++;
                }

                out[1] = depth + 1;
            }

            return y;
        }
    }

    private static int argbToAbgr(int argb) {
        return argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF;
    }

    private MapTiles() {
    }

    private record Tile(int[] colors, short[] heights, int top, long at) {
    }
}
