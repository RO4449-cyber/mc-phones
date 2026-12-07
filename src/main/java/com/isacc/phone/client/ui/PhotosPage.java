package com.isacc.phone.client.ui;

import com.isacc.phone.client.Camera;
import com.isacc.phone.client.Gallery;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.skin.PhoneSkin;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class PhotosPage extends Page {
    private static final int CAMERA = 0;
    private static final int SHOTS = 1;
    private final Thumbs thumbs = new Thumbs();
    private final Page.Scroll scroll = new Page.Scroll();
    private int tab;
    private List<Path> list = List.of();

    public PhotosPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        this.thumbs.open();
        this.reload();
    }

    @Override
    protected void hidden() {
        this.thumbs.close();
    }

    private void reload() {
        Gallery.forget();
        this.list = this.tab == 0 ? Gallery.list() : Photos.screenshots();
    }

    private void tab(int next) {
        if (this.tab != next) {
            this.tab = next;
            this.scroll.top();
            this.reload();
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        if (this.tab == 0 && Gallery.list() != this.list) {
            this.list = Gallery.list();
        }

        int top = this.header(g, this.tr("isaacphone.gallery.title", new Object[0]).getString(), true);
        this.action(g, Glyphs.CAMERA, 11.0F, () -> Camera.open(this.phone, null));
        int sy = top + 1;
        this.segments(g, sy);
        int gridTop = sy + 20;
        int bottom = this.y + this.h;
        if (this.list.isEmpty()) {
            this.nothing(g, gridTop, bottom);
        } else {
            int gap = 2;
            int cell = (this.w - 8 - gap * 2) / 3;
            int rows = (this.list.size() + 2) / 3;
            this.scroll.content = rows * (cell + gap) + 16;
            this.scroll.view = bottom - gridTop;
            int off = this.scroll.at();
            this.phone.clip(g, this.x, gridTop, this.x + this.w, bottom);

            for (int i = 0; i < this.list.size(); i++) {
                int cx = this.x + 4 + i % 3 * (cell + gap);
                int cy = gridTop + i / 3 * (cell + gap) - off;
                if (cy + cell >= gridTop && cy <= bottom) {
                    Path path = this.list.get(i);
                    Pictures.Slot thumb = this.thumbs.get(path);
                    int index = i;
                    boolean hot = this.phone.hit(cx, cy, cx + cell, cy + cell, () -> this.phone.push(new PhotoPage(this.phone, this.list, index)));
                    skin.picture(g, cx, cy, cx + cell, cy + cell, thumb);
                    if (hot) {
                        skin.tile(g, cx, cy, cx + cell, cy + cell, false, true);
                    }
                }
            }

            int count = gridTop + rows * (cell + gap) - off + 4;
            Component total = this.tr(this.tab == 0 ? "isaacphone.gallery.count" : "isaacphone.gallery.shot_count", new Object[]{this.list.size()});
            Ui.center(g, total, this.x + this.w / 2, count, skin.dim());
            this.phone.unclip(g);
            this.scroll.bar(g, skin, this.x + this.w - 3, gridTop, bottom - gridTop);
        }
    }

    private void segments(GuiGraphics g, int sy) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        int mid = (x0 + x1) / 2;
        Ui.round(g, x0, sy, x1, sy + 15, 7.5F, 536870911);
        int left = this.tab == 0 ? x0 + 1 : mid;
        int right = this.tab == 0 ? mid : x1 - 1;
        Ui.round(g, left, sy + 1, right, sy + 14, 6.5F, skin.accent());
        boolean camera = this.phone.hit(x0, sy, mid, sy + 15, () -> this.tab(0));
        boolean shots = this.phone.hit(mid, sy, x1, sy + 15, () -> this.tab(1));
        this.fit(
            g,
            this.tr("isaacphone.gallery.camera", new Object[0]),
            (x0 + mid) / 2.0F,
            sy + 4,
            mid - x0 - 6,
            this.tab == 0 ? -1 : (camera ? skin.text() : skin.dim()),
            false
        );
        this.fit(
            g,
            this.tr("isaacphone.gallery.shots", new Object[0]),
            (mid + x1) / 2.0F,
            sy + 4,
            x1 - mid - 6,
            this.tab == 1 ? -1 : (shots ? skin.text() : skin.dim()),
            false
        );
    }

    private void nothing(GuiGraphics g, int top, int bottom) {
        PhoneSkin skin = this.skin();
        int cy = (top + bottom) / 2 - 16;
        skin.empty(g, this.tab == 0 ? Glyphs.CAMERA : Glyphs.PHOTO, this.x + this.w / 2.0F, cy);
        Component note = this.tr(this.tab == 0 ? "isaacphone.gallery.empty" : "isaacphone.photos.none", new Object[0]);
        int ty = Ui.centered(g, note, this.x + this.w / 2, cy + 22, this.w - 24, skin.dim());
        if (this.tab == 0) {
            Component open = this.tr("isaacphone.gallery.open_camera", new Object[0]);
            int bw = this.font.width(open) + 26;
            int bx = this.x + (this.w - bw) / 2;
            int by = ty + 6;
            boolean hot = this.phone.hit(bx, by, bx + bw, by + 18, () -> Camera.open(this.phone, null));
            skin.chip(g, bx, by, bx + bw, by + 18, false, hot);
            Glyphs.CAMERA.center(g, bx + 11, by + 9, 9.0F, skin.accent());
            Ui.text(g, open, bx + 19, by + 5, skin.accent());
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
