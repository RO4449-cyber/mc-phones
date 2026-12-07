package com.isacc.phone.client.ui;

import com.isacc.phone.Numbers;
import com.isacc.phone.client.Camera;
import com.isacc.phone.client.ChatPhotos;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.Pictures;
import com.isacc.phone.client.Video;
import com.isacc.phone.client.Waypoint;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.ChatPacket;
import com.isacc.phone.server.Live;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class ChatPage extends Page {
    private static final long GAP = 900000L;
    private final String thread;
    private final boolean group;
    private EditBox input;
    private String draft = "";
    private float scroll;
    private float target;
    private final List<ChatPage.Item> items = new ArrayList<>();
    private int laidCount = -1;
    private int laidWidth = -1;
    private int laidVersion = -1;
    private int content;
    private boolean menu;
    private boolean liveMenu;
    private int armed = -1;
    private int picking = -1;
    private boolean trayShown;
    private boolean trayMine;
    private int trayLeft;
    private int trayRight;
    private int trayTop;
    private int trayBottom;
    private int trayReacted = -1;

    public ChatPage(PhoneScreen phone, String thread) {
        super(phone);
        this.thread = thread;
        this.group = thread.startsWith("g");
    }

    public String thread() {
        return this.thread;
    }

    @Override
    protected void shown() {
        PhoneClient.openChat(this.thread);
        this.laidCount = -1;
    }

    @Override
    protected void hidden() {
        if (this.thread.equals(PhoneClient.recording)) {
            PhoneClient.act(ActionPacket.Op.NOTE_CANCEL);
        }

        PhoneClient.closeChat();
    }

    @Override
    protected void init() {
        this.input = this.phone.field(this.x + 24, this.y + this.h - 16, this.w - 52, this.draft, 200);
        this.input.setResponder(s -> {
            this.draft = s;
            if (!s.isBlank()) {
                PhoneClient.typed(this.thread);
            }
        });
        this.input.setCanLoseFocus(false);
        this.phone.focus(this.input);
    }

    private void send() {
        String text = this.draft.trim();
        if (!text.isEmpty()) {
            PhoneClient.send(this.thread, text);
            this.input.setValue("");
            this.target = 0.0F;
        }
    }

    public void menu(boolean open) {
        this.menu = open;
    }

    @Nullable
    private ChatPacket.Person person(int sender) {
        return sender >= 0 && sender < PhoneClient.members.size() ? PhoneClient.members.get(sender) : null;
    }

    private String title() {
        if (!this.group) {
            return PhoneClient.display(this.thread);
        } else {
            return PhoneClient.title != null ? PhoneClient.title : PhoneClient.display(this.thread);
        }
    }

    private int memberCount() {
        int n = 1;

        for (ChatPacket.Person p : PhoneClient.members) {
            if (p.member()) {
                n++;
            }
        }

        return n;
    }

    private void layout() {
        List<ChatPacket.Line> lines = PhoneClient.lines;
        if (lines.size() != this.laidCount || this.w != this.laidWidth || PhoneClient.linesVersion != this.laidVersion) {
            int before = this.content;
            boolean grew = this.laidCount >= 0 && lines.size() > this.laidCount;
            this.items.clear();
            int max = Math.round(this.w * 0.74F) - 10;
            int yy = 4;
            ChatPacket.Line prev = null;

            for (ChatPacket.Line line : lines) {
                boolean event;
                int stamp;
                int label;
                List<FormattedCharSequence> parts;
                int pitch;
                int bw;
                int bh;
                label130: {
                    event = line.kind() == 4;
                    stamp = -1;
                    if (prev != null && line.time() - prev.time() <= 900000L) {
                        yy += prev.sender() == line.sender() && !event && prev.kind() != 4 ? 2 : 6;
                    } else {
                        yy += prev == null ? 0 : 6;
                        stamp = yy;
                        yy += 13;
                    }

                    label = -1;
                    if (this.group && !event && !line.mine() && (stamp >= 0 || prev.sender() != line.sender() || prev.kind() == 4)) {
                        label = yy;
                        yy += 10;
                    }

                    parts = List.of();
                    pitch = 9;
                    int widest;
                    switch (line.kind()) {
                        case 1:
                            bw = Math.min(max + 12, 96);
                            bh = 20;
                            break label130;
                        case 2:
                        case 6:
                            bw = max + 12;
                            bh = 35;
                            break label130;
                        case 3:
                            bw = max + 12;
                            bh = 35;
                            break label130;
                        case 4:
                            Component text = PhoneClient.event(line.text());
                            pitch = Ui.line(text);
                            parts = this.font.split(text, this.w - 24);
                            bw = this.w - 12;
                            bh = parts.size() * pitch;
                            break label130;
                        case 5:
                            bw = Math.min(max + 12, 124);
                            bh = bw * 3 / 4;
                            break label130;
                        default:
                            pitch = Ui.line(line.text());
                            parts = this.font.split(Component.literal(line.text()), max);
                            widest = 0;
                    }

                    for (FormattedCharSequence part : parts) {
                        widest = Math.max(widest, this.font.width(part));
                    }

                    bw = widest + 12;
                    bh = parts.size() * pitch + 6;
                }

                int tail = !event && line.hasReactions() ? 10 : 0;
                this.items.add(new ChatPage.Item(line, yy, bw, bh, label, stamp, parts, pitch, tail));
                yy += bh + tail;
                prev = line;
            }

            this.content = yy + 6;
            if (grew && this.target > 2.0F) {
                this.target = this.target + (this.content - before);
            }

            this.laidCount = lines.size();
            this.laidWidth = this.w;
            this.laidVersion = PhoneClient.linesVersion;
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.header(g);
        this.messages(g, this.y + 23, this.y + this.h - 24);
        this.composer(g);
    }

    private void header(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        String name = this.title();
        UUID id = this.group ? null : PhoneClient.idFor(this.thread);
        boolean back = this.phone.hit(this.x, this.y, this.x + 20, this.y + 22, this.phone::back);
        skin.back(g, this.x + 6, this.y + 6, back);
        boolean who = this.phone
            .hit(
                this.x + 20,
                this.y,
                this.x + this.w - 24,
                this.y + 22,
                () -> this.phone.push((Page)(this.group ? new GroupPage(this.phone, this.thread) : new ContactPage(this.phone, this.thread)))
            );
        skin.threadAvatar(g, this.thread, id, name, this.x + 20, this.y + 3, 16, skin.page());
        Ui.text(g, this.fitted(name, this.w - 60), this.x + 40, this.y + 3, who ? skin.dim() : skin.text());
        PhoneClient.Typing typing = PhoneClient.typingIn(this.thread);
        Component sub;
        int color;
        if (typing != null) {
            sub = this.tr("isaacphone.chat.typing", new Object[0]);
            color = skin.accent();
        } else if (this.group) {
            sub = this.tr("isaacphone.chat.members", new Object[]{this.memberCount()});
            color = skin.dim();
        } else {
            boolean online = PhoneClient.online(id);
            sub = online ? this.tr("isaacphone.chat.online", new Object[0]) : Component.literal(Numbers.pretty(this.thread));
            color = online ? skin.positive() : skin.dim();
        }

        Ui.text(g, Ui.clip(sub.getString(), this.w - 66), this.x + 40, this.y + 12, color);
        boolean call = this.phone.hit(this.x + this.w - 22, this.y, this.x + this.w, this.y + 22, () -> {
            PhoneClient.dial(this.thread);
            this.phone.push(new CallPage(this.phone));
        });
        skin.callIcon(g, this.x + this.w - 11, this.y + 11, call);
        g.fill(this.x, this.y + 22, this.x + this.w, this.y + 23, skin.rule());
    }

    private void messages(GuiGraphics g, int top, int bottom) {
        PhoneSkin skin = this.skin();
        if (PhoneClient.linesLoaded) {
            this.layout();
            int view = bottom - top;
            PhoneClient.Typing typing = PhoneClient.typingIn(this.thread);
            int total = this.content + (typing != null ? (this.group ? 28 : 18) : 0);
            if (this.items.isEmpty() && typing == null) {
                Ui.center(g, this.tr("isaacphone.chat.empty", new Object[0]), this.x + this.w / 2, top + view / 2 - 4, skin.dim());
            } else {
                int max = Math.max(0, total - view);
                this.target = Mth.clamp(this.target, 0.0F, max);
                this.scroll = this.scroll + (this.target - this.scroll) * 0.35F;
                if (Math.abs(this.target - this.scroll) < 0.5F) {
                    this.scroll = this.target;
                }

                int origin = total <= view ? top : top - max + Math.round(this.scroll);
                this.phone.clip(g, this.x, top, this.x + this.w, bottom);
                if (!this.group && PhoneClient.blocked.contains(this.thread)) {
                    Ui.center(g, this.tr("isaacphone.chat.blocked", new Object[0]), this.x + this.w / 2, origin - 12, skin.negative());
                }

                boolean keep = false;
                this.trayShown = false;

                for (ChatPage.Item it : this.items) {
                    ChatPacket.Line line = it.line();
                    int by = origin + it.top();
                    if (it.stamp() >= 0) {
                        int sy = origin + it.stamp();
                        if (sy + 10 > top && sy < bottom) {
                            Ui.center(g, stamp(line.time()), this.x + this.w / 2, sy + 2, skin.stampText());
                        }
                    }

                    if (it.label() >= 0) {
                        int ly = origin + it.label();
                        ChatPacket.Person p = this.person(line.sender());
                        if (p != null && ly + 9 > top && ly < bottom) {
                            Ui.text(g, Ui.clip(PhoneClient.name(p.number(), p.label()), this.w - 30), this.x + 12, ly + 1, skin.senderColor(p.number()));
                        }
                    }

                    if (by + it.bh() + it.tail() >= top && by <= bottom) {
                        if (line.kind() == 4) {
                            for (int k = 0; k < it.parts().size(); k++) {
                                FormattedCharSequence part = it.parts().get(k);
                                g.drawString(this.font, part, this.x + this.w / 2 - this.font.width(part) / 2, by + k * it.pitch(), skin.stampText(), false);
                            }
                        } else {
                            boolean mine = line.mine();
                            int bx = mine ? this.x + this.w - 6 - it.bw() : this.x + 6;
                            keep |= this.bubble(g, it, bx, by, mine);
                        }
                    }
                }

                if (typing != null) {
                    int ty = origin + this.content - 2;
                    if (this.group) {
                        Ui.text(
                            g, Ui.clip(PhoneClient.name(typing.number(), typing.label()), this.w - 30), this.x + 12, ty + 1, skin.senderColor(typing.number())
                        );
                        ty += 10;
                    }

                    skin.typingBubble(g, this.x + 6, ty, this.x + 32, ty + 14, Util.getMillis());
                }

                this.phone.unclip(g);
                if (!keep) {
                    this.armed = -1;
                }

                if (!this.trayShown) {
                    this.picking = -1;
                }

                if (this.picking >= 0) {
                    this.tray(g, top, bottom);
                }

                if (max > 0) {
                    int bh = Math.max(12, Math.round((float)(view * view) / total));
                    int barY = top + Math.round((view - bh) * (1.0F - this.scroll / max));
                    skin.scrollbar(g, this.x + this.w - 3, barY, barY + bh);
                }
            }
        }
    }

    private boolean bubble(GuiGraphics g, ChatPage.Item it, int bx, int by, boolean mine) {
        PhoneSkin skin = this.skin();
        ChatPacket.Line line = it.line();
        int bw = it.bw();
        int bh = it.bh();
        boolean picked = this.picking == line.id();
        boolean over = mine ? this.phone.hover(bx - 18, by, bx + bw, by + bh) : this.phone.hover(bx, by, bx + bw + 32, by + bh);

        Runnable action = switch (line.kind()) {
            case 1 -> () -> PhoneClient.playNote(this.thread, line);
            case 2 -> () -> this.navigate(line);
            case 3 -> () -> this.phone.push(new ContactPage(this.phone, PhoneClient.card(line.text())[0]));
            default -> null;
            case 5 -> () -> this.phone.push(PhotoPage.remote(this.phone, picture(line), this.sender(line), line.time()));
            case 6 -> this.liveAction(line);
        };
        boolean hot = action != null && this.phone.hit(bx, by, bx + bw, by + bh, action);
        if (line.kind() == 5) {
            this.photo(g, line, bx, by, bw, bh, mine, hot);
        } else {
            skin.bubble(g, bx, by, bx + bw, by + bh, mine);
            switch (line.kind()) {
                case 1:
                    skin.voiceNote(
                        g,
                        bx,
                        by,
                        bx + bw,
                        by + bh,
                        mine,
                        PhoneClient.noteProgress(this.thread, line.id()),
                        line.id(),
                        Ui.duration(Math.max(1, PhoneClient.millis(line.text()) / 1000)),
                        hot
                    );
                    break;
                case 2:
                    this.place(g, line, bx, by, bw, mine);
                    break;
                case 3:
                    this.card(g, line, bx, by, bw, mine);
                    break;
                case 4:
                case 5:
                default:
                    int ink = skin.bubbleText(mine);
                    int top = by + 3 + (it.pitch() - 9) / 2;

                    for (int k = 0; k < it.parts().size(); k++) {
                        g.drawString(this.font, it.parts().get(k), bx + 6, top + k * it.pitch(), ink, false);
                    }
                    break;
                case 6:
                    this.live(g, line, bx, by, bw, mine);
            }
        }

        if (line.hasReactions()) {
            this.pill(g, line, bx, by + bh, bw, mine);
        }

        if (over || picked) {
            float cy = by + bh / 2.0F;
            if (mine) {
                this.reactChip(g, line, bx - 9, cy);
            } else {
                this.reactChip(g, line, bx + bw + 9, cy);
                if (over) {
                    this.report(g, line, bx + bw + 23, cy);
                }
            }
        }

        if (picked) {
            this.trayShown = true;
            this.trayLeft = bx;
            this.trayRight = bx + bw;
            this.trayTop = by;
            this.trayBottom = by + bh + it.tail();
            this.trayMine = mine;
            this.trayReacted = line.reacted();
        }

        return over && this.armed == line.id();
    }

    private void reactChip(GuiGraphics g, ChatPacket.Line line, float cx, float cy) {
        boolean hot = this.phone.hit(Math.round(cx - 7.0F), Math.round(cy - 7.0F), Math.round(cx + 7.0F), Math.round(cy + 7.0F), () -> this.pick(line));
        this.skin().reactChip(g, cx, cy, this.picking == line.id(), hot);
    }

    private void pick(ChatPacket.Line line) {
        this.picking = this.picking == line.id() ? -1 : line.id();
        this.menu = false;
        this.liveMenu = false;
    }

    private void pill(GuiGraphics g, ChatPacket.Line line, int bx, int bottom, int bw, boolean mine) {
        int[] counts = line.reactions();
        int kinds = 0;
        int total = 0;

        for (int k = 0; k < counts.length && k < Video.REACTIONS.length; k++) {
            if (counts[k] > 0) {
                kinds++;
                total += counts[k];
            }
        }

        if (kinds != 0) {
            String count = total > 1 ? String.valueOf(total) : "";
            int pw = 6 + kinds * 9 + (count.isEmpty() ? 0 : this.font.width(count) + 1);
            int x0 = mine ? bx + bw - 4 - pw : bx + 4;
            int y0 = bottom - 3;
            int y1 = y0 + 11;
            boolean hot = this.phone.hit(x0, y0, x0 + pw, y1, () -> this.pick(line));
            this.skin().reactionPill(g, x0, y0, x0 + pw, y1, line.reacted() >= 0, hot);
            float gx = x0 + 7.5F;

            for (int kx = 0; kx < counts.length && kx < Video.REACTIONS.length; kx++) {
                if (counts[kx] > 0) {
                    Video.REACTIONS[kx].center(g, gx, y0 + 5.5F, 7.0F, Video.REACTION_COLORS[kx]);
                    gx += 9.0F;
                }
            }

            if (!count.isEmpty()) {
                Ui.text(g, count, Math.round(gx - 4.0F), y0 + 2, this.skin().dim());
            }
        }
    }

    private void tray(GuiGraphics g, int top, int bottom) {
        int count = Video.REACTIONS.length;
        int tw = count * 15 + 6;
        int x0 = Mth.clamp(this.trayMine ? this.trayRight - tw : this.trayLeft, this.x + 4, this.x + this.w - 4 - tw);
        int y0 = this.trayTop - 22;
        if (y0 < top) {
            y0 = this.trayBottom + 3;
        }

        y0 = Mth.clamp(y0, top, bottom - 19);
        int y1 = y0 + 19;
        int msg = this.picking;
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h, () -> this.picking = -1);
        this.skin().reactionTray(g, x0, y0, x0 + tw, y1);
        float cy = (y0 + y1) / 2.0F;

        for (int k = 0; k < count; k++) {
            int kind = k;
            int cx0 = x0 + 3 + k * 15;
            boolean hot = this.phone.hit(cx0, y0, cx0 + 15, y1, () -> {
                this.picking = -1;
                PhoneClient.act(ActionPacket.Op.REACT_MSG, this.thread, msg + ":" + kind);
            });
            float cx = cx0 + 7.5F;
            if (k == this.trayReacted) {
                Ui.circle(g, cx, cy, 7.0F, Ui.alpha(Video.REACTION_COLORS[k], 0.28F));
            }

            Video.REACTIONS[k].center(g, cx, cy, hot ? 11.0F : 9.0F, Video.REACTION_COLORS[k]);
        }
    }

    private static long liveLeft(ChatPacket.Line line) {
        return line.time() + PhoneClient.millis(line.text()) * 1000L - System.currentTimeMillis();
    }

    @Nullable
    private Runnable liveAction(ChatPacket.Line line) {
        if (liveLeft(line) <= 0L) {
            return null;
        } else {
            return line.mine() ? () -> PhoneClient.act(ActionPacket.Op.LIVE_STOP) : () -> PhoneClient.follow(this.thread, line.id(), this.sender(line));
        }
    }

    private void live(GuiGraphics g, ChatPacket.Line line, int bx, int by, int bw, boolean mine) {
        PhoneSkin skin = this.skin();
        long left = liveLeft(line);
        boolean on = left > 0L;
        boolean following = on && !mine && Waypoint.following(Live.key(this.thread, line.id()));
        if (on) {
            float ping = (float)(Util.getMillis() % 1600L) / 1600.0F;
            Ui.circle(g, bx + 12, by + 11, 7.0F + 4.0F * ping, Ui.alpha(skin.positive(), 0.45F * (1.0F - ping)));
        }

        skin.attachIcon(g, Glyphs.NAV, bx + 12, by + 11, mine, on);
        Ui.text(g, Ui.bold(Ui.clip(this.tr("isaacphone.chat.live", new Object[0]).getString(), bw - 28)), bx + 23, by + 4, skin.bubbleText(mine));
        Component sub = on
            ? this.tr("isaacphone.chat.live_left", new Object[]{(int)Math.max(1L, (left + 59999L) / 60000L)})
            : this.tr("isaacphone.chat.live_ended", new Object[0]);
        Ui.text(g, Ui.clip(sub.getString(), bw - 28), bx + 23, by + 14, skin.bubbleDim(mine));
        if (on) {
            String hint = mine ? "isaacphone.chat.live_stop" : (following ? "isaacphone.chat.live_following" : "isaacphone.chat.live_follow");
            int color = mine ? skin.bubbleDim(true) : (following ? skin.positive() : skin.accent());
            Ui.text(g, Ui.clip(this.tr(hint, new Object[0]).getString(), bw - 12), bx + 6, by + 25, color);
        }
    }

    private static int picture(ChatPacket.Line line) {
        return PhoneClient.millis(line.text());
    }

    private String sender(ChatPacket.Line line) {
        if (line.mine()) {
            return this.tr("isaacphone.event.you", new Object[0]).getString();
        } else {
            ChatPacket.Person who = this.person(line.sender());
            return who == null ? this.title() : PhoneClient.name(who.number(), who.label());
        }
    }

    private void photo(GuiGraphics g, ChatPacket.Line line, int bx, int by, int bw, int bh, boolean mine, boolean hot) {
        PhoneSkin skin = this.skin();
        Pictures.Slot slot = Pictures.image(picture(line));
        if (slot == null) {
            skin.bubble(g, bx, by, bx + bw, by + bh, mine);
            Glyphs.PHOTO.center(g, bx + bw / 2.0F, by + bh / 2.0F, 14.0F, skin.bubbleDim(mine));
        } else {
            Ui.picture(g, slot, bx, by, bx + bw, by + bh, 9.0F);
            if (hot) {
                Ui.round(g, bx, by, bx + bw, by + bh, 9.0F, 536870911);
            }
        }
    }

    private void place(GuiGraphics g, ChatPacket.Line line, int bx, int by, int bw, boolean mine) {
        PhoneSkin skin = this.skin();
        ChatPage.Place p = ChatPage.Place.parse(line.text());
        boolean on = p != null && Waypoint.active(this.target(p, line));
        skin.attachIcon(g, Glyphs.PIN, bx + 12, by + 11, mine, on);
        String head = this.tr(on ? "isaacphone.chat.navigating" : "isaacphone.chat.place", new Object[0]).getString();
        Ui.text(g, Ui.bold(Ui.clip(head, bw - 28)), bx + 23, by + 4, skin.bubbleText(mine));
        if (p != null) {
            Ui.text(g, Ui.clip(p.x() + ", " + p.y() + ", " + p.z(), bw - 28), bx + 23, by + 14, skin.bubbleDim(mine));
            Ui.text(g, Ui.clip(this.where(p), bw - 12), bx + 6, by + 25, skin.bubbleDim(mine));
        }
    }

    private String where(ChatPage.Place p) {
        LocalPlayer player = Minecraft.getInstance().player;
        String biome = p.biome().isEmpty() ? "" : Component.translatable("biome." + p.biome().replace(':', '.')).getString();
        if (player != null && player.level().dimension().identifier().toString().equals(p.dimension())) {
            double dx = p.x() + 0.5 - player.getX();
            double dy = p.y() - player.getY();
            double dz = p.z() + 0.5 - player.getZ();
            String away = this.tr("isaacphone.waypoint.meters", new Object[]{Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz))}).getString();
            return biome.isEmpty() ? away : biome + " · " + away;
        } else {
            String dim = PhoneClient.dimension(p.dimension());
            return biome.isEmpty() ? dim : biome + " · " + dim;
        }
    }

    private Waypoint.Target target(ChatPage.Place p, ChatPacket.Line line) {
        String label;
        if (line.mine()) {
            label = this.tr("isaacphone.chat.place", new Object[0]).getString();
        } else {
            ChatPacket.Person who = this.person(line.sender());
            label = who == null ? this.title() : PhoneClient.name(who.number(), who.label());
        }

        return new Waypoint.Target(p.x(), p.y(), p.z(), p.dimension(), label);
    }

    private void navigate(ChatPacket.Line line) {
        ChatPage.Place p = ChatPage.Place.parse(line.text());
        if (p != null) {
            boolean on = Waypoint.toggle(this.target(p, line));
            this.phone.notice(this.tr(on ? "isaacphone.waypoint.started" : "isaacphone.waypoint.stopped", new Object[0]));
        }
    }

    private void card(GuiGraphics g, ChatPacket.Line line, int bx, int by, int bw, boolean mine) {
        PhoneSkin skin = this.skin();
        String[] c = PhoneClient.card(line.text());
        UUID id = c[2].isEmpty() ? PhoneClient.idFor(c[0]) : uuid(c[2]);
        String name = PhoneClient.cardName(line.text());
        skin.avatar(g, id, name, bx + 5, by + 4, 16, skin.page());
        Ui.text(g, this.fitted(name, bw - 30), bx + 25, by + 8, skin.bubbleText(mine));
        Ui.text(g, Ui.clip(Numbers.pretty(c[0]), bw - 12), bx + 6, by + 24, skin.bubbleDim(mine));
    }

    @Nullable
    private static UUID uuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException var2) {
            return null;
        }
    }

    private void report(GuiGraphics g, ChatPacket.Line line, float cx, float cy) {
        boolean confirm = this.armed == line.id();
        boolean hot = this.phone.hit(Math.round(cx - 7.0F), Math.round(cy - 7.0F), Math.round(cx + 7.0F), Math.round(cy + 7.0F), () -> {
            if (this.armed == line.id()) {
                PhoneClient.act(ActionPacket.Op.REPORT, this.thread, String.valueOf(line.id()));
                this.armed = -1;
            } else {
                this.armed = line.id();
                this.phone.notice(this.tr("isaacphone.chat.report_sure", new Object[0]));
            }
        });
        this.skin().reportChip(g, cx, cy, confirm, hot);
    }

    private void composer(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        int iy = this.y + this.h - 21;
        boolean recording = this.thread.equals(PhoneClient.recording);
        this.input.setVisible(!recording);
        if (recording) {
            this.menu = false;
            this.liveMenu = false;
            this.recordBar(g, iy);
        } else {
            skin.inputBar(g, this.x + 6, iy, this.x + this.w - 26, iy + 17);
            boolean attach = this.phone.hit(this.x + 6, iy, this.x + 22, iy + 17, () -> {
                this.menu = !this.menu && !this.liveMenu;
                this.liveMenu = false;
                this.picking = -1;
            });
            skin.attach(g, this.x + 14.5F, iy + 8.5F, this.menu || this.liveMenu, attach);
            if (this.draft.isEmpty()) {
                Ui.text(g, Ui.clip(this.tr("isaacphone.chat.hint", new Object[0]).getString(), this.w - 56), this.x + 24, iy + 5, skin.faint());
            }

            boolean can = !this.draft.isBlank();
            if (!can && PhoneClient.noteSeconds > 0 && PhoneClient.voice) {
                boolean hot = this.phone
                    .hit(this.x + this.w - 24, iy - 2, this.x + this.w, iy + 19, () -> PhoneClient.act(ActionPacket.Op.NOTE_START, this.thread));
                skin.mic(g, this.x + this.w - 14, iy + 8.5F, hot);
            } else {
                boolean hot = can && this.phone.hit(this.x + this.w - 24, iy - 2, this.x + this.w, iy + 19, this::send);
                skin.send(g, this.x + this.w - 14, iy + 8.5F, can, hot);
            }

            if (this.menu) {
                this.attachMenu(g, iy);
            } else if (this.liveMenu) {
                this.liveMenu(g, iy);
            }
        }
    }

    private void attachMenu(GuiGraphics g, int iy) {
        PhoneSkin skin = this.skin();
        int rows = (PhoneClient.places ? 3 : 1) + (PhoneClient.images ? 2 : 0);
        int mw = Math.min(this.w - 12, 92);
        int x0 = this.x + 6;
        int y1 = iy - 3;
        int y0 = y1 - rows * 16 - 4;
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h, () -> this.menu = false);
        skin.menu(g, x0, y0, x0 + mw, y1);
        int ry = y0 + 2;
        if (PhoneClient.images) {
            this.menuRow(
                g, x0, ry, mw, Glyphs.CAMERA, "isaacphone.attach.camera", () -> Camera.open(this.phone, path -> ChatPhotos.send(this.phone, this.thread, path))
            );
            ry += 16;
            this.menuRow(
                g,
                x0,
                ry,
                mw,
                Glyphs.PHOTO,
                "isaacphone.attach.photo",
                () -> this.phone.push(new PhotoPickerPage(this.phone, path -> ChatPhotos.send(this.phone, this.thread, path)))
            );
            ry += 16;
        }

        if (PhoneClient.places) {
            this.menuRow(g, x0, ry, mw, Glyphs.PIN, "isaacphone.attach.place", () -> PhoneClient.act(ActionPacket.Op.SHARE_PLACE, this.thread));
            ry += 16;
            this.menuRow(g, x0, ry, mw, Glyphs.NAV, "isaacphone.attach.live", () -> this.liveMenu = true);
            ry += 16;
        }

        this.menuRow(
            g,
            x0,
            ry,
            mw,
            Glyphs.PERSON,
            "isaacphone.attach.card",
            () -> this.phone
                .push(new PickPage(this.phone, "isaacphone.share.title", number -> PhoneClient.act(ActionPacket.Op.SHARE_CARD, this.thread, number)))
        );
    }

    private void liveMenu(GuiGraphics g, int iy) {
        PhoneSkin skin = this.skin();
        int mw = Math.min(this.w - 12, 92);
        int x0 = this.x + 6;
        int y1 = iy - 3;
        int y0 = y1 - Live.MINUTES.length * 16 - 4;
        this.phone.hit(this.x, this.y, this.x + this.w, this.y + this.h, () -> this.liveMenu = false);
        skin.menu(g, x0, y0, x0 + mw, y1);

        for (int i = 0; i < Live.MINUTES.length; i++) {
            String choice = String.valueOf(i);
            int ry = y0 + 2 + i * 16;
            boolean hot = this.phone.hit(x0 + 2, ry, x0 + mw - 2, ry + 16, () -> {
                this.liveMenu = false;
                PhoneClient.act(ActionPacket.Op.LIVE_START, this.thread, choice);
            });
            skin.menuRow(g, x0 + 2, ry, x0 + mw - 2, ry + 16, Glyphs.TIMER, this.tr("isaacphone.attach.live_" + Live.MINUTES[i], new Object[0]), hot);
        }
    }

    private void menuRow(GuiGraphics g, int x0, int ry, int mw, Glyph glyph, String key, Runnable run) {
        boolean hot = this.phone.hit(x0 + 2, ry, x0 + mw - 2, ry + 16, () -> {
            this.menu = false;
            run.run();
        });
        this.skin().menuRow(g, x0 + 2, ry, x0 + mw - 2, ry + 16, glyph, this.tr(key, new Object[0]), hot);
    }

    private void recordBar(GuiGraphics g, int iy) {
        PhoneSkin skin = this.skin();
        long now = Util.getMillis();
        skin.recordBar(g, this.x + 6, iy, this.x + this.w - 26, iy + 17, now);
        boolean cancel = this.phone.hit(this.x + 6, iy, this.x + 20, iy + 17, () -> PhoneClient.act(ActionPacket.Op.NOTE_CANCEL));
        Glyphs.CROSS.center(g, this.x + 13.5F, iy + 8.5F, 5.5F, cancel ? skin.text() : skin.dim());
        String time = Ui.duration((int)((now - PhoneClient.recordedAt) / 1000L));
        Ui.text(g, time, this.x + 33, iy + 5, skin.text());
        String limit = " / " + Ui.duration(PhoneClient.noteSeconds);
        int lx = this.x + 33 + this.font.width(time);
        if (lx + this.font.width(limit) <= this.x + this.w - 30) {
            Ui.text(g, limit, lx, iy + 5, skin.dim());
        }

        boolean hot = this.phone.hit(this.x + this.w - 24, iy - 2, this.x + this.w, iy + 19, () -> PhoneClient.act(ActionPacket.Op.NOTE_SEND));
        skin.send(g, this.x + this.w - 14, iy + 8.5F, true, hot);
    }

    private static Component stamp(long time) {
        LocalDate day = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate();
        return day.equals(LocalDate.now()) ? Component.literal(Ui.clock(time)) : Component.empty().append(Ui.when(time)).append(" " + Ui.clock(time));
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.target += (float)delta * 24.0F;
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            if (this.thread.equals(PhoneClient.recording)) {
                PhoneClient.act(ActionPacket.Op.NOTE_SEND);
            } else {
                this.send();
            }

            return true;
        }
    }

    private record Item(ChatPacket.Line line, int top, int bw, int bh, int label, int stamp, List<FormattedCharSequence> parts, int pitch, int tail) {
    }

    private record Place(int x, int y, int z, String dimension, String biome) {
        @Nullable
        static ChatPage.Place parse(String text) {
            String[] parts = text.split("\\|", -1);
            String[] xyz = parts[0].split(",");
            if (xyz.length == 3 && parts.length >= 2) {
                try {
                    return new ChatPage.Place(
                        Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]), parts[1], parts.length > 2 ? parts[2] : ""
                    );
                } catch (NumberFormatException var4) {
                    return null;
                }
            } else {
                return null;
            }
        }
    }
}
