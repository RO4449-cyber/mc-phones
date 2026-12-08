package com.mcphones.client.ui;

import net.minecraft.client.gui.components.MultiLineEditBox;

import com.mcphones.MCPhones;
import com.mcphones.client.BirdClient;
import com.mcphones.client.PhoneClient;
import com.mcphones.client.Photos;
import com.mcphones.client.Pictures;
import com.mcphones.client.Uploads;
import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.net.ActionPacket;
import com.mcphones.net.BirdPacket;
import com.mcphones.net.HelloPacket;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class BirdPostPage extends Page implements Drops {
    private static final Identifier PREVIEW = MCPhones.id("post_preview");
    private MultiLineEditBox editor;
    private String text = "";
    @Nullable
    private Photos.Prepared photo;
    private boolean working;
    private boolean busy;
    @Nullable
    private HelloPacket.Service as;

    public BirdPostPage(PhoneScreen phone) {
        super(phone);
    }

    public void as(@Nullable HelloPacket.Service service) {
        this.as = service;
    }

    @Nullable
    private HelloPacket.Service next(List<HelloPacket.Service> staffed) {
        int at = this.as == null ? -1 : staffed.indexOf(this.as);
        return at + 1 < staffed.size() ? staffed.get(at + 1) : null;
    }

    @Override
    protected void init() {
        this.editor = this.phone.widget(BirdEditor.create(this.font, this.x + 25, this.y + 24, this.w - 29, 62, this.tr("mcphones.bird.hint", new Object[0])));
        this.editor.setCharacterLimit(200);
        this.editor.setValue(this.text);
        this.editor.setValueListener(s -> this.text = s);
        this.phone.focus(this.editor);
    }

    public void write(String value) {
        this.text = value;
        if (this.editor != null) {
            this.editor.setValue(value);
        }
    }

    private boolean ready() {
        return !this.busy && !this.working && (!this.text.isBlank() || this.photo != null);
    }

    @Override
    public void dropped(Path path) {
        this.attach(path);
    }

    public void attach(Path path) {
        if (PhoneClient.images && !this.working) {
            this.working = true;
            Photos.prepare(path, false, PhoneClient.imageKB * 1024).thenAccept(prepared -> Minecraft.getInstance().execute(() -> {
                this.working = false;
                if (prepared == null) {
                    this.phone.notice(this.tr("mcphones.notice.image_open", new Object[0]));
                } else {
                    Minecraft.getInstance().getTextureManager().register(PREVIEW, new DynamicTexture(() -> "mcphones_tex", prepared.preview()));
                    this.photo = prepared;
                }
            }));
        }
    }

    private void post() {
        if (this.ready()) {
            Photos.Prepared attached = this.photo;
            String body = this.text.trim();
            String by = this.as == null ? "" : this.as.number();
            if (attached == null) {
                PhoneClient.act(ActionPacket.Op.BIRD_POST, "0:0:" + by, body);
                this.phone.back();
            } else {
                this.busy = true;
                Uploads.send(attached.bytes(), 1, id -> {
                    this.busy = false;
                    if (id > 0) {
                        Pictures.received(id, attached.bytes());
                        PhoneClient.act(ActionPacket.Op.BIRD_POST, "0:" + id + ":" + by, body);
                        if (this.phone.page() == this) {
                            this.phone.back();
                        }
                    }
                });
            }
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        boolean back = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
        skin.back(g, this.x + 7, this.y + 5, back);
        Component send = Ui.strong(this.tr("mcphones.bird.post", new Object[0]));
        int sw = this.font.width(send);
        boolean ok = this.ready();
        boolean hot = ok && this.phone.hit(this.x + this.w - sw - 12, this.y, this.x + this.w, this.y + 20, this::post);
        Ui.right(g, send, this.x + this.w - 7, this.y + 6, !ok ? skin.faint() : (hot ? -29510 : skin.bird()));
        Component head = Ui.bold(this.tr("mcphones.bird.new", new Object[0]).getString());
        if (this.font.width(head) <= this.w - 2 * (sw + 14)) {
            skin.title(g, head, this.x + this.w / 2, this.y + 6);
        }

        g.fill(this.x, this.y + 19, this.x + this.w, this.y + 20, skin.rule());
        BirdPacket.Account me = BirdClient.me;
        List<HelloPacket.Service> staffed = PhoneClient.staffed();
        this.as = PhoneClient.staffed(this.as);
        if (this.as != null) {
            skin.serviceAvatar(g, this.x + 6, this.y + 25, 16, skin.page());
        } else {
            skin.birdAvatar(g, me == null ? 0 : me.photo(), me == null ? "" : me.user(), this.x + 6, this.y + 25, 16, skin.page());
        }

        int py = this.y + 100;
        if (!staffed.isEmpty()) {
            String who = this.as != null
                ? this.tr("mcphones.bird.as", new Object[]{this.as.name()}).getString()
                : this.tr("mcphones.bird.as", new Object[]{me == null ? "" : "@" + me.user()}).getString();
            String shown = Ui.clip(who, this.w - 50);
            int cw = this.font.width(shown) + 20;
            boolean flip = this.phone.hit(this.x + 25, this.y + 101, this.x + 25 + cw, this.y + 113, () -> this.as = this.next(staffed));
            skin.chip(g, this.x + 25, this.y + 101, this.x + 25 + cw, this.y + 113, this.as != null, flip);
            Glyphs.SIREN.center(g, this.x + 32, this.y + 107, 6.0F, this.as != null ? -34179 : skin.dim());
            Ui.text(g, shown, this.x + 38, this.y + 103, skin.chipText(this.as != null));
            py = this.y + 118;
        }

        if (this.photo != null) {
            int ph = Math.round((this.w - 31) * 0.75F);
            skin.picture(
                g, this.x + 25, py, this.x + this.w - 6, py + ph, new Pictures.Slot(PREVIEW, this.photo.preview().getWidth(), this.photo.preview().getHeight())
            );
            boolean drop = this.phone.hit(this.x + this.w - 22, py + 2, this.x + this.w - 8, py + 16, () -> this.photo = null);
            skin.iconChip(g, this.x + this.w - 15, py + 9, Glyphs.CROSS, false, drop);
            py += ph + 6;
        }

        if (this.busy || this.working) {
            Ui.center(g, this.tr(this.busy ? "mcphones.bird.sending" : "mcphones.bird.preparing", new Object[0]), this.x + this.w / 2, py + 4, skin.dim());
        } else if (PhoneClient.images && this.photo == null) {
            Component label = this.tr("mcphones.bird.photo", new Object[0]);
            int bw = this.font.width(label) + 24;
            boolean pick = this.phone.hit(this.x + 25, py, this.x + 25 + bw, py + 16, () -> this.phone.push(new PhotoPickerPage(this.phone, this::attach)));
            skin.panel(g, this.x + 25, py, this.x + 25 + bw, py + 16, 8.0F, pick);
            Glyphs.PHOTO.center(g, this.x + 35, py + 8, 8.0F, skin.bird());
            Ui.text(g, label, this.x + 43, py + 4, skin.text());
        }
    }
}
