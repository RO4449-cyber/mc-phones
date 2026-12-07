package com.isacc.phone.client.ui;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.Uploads;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class ProfilePhotoPage extends Page implements Drops {
    private static final Identifier PREVIEW = IsaacPhone.id("photo_preview");
    private static final int ROW = 20;
    @Nullable
    private Photos.Prepared pending;
    private boolean working;
    private boolean busy;

    public ProfilePhotoPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    public void dropped(Path path) {
        this.picked(path);
    }

    public void picked(Path path) {
        if (PhoneClient.images && !this.working && !this.busy) {
            this.working = true;
            Photos.prepare(path, true, PhoneClient.imageKB * 1024).thenAccept(prepared -> Minecraft.getInstance().execute(() -> {
                this.working = false;
                if (prepared == null) {
                    this.phone.notice(this.tr("isaacphone.notice.image_open", new Object[0]));
                } else {
                    Minecraft.getInstance().getTextureManager().register(PREVIEW, new DynamicTexture(() -> "isaacphone_tex", prepared.preview()));
                    this.pending = prepared;
                }
            }));
        }
    }

    private void use() {
        Photos.Prepared photo = this.pending;
        if (photo != null && !this.busy) {
            this.busy = true;
            Uploads.send(photo.bytes(), 0, id -> {
                this.busy = false;
                this.pending = null;
                if (id > 0) {
                    Pictures.received(id, photo.bytes());
                    PhoneClient.photo = id;
                    this.phone.notice(this.tr("isaacphone.photo.updated", new Object[0]));
                }
            });
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.photo.title", new Object[0]).getString(), true);
        int cx = this.x + this.w / 2;
        int cy = top + 38;
        UUID me = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        float corner = skin.dashboard() ? 20.0F : 30.0F;
        if (this.pending != null) {
            Ui.photo(g, new Pictures.Slot(PREVIEW, this.pending.preview().getWidth(), this.pending.preview().getHeight()), cx, cy, 30.0F, corner);
        } else {
            skin.avatar(g, me, "", cx - 30, cy - 30, 60, skin.page());
        }

        Ui.outline(g, cx - 31.5F, cy - 31.5F, cx + 31.5F, cy + 31.5F, corner + 1.5F, 1.2F, 872415231);
        int yy = cy + 40;
        if (!PhoneClient.images) {
            Ui.centered(g, this.tr("isaacphone.notice.images_off", new Object[0]), cx, yy, this.w - 16, skin.faint());
        } else if (this.working || this.busy) {
            Ui.center(g, this.tr(this.busy ? "isaacphone.bird.sending" : "isaacphone.bird.preparing", new Object[0]), cx, yy + 4, skin.dim());
        } else if (this.pending != null) {
            int mid = this.x + this.w / 2;
            boolean ok = this.phone.hit(this.x + 6, yy, mid - 2, yy + 18, this::use);
            skin.chip(g, this.x + 6, yy, mid - 2, yy + 18, false, ok);
            this.fit(g, this.tr("isaacphone.photo.use", new Object[0]), (this.x + 6 + mid - 2) / 2.0F, yy + 5, mid - this.x - 12, skin.accent(), false);
            boolean cancel = this.phone.hit(mid + 2, yy, this.x + this.w - 6, yy + 18, () -> this.pending = null);
            skin.chip(g, mid + 2, yy, this.x + this.w - 6, yy + 18, false, cancel);
            this.fit(
                g,
                this.tr("isaacphone.edit.cancel", new Object[0]),
                (mid + 2 + this.x + this.w - 6) / 2.0F,
                yy + 5,
                this.x + this.w - mid - 12,
                skin.text(),
                false
            );
        } else {
            int rows = PhoneClient.photo > 0 ? 2 : 1;
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + rows * 20, 9.0F, false);
            boolean choose = this.phone.hit(this.x + 6, yy, this.x + this.w - 6, yy + 20, () -> this.phone.push(new PhotoPickerPage(this.phone, this::picked)));
            if (choose) {
                skin.rowHover(g, this.x + 6, yy, this.x + this.w - 6, yy + 20);
            }

            Ui.text(g, Ui.clip(this.tr("isaacphone.photo.choose", new Object[0]).getString(), this.w - 26), this.x + 13, yy + 6, skin.accent());
            if (rows > 1) {
                skin.panelSeparator(g, this.x + 13, yy + 20 - 1, this.x + this.w - 6);
                boolean remove = this.phone.hit(this.x + 6, yy + 20, this.x + this.w - 6, yy + 40, () -> {
                    PhoneClient.act(ActionPacket.Op.PHOTO_CLEAR);
                    PhoneClient.photo = 0;
                });
                if (remove) {
                    skin.rowHover(g, this.x + 6, yy + 20, this.x + this.w - 6, yy + 40);
                }

                Ui.text(g, Ui.clip(this.tr("isaacphone.photo.remove", new Object[0]).getString(), this.w - 26), this.x + 13, yy + 20 + 6, skin.negative());
            }

            Ui.paragraph(g, this.tr("isaacphone.photo.note", new Object[0]), this.x + 8, yy + rows * 20 + 8, this.w - 16, skin.faint());
        }
    }
}
