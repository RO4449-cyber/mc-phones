package com.isacc.phone.client.ui;

import com.isacc.phone.client.Ink;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class Glyph {
    final int w;
    final int h;
    private final int[] runs;
    private final int icon;

    public Glyph(String... rows) {
        this(-1, rows);
    }

    Glyph(int icon, String... rows) {
        this.icon = icon;
        this.h = rows.length;
        this.w = rows[0].length();
        List<Integer> list = new ArrayList<>();

        for (int y = 0; y < this.h; y++) {
            String row = rows[y];
            int x = 0;

            while (x < row.length()) {
                if (row.charAt(x) != '#') {
                    x++;
                } else {
                    int start = x;

                    while (x < row.length() && row.charAt(x) == '#') {
                        x++;
                    }

                    list.add(start);
                    list.add(y);
                    list.add(x - start);
                }
            }
        }

        this.runs = list.stream().mapToInt(Integer::intValue).toArray();
    }

    private boolean vector() {
        return this.icon >= 0 && Ink.ICONS.has(this.icon);
    }

    public float width(float size) {
        return this.vector() ? size : size * this.w / this.h;
    }

    public void draw(GuiGraphics g, float x, float y, float size, int color) {
        if (this.vector()) {
            Ink.ICONS.square(g, this.icon, x, y, size, color);
        } else {
            int k = Ui.scale();
            float px = size * k / this.h;
            float ox = x * k;
            float oy = y * k;
            g.pose().pushMatrix();
            g.pose().scale(1.0F / k, 1.0F / k);
                for (int i = 0; i < this.runs.length; i += 3) {
                    int x0 = Math.round(ox + this.runs[i] * px);
                    int x1 = Math.round(ox + (this.runs[i] + this.runs[i + 2]) * px);
                    int y0 = Math.round(oy + this.runs[i + 1] * px);
                    int y1 = Math.round(oy + (this.runs[i + 1] + 1) * px);
                    g.fill(x0, y0, Math.max(x1, x0 + 1), Math.max(y1, y0 + 1), color);
                }
            g.pose().popMatrix();
        }
    }

    public void center(GuiGraphics g, float cx, float cy, float size, int color) {
        this.draw(g, cx - this.width(size) / 2.0F, cy - size / 2.0F, size, color);
    }
}
