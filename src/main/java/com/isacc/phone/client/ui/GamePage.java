package com.isacc.phone.client.ui;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.GamePacket;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class GamePage extends Page {
    private static final int[][] LINES = new int[][]{{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
    private static final long DROP_MS = 260L;
    private final int id;
    private int seen = -2;
    private long droppedAt;
    private boolean leaving;

    public GamePage(PhoneScreen phone, int id) {
        super(phone);
        this.id = id;
    }

    public int id() {
        return this.id;
    }

    @Override
    protected void shown() {
        PhoneClient.act(ActionPacket.Op.GAMES);
    }

    @Nullable
    private GamePacket.View view() {
        for (GamePacket.View v : PhoneClient.gameList) {
            if (v.id() == this.id) {
                return v;
            }
        }

        return null;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        GamePacket.View v = this.view();
        int top = this.header(
            g,
            v == null ? this.tr("isaacphone.app.games", new Object[0]).getString() : this.tr("isaacphone.games.kind." + v.kind(), new Object[0]).getString(),
            true
        );
        int bottom = this.y + this.h;
        if (v == null) {
            this.empty(g, Glyphs.GAMEPAD, "isaacphone.games.gone", top, bottom);
        } else {
            if (v.last() != this.seen) {
                if (this.seen != -2) {
                    this.droppedAt = Util.getMillis();
                }

                this.seen = v.last();
            }

            int mine = v.first() ? 1 : 2;
            String name = PhoneClient.display(v.opponent());
            int ry = top + 4;
            skin.avatar(g, PhoneClient.idFor(v.opponent()), name, this.x + 9, ry, 20, skin.page());
            Component you = this.tr("isaacphone.games.you", new Object[0]);
            int room = this.w - 52 - this.font.width(you);
            Ui.text(g, Ui.bold(Ui.clip(name, room)), this.x + 35, ry + 1, skin.text());
            int color = v.myTurn() ? skin.accent() : (v.result() != 1 && v.result() != 4 ? (v.result() == 2 ? skin.negative() : skin.dim()) : skin.positive());
            Ui.text(g, Ui.clip(this.status(v).getString(), this.w - 44), this.x + 35, ry + 11, color);
            Ui.right(g, you, this.x + this.w - 20, ry + 1, skin.dim());
            this.mark(g, v.kind(), mine, this.x + this.w - 12, ry + 5, 3.8F);
            ry += 30;
            int boardBottom = v.kind() == 0 ? this.xo(g, v, mine, ry) : this.four(g, v, mine, ry);
            this.buttons(g, v, Math.min(boardBottom + 10, bottom - 26));
        }
    }

    private Component status(GamePacket.View v) {
        String name = PhoneClient.display(v.opponent());

        return switch (v.state()) {
            case 0 -> this.tr(v.host() ? "isaacphone.games.waiting_for" : "isaacphone.games.invited_you", new Object[]{name});
            case 1 -> v.myTurn() ? this.tr("isaacphone.games.your_turn", new Object[0]) : this.tr("isaacphone.games.turn_of", new Object[]{name});
            default -> switch (v.result()) {
                case 1 -> this.tr("isaacphone.games.won", new Object[0]);
                case 2 -> this.tr("isaacphone.games.lost", new Object[0]);
                case 4 -> this.tr("isaacphone.games.left", new Object[]{name});
                default -> this.tr("isaacphone.games.draw", new Object[0]);
            };
        };
    }

    private void mark(GuiGraphics g, int kind, int side, float cx, float cy, float r) {
        if (kind == 0) {
            if (side == 1) {
                Glyphs.CROSS.center(g, cx, cy, r * 1.6F, -2068390);
            } else {
                Ui.ring(g, cx, cy, r, r - 1.3F, -11759655);
            }
        } else {
            Ui.circle(g, cx, cy, r, side == 1 ? -2076582 : -868018);
        }
    }

    private boolean playable(GamePacket.View v) {
        return v.state() == 1 && v.myTurn();
    }

    private int xo(GuiGraphics g, GamePacket.View v, int mine, int top) {
        PhoneSkin skin = this.skin();
        int size = Math.min(this.w - 30, this.y + this.h - top - 40);
        int gap = 4;
        int cell = (size - gap * 2) / 3;
        size = cell * 3 + gap * 2;
        int x0 = this.x + (this.w - size) / 2;
        int[] won = winLine(v.board());

        for (int i = 0; i < 9; i++) {
            int cx0 = x0 + i % 3 * (cell + gap);
            int cy0 = top + i / 3 * (cell + gap);
            int at = i;
            boolean open = this.playable(v) && v.board()[i] == 0;
            boolean hot = open
                && this.phone
                    .hit(cx0, cy0, cx0 + cell, cy0 + cell, () -> PhoneClient.act(ActionPacket.Op.GAME_MOVE, String.valueOf(this.id), String.valueOf(at)));
            boolean lit = won != null && contains(won, i);
            skin.panel(g, cx0, cy0, cx0 + cell, cy0 + cell, 8.0F, hot);
            if (lit) {
                Ui.outline(g, cx0, cy0, cx0 + cell, cy0 + cell, 8.0F, 1.0F, skin.positive());
            } else if (i == v.last()) {
                Ui.outline(g, cx0, cy0, cx0 + cell, cy0 + cell, 8.0F, 0.5F, 1090519039);
            }

            int side = v.board()[i];
            float pop = i == v.last() ? this.pop() : 1.0F;
            if (side != 0) {
                this.mark(g, 0, side, cx0 + cell / 2.0F, cy0 + cell / 2.0F, cell * 0.26F * pop);
            } else if (hot) {
                this.mark(g, 0, mine, cx0 + cell / 2.0F, cy0 + cell / 2.0F, cell * 0.22F);
            }
        }

        return top + size;
    }

    private float pop() {
        float t = Math.min(1.0F, (float)(Util.getMillis() - this.droppedAt) / 260.0F);
        return 0.6F + 0.4F * (1.0F - (1.0F - t) * (1.0F - t));
    }

    private int four(GuiGraphics g, GamePacket.View v, int mine, int top) {
        PhoneSkin skin = this.skin();
        int cell = Math.min((this.w - 16) / 7, (this.y + this.h - top - 50) / 7);
        int bw = cell * 7;
        int x0 = this.x + (this.w - bw) / 2;
        int y0 = top + cell;
        int[] board = v.board();
        int[] won = winFour(board);
        int hover = -1;

        for (int col = 0; col < 7; col++) {
            int chosen = col;
            boolean open = this.playable(v) && board[col] == 0;
            if (open
                && this.phone
                    .hit(
                        x0 + col * cell,
                        top,
                        x0 + (col + 1) * cell,
                        y0 + cell * 6,
                        () -> PhoneClient.act(ActionPacket.Op.GAME_MOVE, String.valueOf(this.id), String.valueOf(chosen))
                    )) {
                hover = col;
            }
        }

        if (hover >= 0) {
            Ui.circle(g, x0 + hover * cell + cell / 2.0F, top + cell / 2.0F, cell * 0.38F, Ui.alpha(mine == 1 ? -2076582 : -868018, 0.8F));
        }

        Ui.round(g, x0 - 3, y0 - 3, x0 + bw + 3, y0 + cell * 6 + 3, 7.0F, -13809014);
        float t = Math.min(1.0F, (float)(Util.getMillis() - this.droppedAt) / 260.0F);

        for (int i = 0; i < 42; i++) {
            float cx = x0 + i % 7 * cell + cell / 2.0F;
            float cy = y0 + i / 7 * cell + cell / 2.0F;
            Ui.circle(g, cx, cy, cell * 0.38F, -15326401);
            int side = board[i];
            if (side != 0) {
                if (i == v.last() && t < 1.0F) {
                    float from = top + cell / 2.0F;
                    cy = from + (cy - from) * t * t;
                }

                Ui.circle(g, cx, cy, cell * 0.38F, side == 1 ? -2076582 : -868018);
                Ui.circle(g, cx, cy, cell * 0.25F, Ui.alpha(-1, 0.12F));
            }
        }

        if (won != null && t >= 1.0F) {
            for (int ix : won) {
                Ui.ring(g, x0 + ix % 7 * cell + cell / 2.0F, y0 + ix / 7 * cell + cell / 2.0F, cell * 0.38F, cell * 0.38F - 1.2F, -1);
            }
        }

        return y0 + cell * 6 + 3;
    }

    private void buttons(GuiGraphics g, GamePacket.View v, int by) {
        PhoneSkin skin = this.skin();
        int x0 = this.x + 8;
        int x1 = this.x + this.w - 8;
        int mid = (x0 + x1) / 2;
        String key = String.valueOf(this.id);
        switch (v.state()) {
            case 0:
                if (v.host()) {
                    boolean hot = this.phone.hit(x0, by, x1, by + 20, () -> this.quit(key));
                    skin.wideButton(g, x0, by, x1, by + 20, this.tr("isaacphone.games.cancel", new Object[0]), false, hot);
                    return;
                }

                boolean yes = this.phone.hit(x0, by, mid - 3, by + 20, () -> PhoneClient.act(ActionPacket.Op.GAME_ACCEPT, key));
                skin.wideButton(g, x0, by, mid - 3, by + 20, this.tr("isaacphone.games.accept", new Object[0]), true, yes);
                boolean no = this.phone.hit(mid + 3, by, x1, by + 20, () -> this.quit(key));
                skin.wideButton(g, mid + 3, by, x1, by + 20, this.tr("isaacphone.games.decline", new Object[0]), false, no);
                break;
            case 1:
                boolean hot = this.phone.hit(x0, by, x1, by + 20, () -> {
                    if (!this.leaving) {
                        this.leaving = true;
                    } else {
                        PhoneClient.act(ActionPacket.Op.GAME_DECLINE, key);
                        this.leaving = false;
                    }
                });
                if (!hot) {
                    this.leaving = false;
                }

                skin.wideButton(
                    g, x0, by, x1, by + 20, this.tr(this.leaving ? "isaacphone.games.leave_again" : "isaacphone.games.leave", new Object[0]), false, hot
                );
                break;
            default:
                boolean again = this.phone.hit(x0, by, mid - 3, by + 20, () -> {
                    PhoneClient.act(ActionPacket.Op.GAME_INVITE, v.opponent(), String.valueOf(v.kind()));
                    this.phone.notice(this.tr("isaacphone.games.sent", new Object[0]));
                    this.quit(key);
                });
                skin.wideButton(g, x0, by, mid - 3, by + 20, this.tr("isaacphone.games.again", new Object[0]), true, again);
                boolean close = this.phone.hit(mid + 3, by, x1, by + 20, () -> this.quit(key));
                skin.wideButton(g, mid + 3, by, x1, by + 20, this.tr("isaacphone.games.close", new Object[0]), false, close);
        }
    }

    private void quit(String key) {
        PhoneClient.act(ActionPacket.Op.GAME_DECLINE, key);
        this.phone.back();
    }

    private static boolean contains(int[] cells, int i) {
        for (int c : cells) {
            if (c == i) {
                return true;
            }
        }

        return false;
    }

    @Nullable
    private static int[] winLine(int[] board) {
        if (board.length != 9) {
            return null;
        } else {
            for (int[] l : LINES) {
                if (board[l[0]] != 0 && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) {
                    return l;
                }
            }

            return null;
        }
    }

    @Nullable
    private static int[] winFour(int[] board) {
        if (board.length != 42) {
            return null;
        } else {
            int[][] dirs = new int[][]{{1, 0}, {0, 1}, {1, 1}, {1, -1}};

            for (int row = 0; row < 6; row++) {
                for (int col = 0; col < 7; col++) {
                    int who = board[row * 7 + col];
                    if (who != 0) {
                        for (int[] d : dirs) {
                            int[] cells = new int[4];
                            int n = 0;

                            while (n < 4) {
                                int c = col + d[0] * n;
                                int r = row + d[1] * n;
                                if (c < 0 || c >= 7 || r < 0 || r >= 6 || board[r * 7 + c] != who) {
                                    break;
                                }

                                cells[n++] = r * 7 + c;
                            }

                            if (n == 4) {
                                return cells;
                            }
                        }
                    }
                }
            }

            return null;
        }
    }
}
