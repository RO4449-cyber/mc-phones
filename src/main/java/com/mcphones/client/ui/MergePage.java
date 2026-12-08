package com.mcphones.client.ui;

import com.mcphones.client.ClientConfig;
import com.mcphones.client.Tones;
import com.mcphones.client.skin.PhoneSkin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MergePage extends Page {
    private static final Item[] ORES = new Item[]{
        Items.COAL,
        Items.RAW_COPPER,
        Items.COPPER_INGOT,
        Items.RAW_IRON,
        Items.IRON_INGOT,
        Items.RAW_GOLD,
        Items.GOLD_INGOT,
        Items.REDSTONE,
        Items.LAPIS_LAZULI,
        Items.AMETHYST_SHARD,
        Items.EMERALD,
        Items.DIAMOND,
        Items.NETHERITE_SCRAP,
        Items.NETHERITE_INGOT,
        Items.NETHER_STAR,
        Items.DRAGON_EGG
    };
    private static final int[] TINTS = new int[]{
        -12960443,
        -9747150,
        -7710148,
        -9542308,
        -8617848,
        -7705302,
        -5733332,
        -7460310,
        -13874534,
        -9814114,
        -14710187,
        -13988710,
        -11912650,
        -13422545,
        -6645056,
        -14019016
    };
    private static final long SLIDE_MS = 110L;
    private static final long POP_MS = 170L;
    private static final int[] GRID = new int[16];
    private static final long[] BORN = new long[16];
    private static final long[] MERGED = new long[16];
    private static final List<MergePage.Slide> SLIDES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static ItemStack[] stacks;
    private static int score;
    private static boolean over;
    private static boolean started;
    private static long movedAt;
    private double dragX;
    private double dragY;
    private boolean swiped;

    public MergePage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        if (!started) {
            restart();
        }
    }

    @Override
    protected void hidden() {
        keepBest();
    }

    private static void restart() {
        Arrays.fill(GRID, 0);
        SLIDES.clear();
        score = 0;
        over = false;
        started = true;
        spawn();
        spawn();
    }

    private static void keepBest() {
        if (score > (Integer)ClientConfig.BEST_MERGE.get()) {
            ClientConfig.BEST_MERGE.set(score);
            ClientConfig.SPEC.save();
        }
    }

    private static ItemStack stack(int tier) {
        if (stacks == null) {
            stacks = new ItemStack[ORES.length];

            for (int i = 0; i < ORES.length; i++) {
                stacks[i] = new ItemStack(ORES[i]);
            }
        }

        return stacks[Math.min(tier, ORES.length) - 1];
    }

    private static int spawn() {
        List<Integer> empty = new ArrayList<>();

        for (int i = 0; i < 16; i++) {
            if (GRID[i] == 0) {
                empty.add(i);
            }
        }

        if (empty.isEmpty()) {
            return -1;
        } else {
            int at = empty.get(RANDOM.nextInt(empty.size()));
            GRID[at] = RANDOM.nextInt(10) == 0 ? 2 : 1;
            BORN[at] = Util.getMillis();
            return at;
        }
    }

    private static int cell(int dir, int line, int i) {
        return switch (dir) {
            case 0 -> line * 4 + i;
            case 1 -> line * 4 + 3 - i;
            case 2 -> i * 4 + line;
            default -> (3 - i) * 4 + line;
        };
    }

    private void move(int dir) {
        if (!over) {
            int[] next = new int[16];
            List<MergePage.Slide> slides = new ArrayList<>();
            long now = Util.getMillis();
            int gained = 0;
            List<Integer> merged = new ArrayList<>();

            for (int line = 0; line < 4; line++) {
                int[] from = new int[4];
                int n = 0;

                for (int i = 0; i < 4; i++) {
                    int at = cell(dir, line, i);
                    if (GRID[at] != 0) {
                        from[n++] = at;
                    }
                }

                int put = 0;

                for (int ix = 0; ix < n; ix++) {
                    int tier = GRID[from[ix]];
                    int to = cell(dir, line, put++);
                    if (ix + 1 < n && GRID[from[ix + 1]] == tier) {
                        int up = Math.min(tier + 1, ORES.length);
                        next[to] = up;
                        gained += 1 << up;
                        merged.add(to);
                        slides.add(new MergePage.Slide(from[ix], to, tier));
                        slides.add(new MergePage.Slide(from[ix + 1], to, tier));
                        ix++;
                    } else {
                        next[to] = tier;
                        slides.add(new MergePage.Slide(from[ix], to, tier));
                    }
                }
            }

            boolean changed = false;

            for (int ixx = 0; ixx < 16; ixx++) {
                if (next[ixx] != GRID[ixx]) {
                    changed = true;
                }
            }

            if (changed) {
                System.arraycopy(next, 0, GRID, 0, 16);
                SLIDES.clear();
                SLIDES.addAll(slides);
                movedAt = now;

                for (int at : merged) {
                    MERGED[at] = now + 110L;
                }

                score += gained;
                int at = spawn();
                if (at >= 0) {
                    BORN[at] = now + 110L;
                }

                if (gained > 0) {
                    Tones.tap();
                }

                if (!movable()) {
                    over = true;
                    keepBest();
                }
            }
        }
    }

    private static boolean movable() {
        for (int i = 0; i < 16; i++) {
            if (GRID[i] == 0) {
                return true;
            }

            if (i % 4 < 3 && GRID[i] == GRID[i + 1]) {
                return true;
            }

            if (i < 12 && GRID[i] == GRID[i + 4]) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("mcphones.games.merge", new Object[0]).getString(), true);
        int x0 = this.x + 8;
        int x1 = this.x + this.w - 8;
        int half = (x1 - x0 - 5) / 2;
        this.pill(g, x0, top + 3, x0 + half, this.tr("mcphones.games.score", new Object[0]), score);
        this.pill(g, x0 + half + 5, top + 3, x1, this.tr("mcphones.games.top", new Object[0]), Math.max(score, (Integer)ClientConfig.BEST_MERGE.get()));
        int size = Math.min(x1 - x0, this.y + this.h - top - 70);
        int gap = 4;
        int cell = (size - gap * 5) / 4;
        size = cell * 4 + gap * 5;
        int bx = this.x + (this.w - size) / 2;
        int by = top + 34;
        Ui.round(g, bx, by, bx + size, by + size, 9.0F, -15066332);

        for (int i = 0; i < 16; i++) {
            int cx0 = bx + gap + i % 4 * (cell + gap);
            int cy0 = by + gap + i / 4 * (cell + gap);
            Ui.round(g, cx0, cy0, cx0 + cell, cy0 + cell, 6.0F, -14342349);
        }

        long now = Util.getMillis();
        float t = (float)(now - movedAt) / 110.0F;
        if (t < 1.0F && !SLIDES.isEmpty()) {
            float e = 1.0F - (1.0F - t) * (1.0F - t);

            for (MergePage.Slide s : SLIDES) {
                float fx = bx + gap + s.from % 4 * (cell + gap);
                float fy = by + gap + s.from / 4 * (cell + gap);
                float tx = bx + gap + s.to % 4 * (cell + gap);
                float ty = by + gap + s.to / 4 * (cell + gap);
                this.tile(g, s.tier, fx + (tx - fx) * e, fy + (ty - fy) * e, cell, 1.0F);
            }
        } else {
            for (int i = 0; i < 16; i++) {
                if (GRID[i] != 0) {
                    float scale = 1.0F;
                    if (now < BORN[i] + 170L && now >= BORN[i]) {
                        scale = 0.4F + 0.6F * (float)(now - BORN[i]) / 170.0F;
                    } else if (now < BORN[i]) {
                        continue;
                    }

                    if (now >= MERGED[i] && now < MERGED[i] + 170L) {
                        float p = (float)(now - MERGED[i]) / 170.0F;
                        scale = 1.0F + 0.14F * (float)Math.sin(p * Math.PI);
                    }

                    this.tile(g, GRID[i], bx + gap + i % 4 * (cell + gap), by + gap + i / 4 * (cell + gap), cell, scale);
                }
            }
        }

        int below = by + size + 8;
        if (over) {
            g.pose().pushMatrix();
            g.pose().translate((float)(0.0F), (float)(0.0F));
            Ui.round(g, bx, by, bx + size, by + size, 9.0F, -1072688873);
            Ui.center(g, Ui.bold(this.tr("mcphones.games.no_moves", new Object[0]).getString()), this.x + this.w / 2, by + size / 2 - 14, skin.text());
            Ui.center(g, this.tr("mcphones.games.final", new Object[]{score}), this.x + this.w / 2, by + size / 2 - 2, skin.dim());
            g.pose().popMatrix();
        }

        boolean again = this.phone.hit(x0, below, x1, below + 20, () -> {
            keepBest();
            restart();
        });
        skin.wideButton(g, x0, below, x1, below + 20, this.tr(over ? "mcphones.games.try_again" : "mcphones.games.new_game", new Object[0]), over, again);
        Ui.center(
            g,
            Component.literal(Ui.clip(this.tr("mcphones.games.merge_how", new Object[0]).getString(), this.w - 12)),
            this.x + this.w / 2,
            below + 26,
            skin.faint()
        );
    }

    private void pill(GuiGraphics g, int x0, int y0, int x1, Component label, int value) {
        PhoneSkin skin = this.skin();
        skin.panel(g, x0, y0, x1, y0 + 25, 8.0F, false);
        this.fit(g, label, (x0 + x1) / 2.0F, y0 + 3, x1 - x0 - 4, skin.dim(), false);
        this.fit(g, Ui.bold(String.valueOf(value)), (x0 + x1) / 2.0F, y0 + 13, x1 - x0 - 4, skin.text(), false);
    }

    private void tile(GuiGraphics g, int tier, float x0, float y0, int cell, float scale) {
        int tint = TINTS[Math.min(tier, TINTS.length) - 1];
        float cx = x0 + cell / 2.0F;
        float cy = y0 + cell / 2.0F;
        float half = cell / 2.0F * scale;
        Ui.roundGradient(g, cx - half, cy - half, cx + half, cy + half, 6.0F * scale, Ui.mix(tint, -1, 0.16F), tint);
        float icon = Math.min(1.25F, cell / 22.0F) * scale;
        g.pose().pushMatrix();
        g.pose().translate((float)(cx), (float)(cy));
        g.pose().scale(icon, icon);
        g.renderItem(stack(tier), -8, -8);
        g.pose().popMatrix();
        if (!(scale < 0.99F)) {
            g.pose().pushMatrix();
            g.pose().translate((float)(0.0F), (float)(0.0F));
            String n = String.valueOf(tier);
            Ui.text(g, n, Math.round(x0 + cell - 3.0F - this.font.width(n)), Math.round(y0 + cell - 9.0F), -788529153);
            g.pose().popMatrix();
        }
    }

    @Override
    protected boolean usesMoveKeys() {
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        int dir = switch (key) {
            case 65, 263 -> 0;
            case 68, 262 -> 1;
            case 83, 264 -> 3;
            case 87, 265 -> 2;
            default -> -1;
        };
        if (dir < 0) {
            return false;
        } else {
            this.move(dir);
            return true;
        }
    }

    @Override
    protected boolean dragged(double mx, double my, double dx, double dy) {
        if (this.swiped) {
            return true;
        } else {
            this.dragX += dx;
            this.dragY += dy;
            if (Math.max(Math.abs(this.dragX), Math.abs(this.dragY)) < 12.0) {
                return true;
            } else {
                this.swiped = true;
                if (Math.abs(this.dragX) > Math.abs(this.dragY)) {
                    this.move(this.dragX < 0.0 ? 0 : 1);
                } else {
                    this.move(this.dragY < 0.0 ? 2 : 3);
                }

                return true;
            }
        }
    }

    @Override
    protected void released() {
        this.dragX = 0.0;
        this.dragY = 0.0;
        this.swiped = false;
    }

    private record Slide(int from, int to, int tier) {
    }
}
