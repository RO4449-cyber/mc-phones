package com.isacc.phone.client.ui;

import com.isacc.phone.client.ClientConfig;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.GamePacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GamesPage extends Page {
    static final int RED = -2076582;
    static final int GOLD = -868018;
    static final int X_COLOR = -2068390;
    static final int O_COLOR = -11759655;
    private static final int ROW = 26;
    private final Page.Scroll scroll = new Page.Scroll();

    public GamesPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        PhoneClient.act(ActionPacket.Op.GAMES);
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        int top = this.header(g, this.tr("isaacphone.app.games", new Object[0]).getString(), true);
        int bottom = this.y + this.h;
        this.phone.clip(g, this.x, top, this.x + this.w, bottom);
        int start = top + 3 - this.scroll.at();
        int yy = start;
        int x0 = this.x + 6;
        int x1 = this.x + this.w - 6;
        List<GamePacket.View> invites = new ArrayList<>();
        List<GamePacket.View> mine = new ArrayList<>();

        for (GamePacket.View v : PhoneClient.gameList) {
            if (v.state() == 0 && !v.host()) {
                invites.add(v);
            } else {
                mine.add(v);
            }
        }

        if (!invites.isEmpty()) {
            Ui.text(g, this.tr("isaacphone.games.invites", new Object[0]), this.x + 9, start, skin.dim());
            yy = start + 11;
            skin.panel(g, x0, yy, x1, yy + 26 * invites.size(), 9.0F, false);

            for (int i = 0; i < invites.size(); i++) {
                this.invite(g, invites.get(i), yy, i < invites.size() - 1);
                yy += 26;
            }

            yy += 8;
        }

        Ui.text(g, this.tr("isaacphone.games.friend", new Object[0]), this.x + 9, yy, skin.dim());
        yy += 11;
        int half = (x1 - x0 - 5) / 2;
        this.tile(g, x0, yy, x0 + half, 0);
        this.tile(g, x0 + half + 5, yy, x1, 1);
        yy += 58;
        Ui.text(g, this.tr("isaacphone.games.solo", new Object[0]), this.x + 9, yy, skin.dim());
        yy += 11;
        boolean merge = this.phone.hit(x0, yy, x1, yy + 34, () -> this.phone.push(new MergePage(this.phone)));
        skin.panel(g, x0, yy, x1, yy + 34, 10.0F, merge);
        Ui.round(g, x0 + 6, yy + 5, x0 + 30, yy + 29, 7.0F, -14667206);
        g.renderItem(new ItemStack(Items.DIAMOND), x0 + 10, yy + 9);
        Ui.text(g, Ui.bold(Ui.clip(this.tr("isaacphone.games.merge", new Object[0]).getString(), x1 - x0 - 50)), x0 + 37, yy + 7, skin.text());
        int best = (Integer)ClientConfig.BEST_MERGE.get();
        String sub = best > 0
            ? this.tr("isaacphone.games.best", new Object[]{best}).getString()
            : this.tr("isaacphone.games.merge_hint", new Object[0]).getString();
        Ui.text(g, Ui.clip(sub, x1 - x0 - 50), x0 + 37, yy + 18, skin.dim());
        Glyphs.NEXT.center(g, x1 - 9, yy + 17, 7.0F, merge ? skin.text() : skin.faint());
        yy += 42;
        if (!mine.isEmpty()) {
            Ui.text(g, this.tr("isaacphone.games.yours", new Object[0]), this.x + 9, yy, skin.dim());
            yy += 11;
            skin.panel(g, x0, yy, x1, yy + 26 * mine.size(), 9.0F, false);

            for (int i = 0; i < mine.size(); i++) {
                this.game(g, mine.get(i), yy, i < mine.size() - 1);
                yy += 26;
            }

            yy += 8;
        }

        this.phone.unclip(g);
        this.scroll.content = yy - start;
        this.scroll.view = bottom - top;
        this.scroll.bar(g, skin, this.x + this.w - 3, top, bottom - top);
    }

    private void tile(GuiGraphics g, int x0, int y0, int x1, int kind) {
        PhoneSkin skin = this.skin();
        boolean hot = this.phone.hit(x0, y0, x1, y0 + 52, () -> this.phone.push(new PickPage(this.phone, "isaacphone.games.pick", number -> {
            PhoneClient.act(ActionPacket.Op.GAME_INVITE, number, String.valueOf(kind));
            this.phone.notice(this.tr("isaacphone.games.sent", new Object[0]));
        })));
        skin.panel(g, x0, y0, x1, y0 + 52, 10.0F, hot);
        float cx = (x0 + x1) / 2.0F;
        if (kind == 0) {
            for (int i = 1; i < 3; i++) {
                Ui.round(g, cx - 12.0F, y0 + 6 + i * 8 - 0.5F, cx + 12.0F, y0 + 6 + i * 8 + 0.5F, 0.5F, skin.faint());
                Ui.round(g, cx - 12.0F + i * 8 - 0.5F, y0 + 6, cx - 12.0F + i * 8 + 0.5F, y0 + 30, 0.5F, skin.faint());
            }

            Glyphs.CROSS.center(g, cx - 8.0F, y0 + 10, 5.0F, -2068390);
            Ui.ring(g, cx, y0 + 18, 2.8F, 1.8F, -11759655);
            Glyphs.CROSS.center(g, cx + 8.0F, y0 + 26, 5.0F, -2068390);
        } else {
            Ui.round(g, cx - 15.0F, y0 + 6, cx + 15.0F, y0 + 30, 4.0F, -13809014);
            int[] discs = new int[]{0, 0, 2, 0, 0, 1, 2, 0, 1, 2, 1, 1};

            for (int i = 0; i < 12; i++) {
                float dx = cx - 10.5F + i % 4 * 7;
                float dy = y0 + 11.0F + i / 4 * 7;
                Ui.circle(g, dx, dy, 2.6F, discs[i] == 1 ? -2076582 : (discs[i] == 2 ? -868018 : -15326401));
            }
        }

        this.fit(g, this.tr("isaacphone.games.kind." + kind, new Object[0]), cx, y0 + 37, x1 - x0 - 6, skin.text(), false);
    }

    private void invite(GuiGraphics g, GamePacket.View v, int ry, boolean line) {
        PhoneSkin skin = this.skin();
        String name = PhoneClient.display(v.opponent());
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 26, () -> this.phone.push(new GamePage(this.phone, v.id())));
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 26);
        }

        skin.avatar(g, PhoneClient.idFor(v.opponent()), name, this.x + 10, ry + 4, 18, skin.page());
        Ui.text(g, Ui.clip(name, this.w - 52), this.x + 33, ry + 4, skin.text());
        Ui.text(g, Ui.clip(this.tr("isaacphone.games.kind." + v.kind(), new Object[0]).getString(), this.w - 52), this.x + 33, ry + 14, skin.accent());
        Glyphs.NEXT.center(g, this.x + this.w - 13, ry + 13.0F, 7.0F, hot ? skin.text() : skin.faint());
        if (line) {
            skin.panelSeparator(g, this.x + 33, ry + 26 - 1, this.x + this.w - 6);
        }
    }

    private void game(GuiGraphics g, GamePacket.View v, int ry, boolean line) {
        PhoneSkin skin = this.skin();
        String name = PhoneClient.display(v.opponent());
        boolean hot = this.phone.hit(this.x + 6, ry, this.x + this.w - 6, ry + 26, () -> this.phone.push(new GamePage(this.phone, v.id())));
        if (hot) {
            skin.rowHover(g, this.x + 6, ry, this.x + this.w - 6, ry + 26);
        }

        skin.avatar(g, PhoneClient.idFor(v.opponent()), name, this.x + 10, ry + 4, 18, skin.page());
        Ui.text(g, Ui.clip(name, this.w - 60), this.x + 33, ry + 4, skin.text());
        boolean turn = v.myTurn();
        Component kind = this.tr("isaacphone.games.kind." + v.kind(), new Object[0]);
        String status = kind.getString() + " · " + this.status(v).getString();
        Ui.text(g, Ui.clip(status, this.w - 60), this.x + 33, ry + 14, turn ? skin.accent() : skin.dim());
        if (turn) {
            Ui.circle(g, this.x + this.w - 22, ry + 13.0F, 3.0F, skin.accent());
        }

        Glyphs.NEXT.center(g, this.x + this.w - 13, ry + 13.0F, 7.0F, hot ? skin.text() : skin.faint());
        if (line) {
            skin.panelSeparator(g, this.x + 33, ry + 26 - 1, this.x + this.w - 6);
        }
    }

    Component status(GamePacket.View v) {
        return switch (v.state()) {
            case 0 -> this.tr(v.host() ? "isaacphone.games.waiting" : "isaacphone.games.invited", new Object[0]);
            case 1 -> this.tr(v.myTurn() ? "isaacphone.games.your_turn" : "isaacphone.games.their_turn", new Object[0]);
            default -> switch (v.result()) {
                case 1 -> this.tr("isaacphone.games.won", new Object[0]);
                case 2 -> this.tr("isaacphone.games.lost", new Object[0]);
                case 4 -> this.tr("isaacphone.games.forfeit", new Object[0]);
                default -> this.tr("isaacphone.games.draw", new Object[0]);
            };
        };
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        this.scroll.wheel(delta);
        return true;
    }
}
