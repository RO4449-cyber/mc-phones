package com.isacc.phone.client.ui;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.ChatPhotos;
import com.isacc.phone.client.Gallery;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.skin.PhoneSkin;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class PhotoPage extends Page {
    private static final Identifier FULL = IsaacPhone.id("viewer/full");
    private List<Path> list;
    private int index;
    private final boolean mine;
    private final int image;
    private final String who;
    private final long time;
    private boolean ready;
    private int tw;
    private int th;
    private int token;
    private boolean armed;

    public PhotoPage(PhoneScreen phone, List<Path> list, int index) {
        super(phone);
        this.list = list;
        this.index = index;
        this.mine = !list.isEmpty() && list.get(0).startsWith(Gallery.dir());
        this.image = 0;
        this.who = "";
        this.time = 0L;
    }

    private PhotoPage(PhoneScreen phone, int image, String who, long time) {
        super(phone);
        this.list = List.of();
        this.mine = false;
        this.image = image;
        this.who = who;
        this.time = time;
    }

    public static PhotoPage remote(PhoneScreen phone, int image, String who, long time) {
        return new PhotoPage(phone, image, who, time);
    }

    @Override
    protected boolean dark() {
        return true;
    }

    @Override
    protected void paint(GuiGraphics g, int x0, int y0, int w0, int h0) {
        g.fill(x0, y0, x0 + w0, y0 + h0, -16777216);
    }

    @Override
    protected void shown() {
        this.load();
    }

    @Override
    protected void hidden() {
        this.token++;
        if (this.ready) {
            Minecraft.getInstance().getTextureManager().release(FULL);
        }

        this.ready = false;
    }

    @Nullable
    private Path path() {
        return this.index >= 0 && this.index < this.list.size() ? this.list.get(this.index) : null;
    }

    private void load() {
        Path path = this.path();
        if (path != null) {
            int mark = ++this.token;
            CompletableFuture.<NativeImage>supplyAsync(() -> {
                BufferedImage read = Photos.read(path, 640);
                return read == null ? null : Photos.toNative(Photos.fit(read, 640));
            }, Util.backgroundExecutor()).thenAccept(made -> Minecraft.getInstance().execute(() -> this.loaded(made, mark)));
        }
    }

    private void loaded(@Nullable NativeImage made, int mark) {
        if (made != null) {
            if (mark != this.token) {
                made.close();
            } else {
                DynamicTexture texture = new DynamicTexture(() -> "isaacphone_tex", made);
                Minecraft.getInstance().getTextureManager().register(FULL, texture);
                this.tw = made.getWidth();
                this.th = made.getHeight();
                this.ready = true;
            }
        }
    }

    private void step(int by) {
        if (this.list.size() >= 2) {
            int next = Math.floorMod(this.index + by, this.list.size());
            if (next != this.index) {
                this.index = next;
                this.armed = false;
                this.hidden();
                this.load();
            }
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        boolean back = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
        skin.back(g, this.x + 7, this.y + 5, back);
        Path path = this.path();
        long when = this.image > 0 ? this.time : (path == null ? 0L : Gallery.taken(path));
        String title = when == 0L ? "" : (Ui.brief(when).equals(Ui.clock(when)) ? Ui.clock(when) : Ui.when(when).getString() + " " + Ui.clock(when));
        if (this.image > 0 && !this.who.isEmpty()) {
            title = this.who + " · " + title;
        }

        this.fit(g, Ui.bold(title), this.x + this.w / 2.0F, this.y + 6, this.w - 60, -1, false);
        if (this.list.size() > 1) {
            Ui.right(g, Component.literal(this.index + 1 + "/" + this.list.size()), this.x + this.w - 7, this.y + 6, -1711276033);
        }

        int top = this.y + 22;
        int bottom = this.y + this.h - 36;
        Pictures.Slot slot = this.image > 0 ? Pictures.image(this.image) : (this.ready ? new Pictures.Slot(FULL, this.tw, this.th) : null);
        if (slot != null) {
            float box = this.w - 4;
            float tall = bottom - top;
            float ratio = (float)slot.width() / Math.max(1, slot.height());
            float dw = box;
            float dh = box / ratio;
            if (dh > tall) {
                dh = tall;
                dw = tall * ratio;
            }

            float cx = this.x + this.w / 2.0F;
            float cy = (top + bottom) / 2.0F;
            Ui.picture(g, slot, cx - dw / 2.0F, cy - dh / 2.0F, cx + dw / 2.0F, cy + dh / 2.0F, 3.0F);
        } else {
            Ui.center(g, this.tr("isaacphone.bird.loading", new Object[0]), this.x + this.w / 2, (top + bottom) / 2 - 4, -1711276033);
        }

        if (this.list.size() > 1) {
            boolean prev = this.phone.hit(this.x, top, this.x + 22, bottom, () -> this.step(-1));
            boolean next = this.phone.hit(this.x + this.w - 22, top, this.x + this.w, bottom, () -> this.step(1));
            if (prev) {
                Glyphs.BACK.center(g, this.x + 9, (top + bottom) / 2.0F, 9.0F, -855638017);
            }

            if (next) {
                Glyphs.NEXT.center(g, this.x + this.w - 9, (top + bottom) / 2.0F, 9.0F, -855638017);
            }
        }

        this.actions(g, path);
    }

    private void actions(GuiGraphics g, @Nullable Path path) {
        int top = this.y + this.h - 32;
        g.fill(this.x, top - 3, this.x + this.w, this.y + this.h, -435154924);
        if (this.image > 0) {
            this.tool(g, this.x + this.w / 2.0F, top, Glyphs.PHOTO, "isaacphone.viewer.save", false, () -> ChatPhotos.save(this.image));
        } else if (path != null) {
            int count = this.mine ? 4 : 3;
            float cell = (float)this.w / count;
            this.tool(
                g,
                this.x + cell * 0.5F,
                top,
                Glyphs.SEND,
                "isaacphone.viewer.send",
                false,
                () -> this.phone.push(new PickPage(this.phone, "isaacphone.viewer.send_to", number -> ChatPhotos.send(this.phone, number, path)))
            );
            this.tool(g, this.x + cell * 1.5F, top, Glyphs.BIRD, "isaacphone.viewer.post", false, () -> this.post(path));
            this.tool(g, this.x + cell * 2.5F, top, Glyphs.PERSON, "isaacphone.viewer.profile", false, () -> {
                ProfilePhotoPage page = new ProfilePhotoPage(this.phone);
                this.phone.push(page);
                page.picked(path);
            });
            if (this.mine) {
                this.tool(
                    g,
                    this.x + cell * 3.5F,
                    top,
                    Glyphs.TRASH,
                    this.armed ? "isaacphone.viewer.delete_sure" : "isaacphone.viewer.delete",
                    this.armed,
                    () -> this.delete(path)
                );
            }
        }
    }

    private void tool(GuiGraphics g, float cx, int top, Glyph glyph, String key, boolean danger, Runnable run) {
        PhoneSkin skin = this.skin();
        int half = Math.min(18, Math.round(this.w / 8.0F) - 1);
        boolean hot = this.phone.hit(Math.round(cx - half), top, Math.round(cx + half), top + 30, run);
        int ink = danger ? skin.negative() : (hot ? -1 : -2959906);
        glyph.center(g, cx, top + 8, 10.0F, ink);
        this.fit(g, this.tr(key, new Object[0]), cx, top + 17, half * 2, ink, false);
    }

    private void post(Path path) {
        if (!PhoneClient.bird || !PhoneClient.images) {
            this.phone.notice(this.tr("isaacphone.notice.images_off", new Object[0]));
        } else if (BirdClient.me == null) {
            this.phone.notice(this.tr("isaacphone.notice.bird_account", new Object[0]));
        } else {
            BirdPostPage page = new BirdPostPage(this.phone);
            this.phone.push(page);
            page.attach(path);
        }
    }

    private void delete(Path path) {
        if (!this.armed) {
            this.armed = true;
        } else {
            this.armed = false;
            Gallery.delete(path);
            this.list = Gallery.list();
            if (this.list.isEmpty()) {
                this.phone.back();
            } else {
                this.index = Math.min(this.index, this.list.size() - 1);
                this.hidden();
                this.load();
                this.phone.notice(this.tr("isaacphone.viewer.deleted", new Object[0]));
            }
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.step(delta > 0.0 ? -1 : 1);
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 263) {
            this.step(-1);
        } else {
            if (key != 262) {
                return false;
            }

            this.step(1);
        }

        return true;
    }
}
