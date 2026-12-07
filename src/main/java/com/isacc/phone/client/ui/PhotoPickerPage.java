package com.isacc.phone.client.ui;

import com.isacc.phone.client.Camera;
import com.isacc.phone.client.Gallery;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.skin.PhoneSkin;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class PhotoPickerPage extends Page implements Drops {
    private final Consumer<Path> pick;
    private final List<Path> shots;
    private List<Path> mine;
    private final Thumbs thumbs = new Thumbs();
    private final Page.Scroll scroll = new Page.Scroll();
    private boolean choosing;

    public PhotoPickerPage(PhoneScreen phone, Consumer<Path> pick) {
        super(phone);
        this.pick = pick;
        this.shots = Photos.screenshots();
        this.mine = Gallery.list();
    }

    @Override
    public void dropped(Path path) {
        this.done(path);
    }

    private void done(Path path) {
        this.phone.back();
        this.pick.accept(path);
    }

    private void choose() {
        if (!this.choosing) {
            this.choosing = true;
            Photos.choose(this.tr("isaacphone.photos.choose", new Object[0]).getString()).thenAccept(path -> Minecraft.getInstance().execute(() -> {
                this.choosing = false;
                if (path != null && this.phone.page() == this) {
                    this.done(path);
                }
            }));
        }
    }

    private void camera() {
        Camera.open(this.phone, path -> {
            if (this.phone.page() == this) {
                this.done(path);
            }
        });
    }

    @Override
    protected void shown() {
        this.thumbs.open();
    }

    @Override
    protected void hidden() {
        this.thumbs.close();
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        if (Gallery.list() != this.mine) {
            this.mine = Gallery.list();
        }

        int top = this.header(g, this.tr("isaacphone.photos.title", new Object[0]).getString(), true);
        int mid = this.x + this.w / 2;
        this.chip(g, this.x + 6, top + 2, mid - 2, Glyphs.CAMERA, this.tr("isaacphone.photos.camera", new Object[0]), this::camera);
        this.chip(
            g,
            mid + 2,
            top + 2,
            this.x + this.w - 6,
            Glyphs.FOLDER,
            this.tr(this.choosing ? "isaacphone.photos.waiting" : "isaacphone.photos.file", new Object[0]),
            this::choose
        );
        int gridTop = Ui.paragraph(g, this.tr("isaacphone.photos.drop", new Object[0]), this.x + 7, top + 24, this.w - 14, skin.faint()) + 2;
        int bottom = this.y + this.h;
        int gap = 3;
        int cell = (this.w - 12 - gap * 2) / 3;
        int off = this.scroll.at();
        this.phone.clip(g, this.x, gridTop, this.x + this.w, bottom);
        int yy = gridTop - off;
        if (!this.mine.isEmpty()) {
            Ui.text(g, this.tr("isaacphone.photos.mine", new Object[0]), this.x + 7, yy + 1, skin.dim());
            yy = this.grid(g, this.mine, yy + 12, cell, gap, gridTop, bottom) + 6;
        }

        Ui.text(g, this.tr("isaacphone.photos.shots", new Object[0]), this.x + 7, yy + 1, skin.dim());
        yy += 12;
        if (this.shots.isEmpty()) {
            yy = Ui.paragraph(g, this.tr("isaacphone.photos.none", new Object[0]), this.x + 7, yy + 2, this.w - 14, skin.faint());
        } else {
            yy = this.grid(g, this.shots, yy, cell, gap, gridTop, bottom);
        }

        this.phone.unclip(g);
        this.scroll.content = yy + off - gridTop + 4;
        this.scroll.view = bottom - gridTop;
        this.scroll.bar(g, skin, this.x + this.w - 3, gridTop, bottom - gridTop);
    }

    private void chip(GuiGraphics g, int x0, int y0, int x1, Glyph glyph, Component label, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(x0, y0, x1, y0 + 18, run);
        skin.panel(g, x0, y0, x1, y0 + 18, 8.0F, hot);
        String text = Ui.clip(label.getString(), x1 - x0 - 18);
        int left = (x0 + x1) / 2 - (this.font.width(text) + 11) / 2;
        glyph.center(g, left + 4, y0 + 9, 8.0F, skin.accent());
        Ui.text(g, text, left + 11, y0 + 5, skin.text());
    }

    private int grid(GuiGraphics g, List<Path> paths, int top, int cell, int gap, int clipTop, int clipBottom) {
        PhoneSkin skin = this.skin();

        for (int i = 0; i < paths.size(); i++) {
            int cx = this.x + 6 + i % 3 * (cell + gap);
            int cy = top + i / 3 * (cell + gap);
            if (cy + cell >= clipTop && cy <= clipBottom) {
                Path path = paths.get(i);
                Pictures.Slot thumb = this.thumbs.get(path);
                boolean hot = this.phone.hit(cx, cy, cx + cell, cy + cell, () -> this.done(path));
                skin.picture(g, cx, cy, cx + cell, cy + cell, thumb);
                if (hot) {
                    skin.tile(g, cx, cy, cx + cell, cy + cell, false, true);
                }
            }
        }

        return top + (paths.size() + 2) / 3 * (cell + gap);
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
