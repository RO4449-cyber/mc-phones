package com.mcphones.client;

import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.client.skin.Skins;
import com.mcphones.client.ui.Glyphs;
import com.mcphones.client.ui.PhoneScreen;
import com.mcphones.client.ui.Ui;
import com.mcphones.net.CallPacket;
import com.mcphones.server.Calls;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class Hud {
    public static void render(GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        PhoneClient.CallView call = PhoneClient.call;
        if (!mc.options.hideGui && !(mc.screen instanceof PhoneScreen)) {
            if (call.state() != Calls.State.IDLE && call.state() != Calls.State.INCOMING) {
                PhoneSkin skin = Skins.current();
                long now = Util.getMillis();
                String heading = call.title() != null ? call.title() : skin.tr("mcphones.call.group").getString();
                String who = call.group()
                    ? heading + " (" + (call.members().size() + 1) + ")"
                    : (call.title() != null ? call.title() : PhoneClient.name(call.number(), call.label()));
                String name = Ui.clip(who, 90);
                List<String> talkers = talkers(call);

                Component status = switch (call.state()) {
                    case LIVE -> Component.literal(!talkers.isEmpty() && call.group() ? Ui.clip(String.join(", ", talkers), 90) : Ui.duration(call.seconds()));
                    case OUTGOING -> skin.tr("mcphones.call.calling");
                    case RECORDING -> Component.empty().append(skin.tr("mcphones.call.recording")).append(" " + Ui.duration(call.seconds()));
                    default -> skin.tr(PhoneClient.endKey(call.end()));
                };
                boolean speaking = !talkers.isEmpty();
                int bars = speaking ? 11 : 0;
                int w = 26 + Ui.font().width(name) + 8 + Ui.font().width(status) + bars;
                int x = 6;
                int y = 6;
                skin.pill(g, x, y, x + w, y + 16, call.state() == Calls.State.ENDED);
                Ui.text(g, name, x + 21, y + 4, skin.pillText());
                int sx = x + 21 + Ui.font().width(name) + 6;
                Ui.text(g, status, sx, y + 4, speaking && call.group() ? skin.speakingColor() : skin.pillDim());
                if (speaking) {
                    skin.soundBars(g, sx + Ui.font().width(status) + 4, y + 8, now, skin.speakingColor());
                }

                int ix = x + w + 9;
                if (call.state() == Calls.State.LIVE) {
                    if (call.mic() == 1) {
                        skin.button(g, ix, y + 8, 7.0F, PhoneSkin.Button.MUTED, false);
                        ix += 17;
                    } else if (call.mic() == 2) {
                        skin.callOption(g, ix, y + 8, 7.0F, Glyphs.ROOM, true, false);
                        ix += 17;
                    }

                    if (call.out() == 1) {
                        skin.callOption(g, ix, y + 8, 7.0F, Glyphs.SPEAKER_OFF, true, false);
                    } else if (call.out() == 2) {
                        skin.callOption(g, ix, y + 8, 7.0F, Glyphs.SPEAKER, true, false);
                    }
                }

                String banner = PhoneClient.banner();
                if (banner != null) {
                    int bw = Ui.font().width(banner) + 16;
                    skin.banner(g, x, y + 20, x + bw, y + 34, Component.literal(banner));
                }

                if (call.state() == Calls.State.LIVE) {
                    window(g, call, width, now);
                }
            }
        }
    }

    /**
     * FaceTime window: the person you're talking to, big, with you in a small corner tile.
     * Stays on screen while the phone is closed so you can walk, mine and fight mid-call.
     */
    private static void window(GuiGraphics g, PhoneClient.CallView call, int width, long now) {
        if (!Video.layout(call)) {
            return;
        }

        CallPacket.Member other = Video.showing(call);
        if (other == null && !call.members().isEmpty()) {
            other = call.members().get(0);
        }

        if (other == null) {
            return;
        }

        PhoneSkin skin = Skins.current();
        boolean talking = call.talking(other.slot());
        int w = Mth.clamp(width / 4, 96, 170);
        int h = other.video() == 2 ? w * 10 / 16 : w * 4 / 3;
        int x = width - w - 10;
        int y = 10;
        float r = 12.0F;
        // Soft shadow, then a ring that lights up green while they talk.
        Ui.round(g, x - 2.0F, y, x + w + 2.0F, y + h + 4.0F, r + 2.0F, 0x50000000);
        Ui.round(g, x - 1.5F, y - 1.5F, x + w + 1.5F, y + h + 1.5F, r + 1.5F, talking ? 0xFF30D158 : 0x66FFFFFF);
        Video.tile(g, other, x, y, x + w, y + h, r, talking, now);

        // Name and timer over a top fade.
        g.fillGradient(x + 2, y + 1, x + w - 2, y + 22, 0x99000000, 0);
        Glyphs.VIDEO.center(g, x + 10, y + 8, 7.0F, 0xFF30D158);
        String name = PhoneClient.name(other.number(), other.label());
        Ui.text(g, Ui.bold(Ui.clip(name, w - 56)), x + 18, y + 4, 0xFFFFFFFF);
        String time = Ui.duration(call.seconds());
        Ui.text(g, time, x + w - 6 - Ui.font().width(time), y + 4, 0xCCFFFFFF);

        // You, in the bottom-right corner.
        if (Video.on()) {
            int sw = Math.max(30, w * 3 / 10);
            int sh = Video.mine() == 2 ? sw * 10 / 16 : sw * 4 / 3;
            int px = x + w - sw - 5;
            int py = y + h - sh - 5;
            Ui.round(g, px - 1.0F, py - 1.0F, px + sw + 1.0F, py + sh + 1.0F, 7.0F, 0xCCFFFFFF);
            Video.self(g, px, py, px + sw, py + sh, 6.0F, call.slot(), now);
        }

        if (call.mic() == 1) {
            Ui.circle(g, x + 12, y + h - 12, 7.0F, 0xE6FFFFFF);
            Glyphs.MIC_OFF.center(g, x + 12, y + h - 12, 8.0F, 0xFF1C1C1E);
        }

        // Key hints under the window.
        Component hint = skin.tr(
            "mcphones.facetime.hint",
            Keys.MUTE.getTranslatedKeyMessage().getString(),
            Keys.HANG_UP.getTranslatedKeyMessage().getString(),
            Keys.OPEN.getTranslatedKeyMessage().getString()
        );
        int hw = Ui.font().width(hint);
        float scale = Math.min(1.0F, (w + 20.0F) / Math.max(1, hw + 10));
        int hx = x + w / 2;
        int hy = y + h + 6;
        Ui.round(g, hx - (hw + 10) * scale / 2.0F, hy, hx + (hw + 10) * scale / 2.0F, hy + 12 * scale, 6.0F * scale, 0x99000000);
        PhoneSkin.fit(g, hint, hx, hy + 2.0F * scale, Math.round(w + 20.0F), 0xE6FFFFFF, false);
    }

    private static List<String> talkers(PhoneClient.CallView call) {
        List<String> out = new ArrayList<>();
        if (call.state() != Calls.State.LIVE) {
            return out;
        } else {
            for (CallPacket.Member m : call.members()) {
                if (call.talking(m.slot())) {
                    out.add(
                        m.number().isEmpty() && m.label() == null
                            ? Skins.current().tr("mcphones.call.unknown").getString()
                            : PhoneClient.name(m.number(), m.label())
                    );
                }
            }

            return out;
        }
    }

    private Hud() {
    }
}
