package com.mcphones.client.ui;

import com.mcphones.client.PhoneClient;
import com.mcphones.client.Video;
import com.mcphones.client.skin.PhoneSkin;
import com.mcphones.net.ActionPacket;
import com.mcphones.net.CallPacket;
import com.mcphones.server.Calls;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public class CallPage extends Page {
    private static final int GRID = 4;
    private static final Glyph[] MIC = new Glyph[]{Glyphs.MIC, Glyphs.MIC_OFF, Glyphs.ROOM};
    private static final Glyph[] OUT = new Glyph[]{Glyphs.PHONE, Glyphs.SPEAKER_OFF, Glyphs.SPEAKER};
    private static final String[] MIC_KEYS = new String[]{"phone", "muted", "room"};
    private static final String[] OUT_KEYS = new String[]{"ear", "off", "loud"};
    private static final int NONE = 0;
    private static final int MIC_MENU = 1;
    private static final int OUT_MENU = 2;
    private static final int TALKING = -13577896;
    private long over;
    private int menu;
    private boolean tray;
    private boolean swapped;

    public CallPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected boolean dark() {
        return true;
    }

    public void menu(boolean mic) {
        if (PhoneClient.call.state() == Calls.State.LIVE) {
            this.menu = mic ? 1 : 2;
        }
    }

    @Override
    protected void paint(GuiGraphics g, int x0, int y0, int w0, int h0) {
        PhoneClient.CallView call = PhoneClient.call;
        long now = Util.getMillis();
        if (Video.layout(call) && (!call.group() || call.state() != Calls.State.LIVE)) {
            g.fill(x0, y0, x0 + w0, y0 + h0, -16250870);
            CallPacket.Member other = Video.showing(call);
            boolean mine = Video.on();
            if (other == null || this.swapped && mine) {
                if (mine) {
                    Video.self(g, x0, y0, x0 + w0, y0 + h0, 0.0F, call.slot(), now);
                }
            } else {
                Video.tile(g, other, x0, y0, x0 + w0, y0 + h0, 0.0F, call.talking(other.slot()), now);
            }

            g.fillGradient(x0, y0, x0 + w0, y0 + 48, -1728053248, 0);
            g.fillGradient(x0, y0 + h0 - 96, x0 + w0, y0 + h0, 0, -1291845632);
        } else {
            this.skin().callBackground(g, x0, y0, w0, h0, now);
        }
    }

    @Override
    protected void tick() {
        PhoneClient.CallView call = PhoneClient.call;
        if (call.state() != Calls.State.LIVE) {
            this.menu = 0;
            this.tray = false;
        }

        if (call.active()) {
            this.over = 0L;
        } else {
            this.swapped = false;
            long now = Util.getMillis();
            long keep = call.offersVoicemail() ? 8000L : 1500L;
            if (this.over == 0L) {
                this.over = now;
            } else if (now - this.over > keep && this.phone.page() == this) {
                this.phone.back();
            }
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneClient.CallView call = PhoneClient.call;
        long now = Util.getMillis();
        if (Video.layout(call)) {
            this.video(g, call, now);
            this.banner(g, call);
            if (this.menu != 0) {
                this.menu(g, call);
            }
        } else {
            PhoneSkin skin = this.skin();
            Calls.State state = call.state();
            int cx = this.x + this.w / 2;
            boolean group = call.group() && state != Calls.State.RECORDING && state != Calls.State.ENDED;
            if (state == Calls.State.ENDED && !call.group()) {
                this.ended(g, call);
                if (call.offersVoicemail()) {
                    String number = call.number();
                    this.button(g, cx, this.y + this.h - 26, 15, PhoneSkin.Button.VOICEMAIL, "mcphones.call.voicemail", this.w - 16,
                        () -> PhoneClient.act(ActionPacket.Op.VM_START, number));
                }
                return;
            }

            int info = group ? this.members(g, call, now) : this.person(g, call, state, now);
            Ui.center(g, this.status(call), cx, info, state == Calls.State.ENDED ? skin.callBad() : skin.callDim());
            Component warning = this.warning(call);
            if (warning != null) {
                List<FormattedCharSequence> lines = this.font.split(warning, this.w - 16);
                int pitch = Ui.line(warning);

                for (int i = 0; i < Math.min(lines.size(), group ? 1 : 2); i++) {
                    FormattedCharSequence line = lines.get(i);
                    g.drawString(this.font, line, cx - this.font.width(line) / 2, info + 12 + i * pitch, skin.warning(), false);
                }
            } else if (!group && state == Calls.State.LIVE && !call.members().isEmpty() && near(call.members().get(0).slot())) {
                Component tag = this.tr("mcphones.call.near", new Object[0]);
                int tw = Math.min(this.w - 12, this.font.width(tag) + 18);
                Ui.round(g, cx - tw / 2.0F, info + 11, cx + tw / 2.0F, info + 23, 6.0F, 654311423);
                Glyphs.GROUP.center(g, cx - tw / 2.0F + 8.0F, info + 17, 7.0F, skin.callText());
                Ui.text(g, Ui.clip(tag.getString(), tw - 18), cx - tw / 2 + 14, info + 13, skin.callText());
            }

            int by = this.y + this.h - 34;
            switch (state) {
                case INCOMING:
                    this.answer(g, by, now);
                    break;
                case OUTGOING:
                case LIVE:
                    this.controls(g, call, state, now);
                    break;
                case RECORDING:
                    this.button(g, cx - 28, by, 15, PhoneSkin.Button.CANCEL, "mcphones.call.cancel", () -> PhoneClient.act(ActionPacket.Op.VM_CANCEL));
                    this.button(g, cx + 28, by, 15, PhoneSkin.Button.SEND, "mcphones.call.send", () -> PhoneClient.act(ActionPacket.Op.VM_SEND));
                    break;
                default:
                    if (call.offersVoicemail()) {
                        String number = call.number();
                        this.button(
                            g,
                            cx,
                            this.y + this.h - 40,
                            15,
                            PhoneSkin.Button.VOICEMAIL,
                            "mcphones.call.voicemail",
                            this.w - 16,
                            () -> PhoneClient.act(ActionPacket.Op.VM_START, number)
                        );
                    }
            }

            this.banner(g, call);
            if (this.menu != 0) {
                this.menu(g, call);
            }
        }
    }

    private void ended(GuiGraphics g, PhoneClient.CallView call) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        String name = call.title() != null ? call.title() : PhoneClient.name(call.number(), call.label());
        Component title = Ui.bold(Ui.clip(name, this.w - 12));
        if (this.font.width(title) * 3 / 2 <= this.w - 12) {
            g.pose().pushMatrix();
            g.pose().translate((float)cx, (float)(this.y + 8));
            g.pose().scale(1.5F, 1.5F);
            g.drawString(this.font, title, -this.font.width(title) / 2, 0, skin.callText(), false);
            g.pose().popMatrix();
        } else {
            Ui.center(g, title, cx, this.y + 8, skin.callText());
        }

        small(g, this.tr("mcphones.call.ended_title"), cx, this.y + 23, this.w - 12, skin.callDim());
        int size = Math.round(Math.min(this.w * 0.42F, this.h * 0.3F));
        int ay = this.y + Math.round(this.h * 0.36F);
        Ui.round(g, cx - size / 2.0F - 1, ay - 1, cx + size / 2.0F + 1, ay + size + 1, 4.0F, 0x33FFFFFF);
        skin.threadAvatar(g, call.number(), call.id(), call.number().isEmpty() && call.label() == null ? "" : name,
            cx - size / 2, ay, size, skin.callBackgroundAt(this.y - 13, this.h + 23, ay + size / 2));
    }

    /** Small lowercase label, like the ones under FaceTime buttons. */
    private void small(GuiGraphics g, Component text, float cx, float top, int room, int color) {
        float scale = 0.75F;
        int width = this.font.width(text);
        float s = width * scale > room ? Math.max(0.45F, room / (float)Math.max(1, width)) : scale;
        g.pose().pushMatrix();
        g.pose().translate(cx, top);
        g.pose().scale(s, s);
        g.drawString(this.font, text, -width / 2, 0, color, false);
        g.pose().popMatrix();
    }

    private void answer(GuiGraphics g, int by, long now) {
        int cx = this.x + this.w / 2;
        this.button(g, cx - 28, by, 15, PhoneSkin.Button.DECLINE, "mcphones.call.decline", () -> PhoneClient.act(ActionPacket.Op.DECLINE));
        float bob = (float)Math.abs(Math.sin(now / 260.0)) * -2.0F;
        this.button(g, cx + 28, by + bob, 15, PhoneSkin.Button.ACCEPT, "mcphones.call.accept", () -> {
            Video.answered(PhoneClient.call);
            PhoneClient.act(ActionPacket.Op.ANSWER);
        });
    }

    private void banner(GuiGraphics g, PhoneClient.CallView call) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        Calls.State state = call.state();
        String banner = state == Calls.State.LIVE ? PhoneClient.banner() : null;
        if (banner != null) {
            String text = Ui.clip(banner, this.w - 24);
            int bw = this.font.width(text) + 16;
            skin.banner(g, cx - bw / 2, this.y + 2, cx + bw / 2, this.y + 15, Component.literal(text));
        } else if (call.via() != null && !call.official() && state != Calls.State.ENDED) {
            Component tag = this.tr("mcphones.call.as", new Object[]{call.via()});
            int tw = Math.min(this.w - 12, this.font.width(tag) + 18);
            Ui.round(g, cx - tw / 2.0F, this.y + 2, cx + tw / 2.0F, this.y + 14, 6.0F, 1088960591);
            Glyphs.SIREN.center(g, cx - tw / 2.0F + 8.0F, this.y + 8, 7.0F, -34179);
            Ui.text(g, Ui.clip(tag.getString(), tw - 18), cx - tw / 2 + 14, this.y + 4, skin.callText());
        }
    }

    private void video(GuiGraphics g, PhoneClient.CallView call, long now) {
        Calls.State state = call.state();
        if (call.group() && state == Calls.State.LIVE) {
            this.grid(g, call, now);
        } else {
            this.single(g, call, state, now);
        }

        switch (state) {
            case INCOMING:
                this.answer(g, this.y + this.h - 34, now);
                break;
            case OUTGOING:
            case LIVE:
                this.videoControls(g, call, state, now);
        }

        if (this.tray) {
            this.tray(g);
        }
    }

    private void single(GuiGraphics g, PhoneClient.CallView call, Calls.State state, long now) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        String name = call.title() != null ? call.title() : PhoneClient.name(call.number(), call.label());
        Component title = Ui.bold(Ui.clip(name, this.w - 20));
        Component status = (Component)(state == Calls.State.INCOMING
            ? this.tr("mcphones.call.video_incoming", new Object[0])
            : (state == Calls.State.OUTGOING ? this.tr("mcphones.call.video_calling", new Object[0]) : this.status(call)));
        int top = this.y + 4;
        CallPacket.Member other = Video.showing(call);
        boolean mine = Video.on();
        if (other == null && !call.members().isEmpty()) {
            CallPacket.Member m = call.members().get(0);
            skin.avatar(g, m.id(), m.number().isEmpty() ? "" : name, cx - 16, top + 2, 32, -16250870);
            if (call.talking(m.slot())) {
                skin.speaking(g, cx, top + 18, 16.0F, now);
            }

            top += 38;
        }

        int room = other != null && mine ? Math.round(this.w * 0.62F) : this.w - 16;
        int tx = other != null && mine ? this.x + 4 + room / 2 : cx;
        this.fit(g, title, tx, top, room, -1, true);
        small(g, status, tx, top + 11, room, -855638017);
        if (other != null && call.talking(other.slot())) {
            skin.soundBars(g, cx + this.font.width(title) / 2.0F + 4.0F, top + 4, now, -13577896);
        }

        if (state == Calls.State.LIVE && other != null && (!this.swapped || !mine) && hidden(other)) {
            this.save(g, other.number(), cx, top + 24);
        }

        if (other != null && mine) {
            int pw = Math.round(this.w * 0.28F);
            int ph = Math.round(pw * 1.5F);
            int px = this.x + this.w - pw - 5;
            int py = this.y + 4;
            boolean hot = this.phone.hit(px, py, px + pw, py + ph, () -> this.swapped = !this.swapped);
            Ui.round(g, px - 1, py - 1, px + pw + 1, py + ph + 1, 7.0F, hot ? -855638017 : 1728053247);
            if (this.swapped) {
                Video.tile(g, other, px, py, px + pw, py + ph, 6.0F, call.talking(other.slot()), now);
            } else {
                Video.self(g, px, py, px + pw, py + ph, 6.0F, call.slot(), now);
            }
        }
    }

    private static boolean hidden(CallPacket.Member m) {
        return m.video() == 1 && m.id() == null && !m.number().isEmpty() && PhoneClient.serviceName(m.number()) == null;
    }

    private void save(GuiGraphics g, String number, int cx, int top) {
        Component tag = this.tr("mcphones.call.save_to_see", new Object[0]);
        int tw = Math.min(this.w - 12, this.font.width(tag) + 18);
        boolean hot = this.phone.hit(cx - tw / 2, top, cx + tw / 2, top + 12, () -> this.phone.push(new EditContactPage(this.phone, number, "", true)));
        Ui.round(g, cx - tw / 2.0F, top, cx + tw / 2.0F, top + 12, 6.0F, hot ? 1509949439 : 872415231);
        Glyphs.PLUS.center(g, cx - tw / 2.0F + 8.0F, top + 6, 6.0F, -1);
        Ui.text(g, Ui.clip(tag.getString(), tw - 18), cx - tw / 2 + 14, top + 2, -1);
    }

    private void grid(GuiGraphics g, PhoneClient.CallView call, long now) {
        PhoneSkin skin = this.skin();
        List<CallPacket.Member> list = new ArrayList<>(call.members());
        String heading = call.title() != null ? call.title() : this.tr("mcphones.call.group", new Object[0]).getString();
        String counted = " (" + (list.size() + 1) + ")";
        Ui.center(g, Ui.bold(Ui.clip(heading, this.w - 16 - this.font.width(counted)) + counted), this.x + this.w / 2, this.y + 3, skin.callText());
        Ui.center(g, this.status(call), this.x + this.w / 2, this.y + 13, skin.callDim());
        int count = Math.min(list.size() + 1, 6);
        int cols = count <= 1 ? 1 : 2;
        int rows = (count + cols - 1) / cols;
        int top = this.y + 25;
        int bottom = this.y + this.h - 76;
        int gap = 4;
        float tw = (float)(this.w - 12 - gap * (cols - 1)) / cols;
        float th = Math.min((float)(bottom - top - gap * (rows - 1)) / rows, tw * 1.3F);
        float used = rows * th + (rows - 1) * gap;
        float start = top + (bottom - top - used) / 2.0F;

        for (int i = 0; i < count; i++) {
            float tx = this.x + 6 + i % cols * (tw + gap);
            float ty = start + i / cols * (th + gap);
            if (i == 0) {
                this.tile(g, null, tx, ty, tx + tw, ty + th, call.talking(call.slot()), now);
            } else {
                CallPacket.Member m = list.get(i - 1);
                this.tile(g, m, tx, ty, tx + tw, ty + th, call.talking(m.slot()), now);
            }
        }
    }

    private void tile(GuiGraphics g, @Nullable CallPacket.Member m, float x0, float y0, float x1, float y1, boolean talking, long now) {
        PhoneSkin skin = this.skin();
        boolean me = m == null;
        String name = me ? this.tr("mcphones.call.you", new Object[0]).getString() : PhoneClient.name(m.number(), m.label());
        boolean live = me ? Video.on() : m.video() != 0 && !m.ringing();
        if (live) {
            if (me) {
                Video.self(g, x0, y0, x1, y1, 7.0F, PhoneClient.call.slot(), now);
            } else {
                Video.tile(g, m, x0, y0, x1, y1, 7.0F, talking, now);
            }
        } else {
            Ui.round(g, x0, y0, x1, y1, 7.0F, -14934748);
            float size = Math.min(x1 - x0, y1 - y0) * 0.42F;
            float cx = (x0 + x1) / 2.0F;
            float cy = (y0 + y1) / 2.0F - 4.0F;
            LocalPlayer player = Minecraft.getInstance().player;
            UUID id = me ? (player == null ? null : player.getUUID()) : m.id();
            String shown = !me && m.number().isEmpty() ? "" : name;
            skin.avatar(g, id, shown, Math.round(cx - size / 2.0F), Math.round(cy - size / 2.0F), Math.round(size), -14934748);
            if (!me && m.ringing()) {
                float phase = (float)(now % 1400L) / 1400.0F;
                float r = size / 2.0F + 2.0F + phase * 5.0F;
                Ui.ring(g, cx, cy, r + 1.0F, r, Ui.alpha(-1, (1.0F - phase) * 0.6F));
            }
        }

        if (talking) {
            Ui.outline(g, x0, y0, x1, y1, 7.0F, 1.5F, -13577896);
        }

        g.fillGradient(Math.round(x0), Math.round(y1 - 14.0F), Math.round(x1), Math.round(y1), 0, -1728053248);
        Ui.text(g, Ui.clip(name, Math.round(x1 - x0) - 10), Math.round(x0) + 5, Math.round(y1) - 11, -1);
        if (!me && near(m.slot())) {
            Ui.circle(g, x1 - 8.0F, y0 + 8.0F, 5.0F, -432786368);
            Glyphs.GROUP.center(g, x1 - 8.0F, y0 + 8.0F, 6.0F, -1);
        }
    }

    private void videoControls(GuiGraphics g, PhoneClient.CallView call, Calls.State state, long now) {
        PhoneSkin skin = this.skin();
        boolean live = state == Calls.State.LIVE;
        int cx = this.x + this.w / 2;
        int row = this.y + this.h - 62;
        boolean mine = Video.on();
        int mic = Math.max(0, Math.min(2, call.mic()));
        int out = Math.max(0, Math.min(2, call.out()));
        boolean chat = !call.number().isEmpty();
        int count = live ? (chat ? 5 : 4) : 3;
        float gap = Math.min(30.0F, (float)(this.w - 10) / count);
        float left = cx - gap * (count - 1) / 2.0F;
        float r = Math.min(10.0F, gap / 2.0F - 1.5F);
        int at = 0;
        if (live && mic != 1 && call.talking(call.slot())) {
            skin.speakingRing(g, left, row, r, now);
        }

        this.videoOption(g, left + gap * at++, row, r, mic == 1 ? Glyphs.MIC_OFF : Glyphs.MIC, mic == 1, "mcphones.call.ft.mute", gap,
            () -> PhoneClient.act(ActionPacket.Op.MIC, String.valueOf(call.mic() == 1 ? 0 : 1)));
        if (live) {
            this.videoOption(g, left + gap * at++, row, r, OUT[out], out != 0, "mcphones.call.ft.speaker", gap, () -> this.menu = 2);
        }
        this.videoOption(g, left + gap * at++, row, r, mine ? Glyphs.CAMERA : Glyphs.VIDEO_OFF, !mine, "mcphones.call.ft.camera", gap, Video::toggle);
        this.videoOption(g, left + gap * at++, row, r, Glyphs.FLIP, false, "mcphones.call.ft.flip", gap, Video::flip);
        if (live && chat) {
            String number = call.number();
            this.videoOption(g, left + gap * at, row, r, Glyphs.CHAT, false, "mcphones.call.ft.message", gap,
                () -> this.phone.push(new ChatPage(this.phone, number)));
        }

        int ey = this.y + this.h - 24;
        this.button(g, cx, ey, 12, PhoneSkin.Button.END, null, () -> PhoneClient.act(ActionPacket.Op.HANG_UP));
        small(g, this.tr("mcphones.call.ft.end"), cx, ey + 14, this.w, 0xE6FFFFFF);
    }

    private void videoOption(GuiGraphics g, float cx, float cy, float r, Glyph glyph, boolean lit, String key, float room, Runnable run) {
        boolean hot = this.phone.hit(Math.round(cx - r), Math.round(cy - r), Math.round(cx + r), Math.round(cy + r), run);
        this.skin().videoButton(g, cx, cy, r, glyph, lit, hot);
        small(g, this.tr(key), cx, cy + r + 3.0F, Math.round(room) - 1, 0xE6FFFFFF);
    }

    private void tray(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        int count = Video.REACTIONS.length;
        float cell = Math.min(24.0F, (float)(this.w - 20) / count);
        float tw = cell * count + 8.0F;
        float x0 = this.x + (this.w - tw) / 2.0F;
        int y0 = this.y + this.h - 100;
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h - 74, () -> this.tray = false);
        skin.videoBar(g, Math.round(x0), y0, Math.round(x0 + tw), y0 + 22);

        for (int i = 0; i < count; i++) {
            int kind = i;
            float cx = x0 + 4.0F + cell * (i + 0.5F);
            boolean hot = this.phone.hit(Math.round(cx - cell / 2.0F), y0, Math.round(cx + cell / 2.0F), y0 + 22, () -> Video.react(kind));
            if (hot) {
                Ui.circle(g, cx, y0 + 11, 9.0F, 872415231);
            }

            Video.REACTIONS[i].center(g, cx, y0 + 11, hot ? 13.0F : 11.0F, Video.REACTION_COLORS[i]);
        }
    }

    private int person(GuiGraphics g, PhoneClient.CallView call, Calls.State state, long now) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        int ay = this.y + 16;
        String name = call.title() != null ? call.title() : PhoneClient.name(call.number(), call.label());
        skin.threadAvatar(
            g,
            call.number(),
            call.id(),
            call.number().isEmpty() && call.label() == null ? "" : name,
            cx - 20,
            ay,
            40,
            skin.callBackgroundAt(this.y - 13, this.h + 23, ay + 20)
        );
        skin.halo(g, cx, ay + 20, 20.0F, state == Calls.State.INCOMING || state == Calls.State.OUTGOING, now);
        if (!call.members().isEmpty() && call.talking(call.members().get(0).slot())) {
            skin.speaking(g, cx, ay + 20, 20.0F, now);
        }

        if (state == Calls.State.RECORDING) {
            float pulse = (float)(0.6 + 0.4 * Math.sin(now / 300.0));
            Ui.circle(g, cx + 15, ay + 5, 4.5F, Ui.alpha(skin.negative(), pulse));
        }

        Component title = Ui.bold(Ui.clip(name, this.w - 12));
        if (this.font.width(title) * 2 <= this.w - 12) {
            Ui.big(g, title, cx, ay + 46, skin.callText(), 2);
        } else {
            Ui.center(g, Ui.bold(Ui.clip(name, this.w - 16)), cx, ay + 49, skin.callText());
        }

        return ay + 65;
    }

    private int members(GuiGraphics g, PhoneClient.CallView call, long now) {
        PhoneSkin skin = this.skin();
        List<CallPacket.Member> list = call.members();
        int count = Math.min(list.size(), 8);
        float cell = (this.w - 12) / 4.0F;
        int rows = (count + 4 - 1) / 4;

        for (int i = 0; i < count; i++) {
            CallPacket.Member m = list.get(i);
            int row = i / 4;
            int inRow = Math.min(4, count - row * 4);
            float mx = this.x + this.w / 2.0F + (i % 4 - (inRow - 1) / 2.0F) * cell;
            int my = this.y + 18 + row * 38;
            String name = PhoneClient.name(m.number(), m.label());
            boolean talking = call.talking(m.slot());
            skin.avatar(g, m.id(), m.number().isEmpty() ? "" : name, Math.round(mx - 11.0F), my, 22, skin.callBackgroundAt(this.y - 13, this.h + 23, my + 11));
            if (talking) {
                skin.speaking(g, mx, my + 11, 11.0F, now);
            }

            if (near(m.slot())) {
                Ui.circle(g, mx + 8.0F, my + 19, 4.5F, -432786368);
                Glyphs.GROUP.center(g, mx + 8.0F, my + 19, 5.0F, skin.callText());
            }

            if (m.ringing()) {
                float phase = (float)(now % 1400L) / 1400.0F;
                Ui.ring(g, mx, my + 11, 13.0F + phase * 5.0F, 12.0F + phase * 5.0F, Ui.alpha(-1, (1.0F - phase) * 0.6F));
            }

            int ink = talking ? skin.speakingColor() : (m.ringing() ? skin.callDim() : skin.callText());
            this.fit(g, Component.literal(name), mx, my + 25, Math.round(cell) - 2, ink, false);
        }

        int top = this.y + 18 + rows * 38 + 2;
        String heading = call.title() != null ? call.title() : this.tr("mcphones.call.group", new Object[0]).getString();
        String counted = " (" + (list.size() + 1) + ")";
        Ui.center(g, Ui.bold(Ui.clip(heading, this.w - 16 - this.font.width(counted)) + counted), this.x + this.w / 2, top, skin.callText());
        return top + 12;
    }

    private static boolean near(int slot) {
        return slot >= 0 && PhoneClient.call.state() == Calls.State.LIVE && (PhoneClient.near & 1 << slot) != 0;
    }

    private void controls(GuiGraphics g, PhoneClient.CallView call, Calls.State state, long now) {
        PhoneSkin skin = this.skin();
        int cx = this.x + this.w / 2;
        int row = this.y + this.h - 70;
        boolean live = state == Calls.State.LIVE;
        boolean add = live && call.service() == null && call.via() == null;
        boolean camera = PhoneClient.video;
        int count = 2 + (camera ? 1 : 0) + (add ? 1 : 0);
        float gap = Math.min(44.0F, (float)(this.w - 8) / count);
        float left = cx - gap * (count - 1) / 2.0F;
        int room = Math.round(gap - 3.0F);
        int mic = Math.max(0, Math.min(2, call.mic()));
        int out = Math.max(0, Math.min(2, call.out()));
        int at = 0;
        if (live && mic != 1 && call.talking(call.slot())) {
            skin.speakingRing(g, left, row, 12.0F, now);
        }

        this.option(g, left + gap * at++, row, MIC[mic], mic != 0, "mcphones.call.mic." + MIC_KEYS[mic], room, () -> this.menu = live ? 1 : 0);
        this.option(g, left + gap * at++, row, OUT[out], out != 0, "mcphones.call.out." + OUT_KEYS[out], room, () -> this.menu = live ? 2 : 0);
        if (camera) {
            this.option(g, left + gap * at++, row, Glyphs.VIDEO, false, "mcphones.call.video", room, () -> Video.set(1));
        }

        if (add) {
            this.button(g, left + gap * at, row, 12, PhoneSkin.Button.ADD, "mcphones.call.add", room, () -> this.phone.push(new AddCallPage(this.phone)));
        }

        this.button(g, cx, this.y + this.h - 24, 14, PhoneSkin.Button.END, null, () -> PhoneClient.act(ActionPacket.Op.HANG_UP));
    }

    private void option(GuiGraphics g, float cx, float cy, Glyph glyph, boolean lit, String key, int room, Runnable run) {
        boolean hot = this.phone.hit(Math.round(cx - 12.0F), Math.round(cy - 12.0F), Math.round(cx + 12.0F), Math.round(cy + 12.0F), run);
        this.skin().callOption(g, cx, cy, 12.0F, glyph, lit, hot);
        this.fit(g, this.tr(key, new Object[0]), cx, cy + 16.0F, room, this.skin().buttonLabel(hot), false);
    }

    private void menu(GuiGraphics g, PhoneClient.CallView call) {
        PhoneSkin skin = this.skin();
        boolean mic = this.menu == 1;
        int current = mic ? call.mic() : call.out();
        Glyph[] glyphs = mic ? MIC : OUT;
        String[] keys = mic ? MIC_KEYS : OUT_KEYS;
        String base = mic ? "mcphones.call.mic." : "mcphones.call.out.";
        int rowH = 24;
        int x0 = this.x + 4;
        int x1 = this.x + this.w - 4;
        int y1 = this.y + this.h - 86;
        int y0 = y1 - rowH * 3 - 16;
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h, () -> this.menu = 0);
        skin.menu(g, x0, y0, x1, y1);
        Ui.text(g, Ui.clip(this.tr(mic ? "mcphones.call.mic" : "mcphones.call.out", new Object[0]).getString(), x1 - x0 - 12), x0 + 7, y0 + 5, skin.dim());

        for (int i = 0; i < 3; i++) {
            int mode = i;
            int ry = y0 + 14 + i * rowH;
            boolean hot = this.phone.hit(x0 + 2, ry, x1 - 2, ry + rowH, () -> {
                PhoneClient.act(mic ? ActionPacket.Op.MIC : ActionPacket.Op.OUTPUT, String.valueOf(mode));
                this.menu = 0;
            });
            boolean on = i == current;
            if (on || hot) {
                Ui.round(g, x0 + 2, ry, x1 - 2, ry + rowH, 6.0F, on ? Ui.alpha(skin.accent(), 0.22F) : 402653183);
            }

            glyphs[i].center(g, x0 + 11, ry + rowH / 2.0F, 9.0F, on ? skin.accentHot() : skin.accent());
            int room = x1 - x0 - 24;
            Ui.text(g, Ui.clip(this.tr(base + keys[i], new Object[0]).getString(), room), x0 + 20, ry + 4, on ? skin.accentHot() : skin.text());
            Ui.text(g, Ui.clip(this.tr(base + keys[i] + ".hint", new Object[0]).getString(), room), x0 + 20, ry + 13, on ? skin.dim() : skin.faint());
        }
    }

    private Component status(PhoneClient.CallView call) {
        return switch (call.state()) {
            case INCOMING -> call.service() != null
                ? this.tr("mcphones.call.line", new Object[]{call.service()})
                : (
                    call.official()
                        ? this.tr("mcphones.call.official", new Object[0])
                        : (call.group() ? this.tr("mcphones.call.group_invite", new Object[0]) : this.tr("mcphones.call.incoming", new Object[0]))
                );
            case OUTGOING -> this.tr("mcphones.call.calling", new Object[0]);
            case LIVE -> Component.literal(Ui.duration(call.seconds()));
            case RECORDING -> Component.empty().append(this.tr("mcphones.call.recording", new Object[0])).append(" " + Ui.duration(call.seconds()));
            default -> this.tr(PhoneClient.endKey(call.end()), new Object[0]);
        };
    }

    private Component warning(PhoneClient.CallView call) {
        Calls.State state = call.state();
        if (state != Calls.State.LIVE && state != Calls.State.OUTGOING && state != Calls.State.INCOMING) {
            return null;
        } else if (!PhoneClient.voice) {
            return this.tr("mcphones.call.no_voice_server", new Object[0]);
        } else if (!call.myVoice()) {
            return this.tr("mcphones.call.no_voice_self", new Object[0]);
        } else {
            return !call.peerVoice() && state == Calls.State.LIVE ? this.tr("mcphones.call.no_voice_peer", new Object[0]) : null;
        }
    }

    private void button(GuiGraphics g, float cx, float cy, int r, PhoneSkin.Button kind, String key, Runnable run) {
        this.button(g, cx, cy, r, kind, key, Math.round(Math.min(50.0F, this.w / 3.0F)), run);
    }

    private void button(GuiGraphics g, float cx, float cy, int r, PhoneSkin.Button kind, String key, int room, Runnable run) {
        boolean hot = this.phone.hit(Math.round(cx - r), Math.round(cy - r), Math.round(cx + r), Math.round(cy + r), run);
        this.skin().button(g, cx, cy, r, kind, hot);
        if (key != null) {
            this.fit(g, this.tr(key, new Object[0]), cx, cy + r + 4.0F, room, this.skin().buttonLabel(hot), false);
        }
    }
}
