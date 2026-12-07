package com.isacc.phone.client;

import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.Glyphs;
import com.isacc.phone.client.ui.PhoneScreen;
import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.CallPacket;
import com.isacc.phone.server.Calls;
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
                String heading = call.title() != null ? call.title() : skin.tr("isaacphone.call.group").getString();
                String who = call.group()
                    ? heading + " (" + (call.members().size() + 1) + ")"
                    : (call.title() != null ? call.title() : PhoneClient.name(call.number(), call.label()));
                String name = Ui.clip(who, 90);
                List<String> talkers = talkers(call);

                Component status = switch (call.state()) {
                    case LIVE -> Component.literal(!talkers.isEmpty() && call.group() ? Ui.clip(String.join(", ", talkers), 90) : Ui.duration(call.seconds()));
                    case OUTGOING -> skin.tr("isaacphone.call.calling");
                    case RECORDING -> Component.empty().append(skin.tr("isaacphone.call.recording")).append(" " + Ui.duration(call.seconds()));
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

    private static void window(GuiGraphics g, PhoneClient.CallView call, int width, long now) {
        CallPacket.Member other = Video.showing(call);
        if (other != null) {
            boolean talking = call.talking(other.slot());
            int w = Mth.clamp(width / 5, 64, 128);
            int h = other.video() == 2 ? w * 10 / 16 : w * 4 / 3;
            int x = width - w - 8;
            int y = 8;
            Ui.round(g, x - 1.5F, y - 1.5F, x + w + 1.5F, y + h + 1.5F, 8.5F, talking ? -13577896 : -1711276033);
            Video.tile(g, other, x, y, x + w, y + h, 7.0F, talking, now);
            g.fillGradient(x + 1, y + h - 14, x + w - 1, y + h, 0, -1728053248);
            Ui.text(g, Ui.clip(PhoneClient.name(other.number(), other.label()), w - 10), x + 5, y + h - 11, -1);
        }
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
                            ? Skins.current().tr("isaacphone.call.unknown").getString()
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
