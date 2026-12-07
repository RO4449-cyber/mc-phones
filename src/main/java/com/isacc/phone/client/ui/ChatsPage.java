package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.NewsPacket;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class ChatsPage extends Page {
    private final Page.Scroll scroll = new Page.Scroll();
    @Nullable
    private String armed;

    public ChatsPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.chats.title", new Object[0]).getString(), true);
        this.action(g, Glyphs.COMPOSE, 10.0F, () -> this.phone.push(new ComposePage(this.phone)));
        List<PhoneClient.Convo> list = PhoneClient.convos;
        int bottom = this.y + this.h;
        boolean news = !PhoneClient.news.isEmpty();
        if (list.isEmpty() && !news) {
            this.empty(g, Glyphs.CHAT, "isaacphone.chats.empty", top, bottom);
        } else {
            int rowH = 30;
            int first = news ? rowH : 0;
            this.scroll.content = first + list.size() * rowH;
            this.scroll.view = bottom - top;
            int off = this.scroll.at();
            boolean anyHover = false;
            this.phone.clip(g, this.x, top, this.x + this.w, bottom);
            if (news) {
                this.news(g, top - off, rowH, !list.isEmpty());
            }

            for (int i = 0; i < list.size(); i++) {
                int ry = top + first + i * rowH - off;
                if (ry + rowH >= top && ry <= bottom) {
                    PhoneClient.Convo c = list.get(i);
                    String name = PhoneClient.name(c.thread, c.label);
                    boolean over = this.phone.hover(this.x, ry, this.x + this.w, ry + rowH);
                    anyHover |= over && c.thread.equals(this.armed);
                    Component chip = this.tr(c.thread.equals(this.armed) ? "isaacphone.chats.sure" : "isaacphone.chats.delete", new Object[0]);
                    int del = this.x + this.w - 13 - this.font.width(chip);
                    this.phone.hit(this.x, ry, over ? del : this.x + this.w, ry + rowH, () -> this.phone.push(new ChatPage(this.phone, c.thread)));
                    int bg = skin.page();
                    if (over) {
                        skin.rowHover(g, this.x, ry, this.x + this.w, ry + rowH);
                    }

                    skin.threadAvatar(g, c.thread, c.id, name, this.x + 6, ry + 4, 22, bg);
                    boolean unread = c.unread > 0;
                    Component when = Ui.when(c.time);
                    int nameRoom = over ? del - this.x - 37 : this.w - 36 - this.font.width(when) - 8;
                    Ui.text(
                        g,
                        (Component)(unread ? Ui.bold(Ui.clip(name, nameRoom - 6)) : Component.literal(Ui.clip(name, nameRoom))),
                        this.x + 33,
                        ry + 6,
                        skin.text()
                    );
                    PhoneClient.Typing typing = PhoneClient.typingIn(c.thread);
                    String preview;
                    if (typing == null) {
                        preview = PhoneClient.preview(c);
                    } else if (c.group()) {
                        preview = this.tr("isaacphone.chat.typing_who", new Object[]{PhoneClient.name(typing.number(), typing.label())}).getString();
                    } else {
                        preview = this.tr("isaacphone.chat.typing", new Object[0]).getString();
                    }

                    int ink = typing != null ? skin.accent() : (unread ? skin.text() : skin.dim());
                    Ui.text(g, Ui.clip(preview, over ? del - this.x - 37 : this.w - 36 - (unread ? 18 : 6)), this.x + 33, ry + 17, ink);
                    if (over) {
                        boolean confirm = c.thread.equals(this.armed);
                        boolean hotDel = this.phone.hit(del, ry + 6, this.x + this.w - 4, ry + rowH - 6, () -> {
                            if (c.thread.equals(this.armed)) {
                                PhoneClient.act(ActionPacket.Op.CLEAR, c.thread);
                                this.armed = null;
                            } else {
                                this.armed = c.thread;
                            }
                        });
                        skin.chip(g, del, ry + 7, this.x + this.w - 5, ry + rowH - 7, confirm, hotDel);
                        Ui.center(g, chip, (del + this.x + this.w - 5) / 2, ry + 11, skin.chipText(confirm));
                    } else {
                        Ui.right(g, when, this.x + this.w - 6, ry + 6, unread ? skin.accent() : skin.dim());
                        if (unread) {
                            skin.badge(g, this.x + this.w - 11, ry + 21, c.unread, true);
                        }
                    }

                    if (i < list.size() - 1) {
                        skin.separator(g, this.x + 33, ry + rowH - 1, this.x + this.w);
                    }
                }
            }

            this.phone.unclip(g);
            if (!anyHover) {
                this.armed = null;
            }

            this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
        }
    }

    private void news(GuiGraphics g, int ry, int rowH, boolean line) {
        PhoneSkin skin = this.skin();
        NewsPacket.Item item = PhoneClient.news.get(0);
        boolean hot = this.phone.hit(this.x, ry, this.x + this.w, ry + rowH, () -> this.phone.push(new NewsPage(this.phone)));
        if (hot) {
            skin.rowHover(g, this.x, ry, this.x + this.w, ry + rowH);
        }

        skin.newsIcon(g, this.x + 17, ry + 15, 22.0F);
        boolean unread = PhoneClient.newsUnseen > 0;
        Component when = Ui.when(item.time());
        String title = this.tr("isaacphone.news.title", new Object[0]).getString();
        int nameRoom = this.w - 36 - this.font.width(when) - 8;
        Ui.text(
            g, (Component)(unread ? Ui.bold(Ui.clip(title, nameRoom - 6)) : Component.literal(Ui.clip(title, nameRoom))), this.x + 33, ry + 6, skin.text()
        );
        String preview = item.from().isEmpty() ? item.text() : item.from() + ": " + item.text();
        Ui.text(g, Ui.clip(preview, this.w - 36 - (unread ? 18 : 6)), this.x + 33, ry + 17, unread ? skin.text() : skin.dim());
        Ui.right(g, when, this.x + this.w - 6, ry + 6, unread ? skin.accent() : skin.dim());
        if (unread) {
            skin.badge(g, this.x + this.w - 11, ry + 21, PhoneClient.newsUnseen, true);
        }

        if (line) {
            skin.separator(g, this.x + 33, ry + rowH - 1, this.x + this.w);
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
