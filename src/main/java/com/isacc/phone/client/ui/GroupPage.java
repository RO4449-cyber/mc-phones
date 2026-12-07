package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.ChatPacket;
import com.isacc.phone.net.SyncPacket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class GroupPage extends Page {
    private static final int ROW = 22;
    @Nullable
    private final String thread;
    private final Page.Scroll scroll = new Page.Scroll();
    private final Set<String> picked = new LinkedHashSet<>();
    private EditBox nameBox;
    private String name = "";
    private boolean filled;
    private boolean leaving;
    @Nullable
    private String removing;

    public GroupPage(PhoneScreen phone, @Nullable String thread) {
        super(phone);
        this.thread = thread;
    }

    public boolean creating() {
        return this.thread == null;
    }

    public void pick(String number) {
        if (!this.picked.remove(number)) {
            if (this.picked.size() + 1 >= PhoneClient.groupSize) {
                this.phone.notice(this.tr("isaacphone.notice.group_full", new Object[0]));
            } else {
                this.picked.add(number);
            }
        }
    }

    public void name(String value) {
        this.name = value;
        if (this.nameBox != null) {
            this.nameBox.setValue(value);
        }
    }

    @Override
    protected void shown() {
        if (this.thread != null) {
            PhoneClient.openChat(this.thread);
        }
    }

    @Override
    protected void hidden() {
        if (this.thread != null) {
            PhoneClient.closeChat();
        }
    }

    @Override
    protected void init() {
        if (this.thread != null && this.name.isEmpty()) {
            this.name = PhoneClient.display(this.thread);
        }

        this.nameBox = this.phone.field(this.x + 13, this.creating() ? this.y + 37 : this.y + 64, this.w - (this.creating() ? 26 : 44), this.name, 32);
        this.nameBox.setResponder(s -> this.name = s);
        if (this.creating()) {
            this.phone.focus(this.nameBox);
        }
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        if (this.creating()) {
            this.create(g);
        } else {
            this.info(g);
        }
    }

    private void create(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        boolean back = this.phone.hit(this.x, this.y, this.x + 24, this.y + 20, this.phone::back);
        skin.back(g, this.x + 7, this.y + 5, back);
        Component make = Ui.bold(this.tr("isaacphone.group.create", new Object[0]).getString());
        int mw = this.font.width(make);
        boolean ok = !this.name.isBlank() && !this.picked.isEmpty();
        boolean hot = ok && this.phone.hit(this.x + this.w - mw - 12, this.y, this.x + this.w, this.y + 20, this::make);
        Ui.right(g, make, this.x + this.w - 7, this.y + 6, !ok ? skin.faint() : (hot ? skin.accentHot() : skin.accent()));
        Component head = Ui.bold(this.tr("isaacphone.group.new", new Object[0]).getString());
        if (this.font.width(head) <= this.w - 2 * (mw + 14)) {
            skin.title(g, head, this.x + this.w / 2, this.y + 6);
        }

        int top = this.y + 20;
        Ui.text(g, this.tr("isaacphone.group.name", new Object[0]), this.x + 9, top + 3, skin.dim());
        skin.field(g, this.x + 7, top + 13, this.x + this.w - 7, top + 29, this.nameBox.isFocused());
        Ui.text(g, this.tr("isaacphone.group.members", new Object[0]), this.x + 9, top + 35, skin.dim());
        Component count = Component.literal(this.picked.size() + 1 + "/" + PhoneClient.groupSize);
        Ui.right(g, count, this.x + this.w - 9, top + 35, skin.dim());
        this.candidates(g, top + 46, this.y + this.h);
    }

    private void candidates(GuiGraphics g, int top, int bottom) {
        PhoneSkin skin = this.skin();
        List<GroupPage.Candidate> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        seen.add(PhoneClient.number);

        for (SyncPacket.Contact c : PhoneClient.contacts) {
            if (seen.add(c.number())) {
                list.add(new GroupPage.Candidate(c.number(), c.name(), c.id()));
            }
        }

        for (SyncPacket.Person p : PhoneClient.people) {
            if (seen.add(p.number())) {
                list.add(new GroupPage.Candidate(p.number(), p.name(), p.id()));
            }
        }

        if (list.isEmpty()) {
            Ui.center(g, this.tr("isaacphone.contacts.empty", new Object[0]), this.x + this.w / 2, top + 10, skin.faint());
        } else {
            this.scroll.content = list.size() * 22;
            this.scroll.view = bottom - top;
            int off = this.scroll.at();
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);

            for (int i = 0; i < list.size(); i++) {
                int ry = top + i * 22 - off;
                if (ry + 22 >= top && ry <= bottom) {
                    GroupPage.Candidate cx = list.get(i);
                    boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + 22, () -> this.pick(cx.number()));
                    if (hot) {
                        skin.rowHover(g, this.x, ry, this.x + this.w, ry + 22);
                    }

                    skin.avatar(g, cx.id(), cx.name(), this.x + 6, ry + 3, 16, skin.page());
                    Ui.text(g, Ui.clip(cx.name(), this.w - 50), this.x + 27, ry + 7, skin.text());
                    skin.check(g, this.x + this.w - 13, ry + 11, this.picked.contains(cx.number()), hot);
                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 27, ry + 22 - 1, this.x + this.w);
                    }
                }
            }

            this.phone.unclip(g);
            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void make() {
        if (!this.name.isBlank() && !this.picked.isEmpty()) {
            PhoneClient.act(ActionPacket.Op.GROUP_NEW, this.name.trim(), String.join(",", this.picked));
        }
    }

    private List<ChatPacket.Person> members() {
        List<ChatPacket.Person> out = new ArrayList<>();

        for (ChatPacket.Person p : PhoneClient.members) {
            if (p.member()) {
                out.add(p);
            }
        }

        return out;
    }

    private boolean changed() {
        String current = PhoneClient.title;
        return current != null && !this.name.isBlank() && !this.name.trim().equals(current);
    }

    private void rename() {
        if (this.changed()) {
            PhoneClient.act(ActionPacket.Op.GROUP_RENAME, this.thread, this.name.trim());
            this.phone.focus(null);
        }
    }

    private void info(GuiGraphics g) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.group.info", new Object[0]).getString(), true);
        String current = PhoneClient.title != null ? PhoneClient.title : PhoneClient.display(this.thread);
        if (!this.filled && PhoneClient.title != null) {
            this.filled = true;
            if (!this.nameBox.isFocused()) {
                this.name(current);
            }
        }

        int cx = this.x + this.w / 2;
        skin.groupAvatar(g, current, cx - 16, top + 2, 32, skin.page());
        boolean dirty = this.changed();
        skin.field(g, this.x + 7, top + 40, this.x + this.w - (dirty ? 25 : 7), top + 56, this.nameBox.isFocused());
        if (dirty) {
            boolean hot = this.phone.hit(this.x + this.w - 23, top + 40, this.x + this.w - 5, top + 56, this::rename);
            skin.check(g, this.x + this.w - 14, top + 48, true, hot);
        }

        List<ChatPacket.Person> others = this.members();
        Ui.center(g, this.tr("isaacphone.chat.members", new Object[]{others.size() + 1}), cx, top + 61, skin.dim());
        this.people(g, others, top + 73, this.y + this.h);
    }

    private void people(GuiGraphics g, List<ChatPacket.Person> others, int top, int bottom) {
        PhoneSkin skin = this.skin();
        boolean full = others.size() + 1 >= PhoneClient.groupSize;
        int rows = others.size() + (full ? 2 : 3);
        this.scroll.content = rows * 22 + 4;
        this.scroll.view = bottom - top;
        int ry = top - this.scroll.at();
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);
        UUID me = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        boolean keep = false;
        this.member(g, ry, PhoneClient.number, this.tr("isaacphone.event.you", new Object[0]).getString(), me, PhoneClient.owner, false);
        ry += 22;

        for (ChatPacket.Person p : others) {
            keep |= this.member(g, ry, p.number(), PhoneClient.name(p.number(), p.label()), p.id(), p.admin(), PhoneClient.owner);
            ry += 22;
        }

        if (!keep) {
            this.removing = null;
        }

        if (!full) {
            Set<String> taken = new HashSet<>();
            taken.add(PhoneClient.number);

            for (ChatPacket.Person p : others) {
                taken.add(p.number());
            }

            String group = this.thread;
            boolean hot = this.phone
                .hit(
                    this.x,
                    ry,
                    this.x + this.w,
                    ry + 22,
                    () -> this.phone
                        .push(new PickPage(this.phone, "isaacphone.group.add", number -> PhoneClient.act(ActionPacket.Op.GROUP_ADD, group, number)) {
                            @Override
                            protected Set<String> taken() {
                                return taken;
                            }
                        })
                );
            if (hot) {
                skin.rowHover(g, this.x, ry, this.x + this.w, ry + 22);
            }

            Ui.circle(g, this.x + 14, ry + 11, 8.0F, 527207679);
            Glyphs.PLUS.center(g, this.x + 14, ry + 11, 7.0F, skin.accent());
            Ui.text(g, this.tr("isaacphone.group.add", new Object[0]), this.x + 27, ry + 7, skin.accent());
            skin.separator(g, this.x + 27, ry + 22 - 1, this.x + this.w);
            ry += 22;
        }

        boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + 22, () -> {
            if (!this.leaving) {
                this.leaving = true;
            } else {
                PhoneClient.act(ActionPacket.Op.GROUP_LEAVE, this.thread);
                this.phone.pop(2);
            }
        });
        if (hot) {
            skin.rowHover(g, this.x, ry, this.x + this.w, ry + 22);
        }

        if (!hot) {
            this.leaving = false;
        }

        Ui.text(g, this.tr(this.leaving ? "isaacphone.group.leave_sure" : "isaacphone.group.leave", new Object[0]), this.x + 12, ry + 7, skin.negative());
        this.phone.unclip(g);
        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    private boolean member(GuiGraphics g, int ry, String number, String label, @Nullable UUID id, boolean owner, boolean removable) {
        PhoneSkin skin = this.skin();
        boolean over = removable && this.phone.hover(this.x, ry, this.x + this.w, ry + 22);
        skin.avatar(g, id, label, this.x + 6, ry + 3, 16, skin.page());
        Component tag = owner ? this.tr("isaacphone.group.admin", new Object[0]) : null;
        boolean confirm = number.equals(this.removing);
        Component chip = this.tr(confirm ? "isaacphone.chats.sure" : "isaacphone.group.remove", new Object[0]);
        int x0 = this.x + this.w - 13 - this.font.width(chip);
        int room = over ? x0 - this.x - 31 : this.w - 34 - (tag != null ? this.font.width(tag) + 6 : 0);
        Ui.text(g, Ui.clip(label, room), this.x + 27, ry + 7, skin.text());
        if (over) {
            boolean hot = this.phone.hit(x0, ry + 4, this.x + this.w - 5, ry + 22 - 4, () -> {
                if (number.equals(this.removing)) {
                    PhoneClient.act(ActionPacket.Op.GROUP_KICK, this.thread, number);
                    this.removing = null;
                } else {
                    this.removing = number;
                }
            });
            skin.chip(g, x0, ry + 5, this.x + this.w - 5, ry + 22 - 5, confirm, hot);
            Ui.center(g, chip, (x0 + this.x + this.w - 5) / 2, ry + 7, skin.chipText(confirm));
        } else if (tag != null) {
            Ui.right(g, tag, this.x + this.w - 8, ry + 7, skin.dim());
        }

        skin.separator(g, this.x + 27, ry + 22 - 1, this.x + this.w);
        return over && number.equals(this.removing);
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }

    @Override
    protected boolean key(int key, int scan, int mods) {
        if (key != 257 && key != 335) {
            return false;
        } else {
            if (this.creating()) {
                this.make();
            } else {
                this.rename();
            }

            return true;
        }
    }

    private record Candidate(String number, String name, @Nullable UUID id) {
    }
}
