package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.PhoneLang;
import com.isacc.phone.client.Tones;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class SettingsPage extends Page {
    private static final int ROW = 20;
    private static final int NUMBER = 28;
    private static final int CARD = 34;
    private static final int GAP = 7;
    private final Page.Scroll scroll = new Page.Scroll();

    public SettingsPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.settings.title", new Object[0]).getString(), true);
        int bottom = this.y + this.h;
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);
        int start = top + 4 - this.scroll.at();
        Runnable copier = () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(Numbers.pretty(PhoneClient.number));
            this.phone.notice(this.tr("isaacphone.notice.copied", new Object[0]));
        };
        int yy;
        if (skin.dashboard()) {
            boolean copy = this.phone.hit(this.x + 6, start, this.x + this.w - 6, start + 34, copier);
            skin.numberCard(
                g,
                this.x + 6,
                start,
                this.x + this.w - 6,
                start + 34,
                this.tr("isaacphone.settings.number", new Object[0]),
                Numbers.pretty(PhoneClient.number),
                copy
            );
            yy = start + 41;
            skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 80, 9.0F, false);
        } else {
            skin.panel(g, this.x + 6, start, this.x + this.w - 6, start + 28 + 80, 9.0F, false);
            boolean copy = this.phone.hit(this.x + 6, start, this.x + this.w - 6, start + 28, copier);
            if (copy) {
                skin.rowHover(g, this.x + 6, start, this.x + this.w - 6, start + 28);
            }

            skin.settingIcon(g, Glyphs.HASH, -13318311, this.x + 17, start + 14.0F);
            Ui.text(g, this.tr("isaacphone.settings.number", new Object[0]), this.x + 29, start + 5, skin.dim());
            Ui.text(g, Ui.bold(Numbers.pretty(PhoneClient.number)), this.x + 29, start + 16, skin.text());
            skin.panelSeparator(g, this.x + 29, start + 28 - 1, this.x + this.w - 6);
            yy = start + 28;
        }

        int tone = (Integer)ClientConfig.RINGTONE.get();
        this.value(
            g, yy, Glyphs.BELL, -50340, "isaacphone.settings.ringtone", this.tr(skin.sounds().ringtoneKey(tone), new Object[0]).getString(), true, () -> {
                int next = ((Integer)ClientConfig.RINGTONE.get() + 1) % 3;
                ClientConfig.RINGTONE.set(next);
                ClientConfig.SPEC.save();
                Tones.ringtone(next);
            }
        );
        yy += 20;
        this.toggle(g, yy, Glyphs.SPEAKER, -13586233, "isaacphone.settings.realistic", (Boolean)ClientConfig.REALISTIC.get(), true, () -> {
            ClientConfig.REALISTIC.set(!(Boolean)ClientConfig.REALISTIC.get());
            ClientConfig.SPEC.save();
        });
        yy += 20;
        this.value(g, yy, Glyphs.GLOBE, -12743681, "isaacphone.settings.language", this.language(), true, () -> {
            int at = ClientConfig.LANGUAGES.indexOf(ClientConfig.LANGUAGE.get());
            ClientConfig.LANGUAGE.set(ClientConfig.LANGUAGES.get((at + 1) % ClientConfig.LANGUAGES.size()));
            ClientConfig.SPEC.save();
        });
        yy += 20;
        this.toggle(g, yy, Glyphs.LETTERS, -1535698, "isaacphone.settings.font", (Boolean)ClientConfig.MALI.get(), false, () -> {
            ClientConfig.MALI.set(!(Boolean)ClientConfig.MALI.get());
            ClientConfig.SPEC.save();
            this.phone.refresh();
        });
        yy += 27;
        int personal = PhoneClient.images ? 2 : 1;
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20 * personal, 9.0F, false);
        if (PhoneClient.images) {
            this.link(g, yy, Glyphs.PERSON, -41830, "isaacphone.settings.photo", false, true, () -> this.phone.push(new ProfilePhotoPage(this.phone)));
            yy += 20;
        }

        this.link(g, yy, Glyphs.PHOTO, -15092279, "isaacphone.settings.wallpaper", false, false, () -> this.phone.push(new WallpaperPage(this.phone)));
        yy += 27;
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 80, 9.0F, false);
        this.toggle(g, yy, Glyphs.BELL_OFF, -41350, "isaacphone.settings.silent", (Boolean)ClientConfig.SILENT.get(), true, () -> {
            ClientConfig.SILENT.set(!(Boolean)ClientConfig.SILENT.get());
            ClientConfig.SPEC.save();
        });
        yy += 20;
        this.link(
            g, yy, Glyphs.MOON, -7447305, "isaacphone.settings.dnd", (Boolean)ClientConfig.DND.get(), true, () -> this.phone.push(new DndPage(this.phone))
        );
        yy += 20;
        this.toggle(g, yy, Glyphs.CHAT, -24822, "isaacphone.settings.popups", (Boolean)ClientConfig.POPUPS.get(), true, () -> {
            ClientConfig.POPUPS.set(!(Boolean)ClientConfig.POPUPS.get());
            ClientConfig.SPEC.save();
        });
        yy += 20;
        this.toggle(g, yy, Glyphs.HIDE, -10785905, "isaacphone.settings.hide", PhoneClient.hidden, false, () -> {
            PhoneClient.hidden = !PhoneClient.hidden;
            PhoneClient.act(PhoneClient.hidden ? ActionPacket.Op.HIDE_ON : ActionPacket.Op.HIDE_OFF);
        });
        yy += 27;
        skin.panel(g, this.x + 6, yy, this.x + this.w - 6, yy + 20, 9.0F, false);
        this.value(
            g,
            yy,
            Glyphs.BLOCK,
            -7696999,
            "isaacphone.settings.blocked",
            String.valueOf(PhoneClient.blocked.size()),
            false,
            () -> this.phone.push(new BlockedPage(this.phone))
        );
        yy += 30;
        Ui.center(g, Component.literal(skin.signature()), this.x + this.w / 2, yy, skin.faint());
        yy += 14;
        this.phone.unclip(g);
        this.scroll.content = yy - start;
        this.scroll.view = bottom - top;
        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    private String language() {
        String code = (String)ClientConfig.LANGUAGE.get();
        if ("auto".equals(code)) {
            return this.tr("isaacphone.settings.language.auto", new Object[0]).getString();
        } else {
            String name = PhoneLang.name(code);
            int room = this.w - 49 - this.font.width(this.tr("isaacphone.settings.language", new Object[0]));
            return this.font.width(name) <= room ? name : code.substring(0, 2).toUpperCase(Locale.ROOT);
        }
    }

    private void value(GuiGraphics g, int ry, Glyph glyph, int color, String key, String value, boolean line, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        skin.settingIcon(g, glyph, color, this.x + 17, ry + 10.0F);
        int vw = Math.min(this.font.width(value), 52);
        Ui.text(g, Ui.clip(this.tr(key, new Object[0]).getString(), this.w - 44 - vw), this.x + 29, ry + 6, skin.text());
        Ui.text(g, Ui.clip(value, 52), this.x + this.w - 12 - vw, ry + 6, skin.dim());
        if (line) {
            skin.panelSeparator(g, this.x + 29, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    private void link(GuiGraphics g, int ry, Glyph glyph, int color, String key, boolean on, boolean line, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        skin.settingIcon(g, glyph, color, this.x + 17, ry + 10.0F);
        Ui.text(g, Ui.clip(this.tr(key, new Object[0]).getString(), this.w - 52), this.x + 29, ry + 6, skin.text());
        if (on) {
            Ui.circle(g, this.x + this.w - 22, ry + 10.0F, 2.0F, skin.accent());
        }

        Glyphs.NEXT.center(g, this.x + this.w - 13, ry + 10.0F, 7.0F, hot ? skin.text() : skin.faint());
        if (line) {
            skin.panelSeparator(g, this.x + 29, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    private void toggle(GuiGraphics g, int ry, Glyph glyph, int color, String key, boolean on, boolean line, Runnable run) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 20, run);
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 20);
        }

        skin.settingIcon(g, glyph, color, this.x + 17, ry + 10.0F);
        Ui.text(g, Ui.clip(this.tr(key, new Object[0]).getString(), this.w - 57), this.x + 29, ry + 6, skin.text());
        skin.toggle(g, this.x + this.w - 28, ry + 4, on);
        if (line) {
            skin.panelSeparator(g, this.x + 29, ry + 20 - 1, this.x + this.w - 6);
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
