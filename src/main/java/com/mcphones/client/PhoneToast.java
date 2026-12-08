package com.mcphones.client;

import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.client.skin.Skins;
import com.mcphones.client.ui.Glyph;
import com.mcphones.client.ui.PhoneScreen;
import com.mcphones.client.ui.Ui;
import com.mcphones.server.Calls;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class PhoneToast implements Toast {
    private static final Object RINGING = new Object();
    private static final int WIDTH = 172;
    private static final int TEXT = 0;
    private static final int CALL = 1;
    private static final int BIRD = 2;
    private static final int NEWS = 3;
    private static final int APP = 4;
    private final int kind;
    private final String title;
    private final String text;
    @Nullable
    private final UUID id;
    private final int photo;
    @Nullable
    private Glyph glyph;
    private int color;
    private Visibility wantedVisibility = Visibility.SHOW;

    private PhoneToast(int kind, String title, String text, @Nullable UUID id, int photo) {
        this.kind = kind;
        this.title = title;
        this.text = text;
        this.id = id;
        this.photo = photo;
    }

    public static void app(Glyph glyph, int color, String title, String text) {
        PhoneToast toast = new PhoneToast(4, title, text, null, 0);
        toast.glyph = glyph;
        toast.color = color;
        Minecraft.getInstance().getToastManager().addToast(toast);
    }

    public static void message(String from, String text, @Nullable UUID id) {
        Minecraft.getInstance().getToastManager().addToast(new PhoneToast(0, from, text, id, 0));
    }

    public static void voicemail(String from, @Nullable UUID id) {
        Minecraft.getInstance().getToastManager().addToast(new PhoneToast(0, from, Skins.current().tr("mcphones.voicemail.new").getString(), id, 0));
    }

    public static void bird(String title, String text, int photo) {
        Minecraft.getInstance().getToastManager().addToast(new PhoneToast(2, title, text, null, photo));
    }

    public static void news(String from, String text) {
        Minecraft.getInstance().getToastManager().addToast(new PhoneToast(3, from, text, null, 0));
    }

    public static void ringing() {
        ToastManager toasts = Minecraft.getInstance().getToastManager();
        if (toasts.getToast(PhoneToast.class, RINGING) == null) {
            toasts.addToast(new PhoneToast(1, "", "", null, 0));
        }
    }

    @Override
    public Visibility getWantedVisibility() {
        return this.wantedVisibility;
    }

    @Override
    public void update(ToastManager toasts, long time) {
        if (this.kind == 1) {
            PhoneClient.CallView view = PhoneClient.call;
            boolean open = Minecraft.getInstance().screen instanceof PhoneScreen;
            this.wantedVisibility = view.state() == Calls.State.INCOMING && !open ? Visibility.SHOW : Visibility.HIDE;
        } else {
            this.wantedVisibility = time >= (this.kind != 3 && this.kind != 4 ? 5000L : 8000L) ? Visibility.HIDE : Visibility.SHOW;
        }
    }

    @Override
    public void render(GuiGraphics g, Font font, long time) {
        PhoneSkin skin = Skins.current();
        skin.toast(g, 172, 32);
        int bg = skin.toastBackground();
        if (this.kind == 1) {
            PhoneClient.CallView view = PhoneClient.call;
            String name = view.title() != null ? view.title() : PhoneClient.name(view.number(), view.label());
            skin.threadAvatar(g, view.number(), view.id(), view.number().isEmpty() ? "" : name, 6, 6, 20, bg);
            Ui.text(g, Ui.clip(name, 110), 32, 6, skin.toastText());
            Component hint = skin.tr("mcphones.toast.answer", Keys.OPEN.getTranslatedKeyMessage());
            Ui.text(g, hint, 32, 18, skin.toastDim());
            float pulse = (float)(Math.sin(time / 180.0) * 0.5 + 0.5);
            Ui.circle(g, 156.0F, 16.0F, 9.0F + pulse * 1.5F, Ui.alpha(skin.positive(), 0.35F + pulse * 0.2F));
            skin.button(g, 156.0F, 16.0F, 8.0F, PhoneSkin.Button.ACCEPT, false);
        } else {
            if (this.kind == 2) {
                skin.birdAvatar(g, this.photo, this.title, 6, 6, 20, bg);
            } else if (this.kind == 3) {
                skin.newsIcon(g, 16.0F, 16.0F, 20.0F);
            } else if (this.kind == 4 && this.glyph != null) {
                skin.appIcon(g, 16.0F, 16.0F, 20.0F, this.color, this.glyph);
            } else if (this.id != null) {
                skin.avatar(g, this.id, this.title, 6, 6, 20, bg);
            } else {
                skin.toastIcon(g, PhoneSkin.App.MESSAGES, 16.0F, 16.0F);
            }

            Ui.text(g, Ui.bold(Ui.clip(this.title, 120)), 32, 6, skin.toastText());
            Ui.text(g, Ui.clip(this.text, 132), 32, 18, skin.toastDim());
        }
    }

    @Override
    public Object getToken() {
        return this.kind == 1 ? RINGING : NO_TOKEN;
    }

    @Override
    public int width() {
        return 172;
    }
}
