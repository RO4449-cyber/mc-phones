package com.isacc.phone.client.ui;

import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.client.skin.Wallpapers;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public class WallpaperPage extends Page {
    private final Page.Scroll scroll = new Page.Scroll();

    public WallpaperPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.wallpaper.title", new Object[0]).getString(), true);
        List<Wallpapers.Wallpaper> all = Wallpapers.ALL;
        int gap = 8;
        int cell = (this.w - 16 - gap * 2) / 3;
        int tall = Math.round(cell / skin.aspect());
        int rowH = tall + 16;
        int rows = (all.size() + 2) / 3;
        int bottom = this.y + this.h;
        this.scroll.content = rows * rowH + 8;
        this.scroll.view = bottom - top;
        int off = this.scroll.at();
        String chosen = Wallpapers.get((String)ClientConfig.WALLPAPER.get()).id();
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);

        for (int i = 0; i < all.size(); i++) {
            Wallpapers.Wallpaper wall = all.get(i);
            int cx = this.x + 8 + i % 3 * (cell + gap);
            int cy = top + 6 + i / 3 * rowH - off;
            if (cy + rowH >= top && cy <= bottom) {
                boolean selected = wall.id().equals(chosen);
                boolean hot = this.phone.hit(cx - 2, cy - 2, cx + cell + 2, cy + tall + 14, () -> {
                    ClientConfig.WALLPAPER.set(wall.id());
                    ClientConfig.SPEC.save();
                });
                skin.wallpaperPreview(g, wall, cx, cy, cell, tall);
                skin.tile(g, cx, cy, cx + cell, cy + tall, selected, hot);
                if (selected) {
                    skin.check(g, cx + cell - 7, cy + tall - 7, true, false);
                }

                this.fit(
                    g,
                    this.tr("isaacphone.wallpaper." + wall.id(), new Object[0]),
                    cx + cell / 2.0F,
                    cy + tall + 4,
                    cell + 4,
                    selected ? skin.accent() : skin.dim(),
                    false
                );
            }
        }

        this.phone.unclip(g);
        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
