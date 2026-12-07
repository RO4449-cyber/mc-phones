package com.isacc.phone.client.ui;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.BirdClient;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Photos;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.Uploads;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.BirdPacket;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public class BirdAccountPage extends Page implements Drops {
    private static final Identifier PREVIEW = IsaacPhone.id("bird_preview");
    private final boolean fresh;
    private String name;
    private String user;
    private EditBox nameBox;
    private EditBox userBox;
    @Nullable
    private Photos.Prepared pending;
    private boolean working;
    private boolean busy;
    private long sentAt;
    private String sent = "";

    public BirdAccountPage(PhoneScreen phone, boolean fresh) {
        super(phone);
        this.fresh = fresh;
        BirdPacket.Account me = BirdClient.me;
        this.name = me == null ? "" : me.name();
        this.user = me == null ? "" : me.user();
    }

    private int fields() {
        if (!this.fresh) {
            return this.y + 74;
        } else {
            Component separate = this.tr("isaacphone.bird.separate", new Object[0]);
            return this.y + 52 + this.font.split(separate, this.w - 16).size() * Ui.line(separate) + 5;
        }
    }

    @Override
    protected void init() {
        int top = this.fields();
        this.nameBox = this.phone.field(this.x + 13, top + 16, this.w - 26, this.name, 24);
        this.nameBox.setResponder(s -> this.name = s);
        this.userBox = this.phone.field(this.x + 20, top + 52, this.w - 33, this.user, 15);
        this.userBox.setFilter(s -> s.chars().allMatch(c -> c == 95 || c < 128 && Character.isLetterOrDigit(c)));
        this.userBox.setResponder(s -> this.user = s);
        this.phone.focus(this.nameBox);
    }

    private String handle() {
        return this.user.trim().toLowerCase(Locale.ROOT);
    }

    private boolean valid() {
        String u = this.handle();
        return u.length() >= 3 && u.length() <= 15;
    }

    private boolean waiting() {
        return this.busy || this.sentAt > 0L && Util.getMillis() - this.sentAt < 2500L;
    }

    private void submit() {
        if (this.valid() && !this.waiting()) {
            String u = this.handle();
            String n = this.name.trim();
            Photos.Prepared photo = this.pending;
            if (photo != null && !this.fresh) {
                this.busy = true;
                Uploads.send(photo.bytes(), 2, id -> {
                    this.busy = false;
                    this.pending = null;
                    if (id > 0) {
                        Pictures.received(id, photo.bytes());
                    }

                    this.send(u, n);
                });
            } else {
                this.send(u, n);
            }
        }
    }

    private void send(String u, String n) {
        this.sent = u;
        this.sentAt = Util.getMillis();
        PhoneClient.act(this.fresh ? ActionPacket.Op.BIRD_SIGNUP : ActionPacket.Op.BIRD_PROFILE, u, n);
    }

    @Override
    protected void tick() {
        BirdPacket.Account me = BirdClient.me;
        if (this.sentAt != 0L && me != null) {
            if (this.fresh) {
                this.sentAt = 0L;
                this.phone.replace(new BirdPage(this.phone));
            } else if (me.user().equals(this.sent)) {
                this.sentAt = 0L;
                this.phone.back();
            }
        }
    }

    @Override
    public void dropped(Path path) {
        this.picked(path);
    }

    public void picked(Path path) {
        if (!this.fresh && PhoneClient.images && !this.working && !this.busy) {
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

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        if (this.fresh) {
            this.header(g, this.tr("isaacphone.bird.join", new Object[0]).getString(), true);
            skin.birdIcon(g, cx, this.y + 36, 24.0F, false);
            int ty = this.y + 52;
            Component separate = this.tr("isaacphone.bird.separate", new Object[0]);
            int pitch = Ui.line(separate);

            for (FormattedCharSequence line : this.font.split(separate, this.w - 16)) {
                g.drawString(this.font, line, cx - this.font.width(line) / 2, ty, skin.dim(), false);
                ty += pitch;
            }
        } else {
            this.editHeader(g);
            this.avatar(g, cx, this.y + 24);
        }

        int top = this.fields();
        this.box(g, "isaacphone.bird.name", top, this.nameBox, this.handle());
        this.box(g, "isaacphone.bird.user", top + 36, this.userBox, this.tr("isaacphone.bird.user_rule", new Object[0]).getString());
        Ui.text(g, "@", this.x + 14, top + 52, skin.dim());
        if (this.fresh) {
            int by = top + 78;
            boolean ok = this.valid() && !this.waiting();
            boolean hot = ok && this.phone.hit(this.x + 7, by, this.x + this.w - 7, by + 18, this::submit);
            skin.chip(g, this.x + 7, by, this.x + this.w - 7, by + 18, false, hot);
            Component label = Ui.strong(this.tr(this.waiting() ? "isaacphone.bird.sending" : "isaacphone.bird.create", new Object[0]));
            this.fit(g, label, cx, by + 5, this.w - 20, ok ? skin.bird() : skin.faint(), false);
        }
    }

    private void editHeader(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        Component cancel = this.tr("isaacphone.edit.cancel", new Object[0]);
        boolean hotCancel = this.phone.hit(this.x, this.y, this.x + this.font.width(cancel) + 12, this.y + 20, this.phone::back);
        Ui.text(g, cancel, this.x + 7, this.y + 6, hotCancel ? skin.accentHot() : skin.accent());
        Component save = Ui.strong(this.tr("isaacphone.edit.save", new Object[0]));
        int saveW = this.font.width(save);
        boolean ok = this.valid() && !this.waiting() && !this.working;
        boolean hotSave = ok && this.phone.hit(this.x + this.w - saveW - 12, this.y, this.x + this.w, this.y + 20, this::submit);
        Ui.right(g, save, this.x + this.w - 7, this.y + 6, !ok ? skin.faint() : (hotSave ? -29510 : skin.bird()));
        String title = this.tr("isaacphone.bird.edit", new Object[0]).getString();
        if (this.font.width(Ui.bold(title)) <= this.w - this.font.width(cancel) - saveW - 30) {
            skin.title(g, Ui.bold(title), this.x + this.w / 2, this.y + 6);
        }
    }

    private void avatar(GuiGraphics g, int cx, int top) {
        PhoneSkin skin = this.skin();
        BirdPacket.Account me = BirdClient.me;
        int size = 34;
        if (this.pending != null) {
            Ui.photo(g, new Pictures.Slot(PREVIEW, this.pending.preview().getWidth(), this.pending.preview().getHeight()), cx, top + size / 2.0F, size / 2.0F);
        } else {
            skin.birdAvatar(g, me == null ? 0 : me.photo(), this.handle(), cx - size / 2, top, size, skin.page());
        }

        if (PhoneClient.images) {
            int ly = top + size + 4;
            Component change = this.tr(this.working ? "isaacphone.bird.preparing" : "isaacphone.photo.choose", new Object[0]);
            boolean removable = this.pending != null || me != null && me.photo() > 0;
            Component remove = this.tr("isaacphone.bird.photo_remove", new Object[0]);
            int cw = this.font.width(change);
            int rw = removable ? this.font.width(remove) + 10 : 0;
            int lx = cx - (cw + rw) / 2;
            boolean hot = this.phone.hit(lx - 2, ly - 2, lx + cw + 2, ly + 10, () -> this.phone.push(new PhotoPickerPage(this.phone, this::picked)));
            this.phone.hit(cx - size / 2, top, cx + size / 2, top + size, () -> this.phone.push(new PhotoPickerPage(this.phone, this::picked)));
            Ui.text(g, change, lx, ly, hot ? -29510 : skin.bird());
            if (removable) {
                int rx = lx + cw + 10;
                boolean off = this.phone.hit(rx - 2, ly - 2, rx + rw, ly + 10, () -> {
                    if (this.pending != null) {
                        this.pending = null;
                    } else {
                        PhoneClient.act(ActionPacket.Op.BIRD_PHOTO_CLEAR);
                    }
                });
                Ui.text(g, remove, rx, ly, off ? skin.text() : skin.negative());
            }
        }
    }

    private void box(GuiGraphics g, String label, int top, EditBox box, String hint) {
        Ui.text(g, this.tr(label, new Object[0]), this.x + 9, top, this.skin().dim());
        this.skin().field(g, this.x + 7, top + 11, this.x + this.w - 7, top + 27, box.isFocused());
        int left = box == this.userBox ? this.x + 20 : this.x + 14;
        if (box.getValue().isEmpty() && !hint.isEmpty()) {
            Ui.text(g, Ui.clip(hint, this.x + this.w - 12 - left), left, top + 16, this.skin().faint());
        }
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            this.submit();
            return true;
        } else if (key == 258) {
            this.phone.focus(this.nameBox.isFocused() ? this.userBox : this.nameBox);
            return true;
        } else {
            return false;
        }
    }
}
