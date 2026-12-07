package com.isacc.phone.server;

import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.GamePacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Games {
    public static final int XO = 0;
    public static final int FOUR = 1;
    public static final int KINDS = 2;
    static final int PER_PLAYER = 4;
    static final long INVITE_MS = 300000L;
    static final long IDLE_MS = 1800000L;
    static final long DONE_MS = 600000L;
    private static final Map<Integer, Games.Game> GAMES = new HashMap<>();
    private static int seq;
    private static int clock;

    public static boolean enabled() {
        return (Boolean)PhoneConfig.GAMES.get();
    }

    public static void invite(ServerPlayer player, String number, int kind) {
        if (enabled() && kind >= 0 && kind < 2 && Messaging.allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            UUID other = data.owner(number);
            if (other != null && !other.equals(player.getUUID())) {
                ServerPlayer friend = player.level().getServer().getPlayerList().getPlayer(other);
                if (friend == null || PhoneService.lacksPhone(friend) || data.profile(other).blocked.contains(data.numberOf(player.getUUID()))) {
                    PhoneService.notice(player, "isaacphone.notice.game_unreachable");
                } else if (count(player.getUUID()) < 4 && count(other) < 4) {
                    Games.Game game = new Games.Game(++seq, kind, player.getUUID(), other);
                    GAMES.put(game.id, game);
                    send(player, 0, game.id);
                    send(friend, 1, game.id);
                } else {
                    PhoneService.notice(player, "isaacphone.notice.game_full");
                }
            }
        }
    }

    public static void accept(ServerPlayer player, int id) {
        Games.Game game = GAMES.get(id);
        if (game != null && game.guest.equals(player.getUUID()) && game.state == 0) {
            game.state = 1;
            game.touched = System.currentTimeMillis();
            send(player, 0, id);
            ServerPlayer host = player.level().getServer().getPlayerList().getPlayer(game.host);
            if (host != null) {
                send(host, 2, id);
            }
        }
    }

    public static void decline(ServerPlayer player, int id) {
        Games.Game game = GAMES.get(id);
        if (game != null && game.has(player.getUUID())) {
            if (game.state == 0) {
                GAMES.remove(id);
                send(player, 0, id);
                ServerPlayer other = player.level().getServer().getPlayerList().getPlayer(game.other(player.getUUID()));
                if (other != null) {
                    send(other, player.getUUID().equals(game.guest) ? 5 : 0, id);
                }
            } else if (game.state == 1) {
                game.state = 2;
                game.forfeit = true;
                game.winner = 3 - game.side(player.getUUID());
                game.touched = System.currentTimeMillis();
                both(player.level().getServer(), game, 4);
            } else {
                GAMES.remove(id);
                send(player, 0, id);
            }
        }
    }

    public static void move(ServerPlayer player, int id, int cell) {
        Games.Game game = GAMES.get(id);
        if (game != null && game.state == 1 && game.has(player.getUUID())) {
            int side = game.side(player.getUUID());
            if (game.mover == side) {
                int at = place(game.kind, game.board, cell, side);
                if (at >= 0) {
                    game.last = at;
                    game.touched = System.currentTimeMillis();
                    int won = winner(game.kind, game.board);
                    if (won == 0 && !full(game.board)) {
                        game.mover = 3 - side;
                        both(player.level().getServer(), game, 3);
                    } else {
                        game.state = 2;
                        game.winner = won;
                        both(player.level().getServer(), game, 4);
                    }
                }
            }
        }
    }

    public static void list(ServerPlayer player) {
        send(player, 0, 0);
    }

    static int place(int kind, int[] board, int cell, int side) {
        if (kind == 0) {
            if (cell >= 0 && cell < 9 && board[cell] == 0) {
                board[cell] = side;
                return cell;
            } else {
                return -1;
            }
        } else if (cell >= 0 && cell < 7) {
            for (int row = 5; row >= 0; row--) {
                int at = row * 7 + cell;
                if (board[at] == 0) {
                    board[at] = side;
                    return at;
                }
            }

            return -1;
        } else {
            return -1;
        }
    }

    static int winner(int kind, int[] board) {
        if (kind == 0) {
            int[][] lines = new int[][]{{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

            for (int[] l : lines) {
                if (board[l[0]] != 0 && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) {
                    return board[l[0]];
                }
            }

            return 0;
        } else {
            int[][] dirs = new int[][]{{1, 0}, {0, 1}, {1, 1}, {1, -1}};

            for (int row = 0; row < 6; row++) {
                for (int col = 0; col < 7; col++) {
                    int who = board[row * 7 + col];
                    if (who != 0) {
                        for (int[] d : dirs) {
                            int n;
                            for (n = 1; n < 4; n++) {
                                int c = col + d[0] * n;
                                int r = row + d[1] * n;
                                if (c < 0 || c >= 7 || r < 0 || r >= 6 || board[r * 7 + c] != who) {
                                    break;
                                }
                            }

                            if (n == 4) {
                                return who;
                            }
                        }
                    }
                }
            }

            return 0;
        }
    }

    static boolean full(int[] board) {
        for (int v : board) {
            if (v == 0) {
                return false;
            }
        }

        return true;
    }

    private static int count(UUID id) {
        int n = 0;

        for (Games.Game g : GAMES.values()) {
            if (g.has(id) && g.state != 2) {
                n++;
            }
        }

        return n;
    }

    private static void both(MinecraftServer server, Games.Game game, int event) {
        for (UUID id : new UUID[]{game.host, game.guest}) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                boolean mine = event == 3 && game.mover != game.side(id);
                send(p, mine ? 0 : event, game.id);
            }
        }
    }

    static void send(ServerPlayer player, int event, int about) {
        Net.toPlayer(player, new GamePacket(views(player.level().getServer(), player.getUUID()), event, about));
    }

    public static List<GamePacket.View> views(MinecraftServer server, UUID me) {
        PhoneData data = PhoneData.get(server);
        List<GamePacket.View> out = new ArrayList<>();

        for (Games.Game g : GAMES.values()) {
            if (g.has(me)) {
                int side = g.side(me);
                int result = 0;
                if (g.state == 2) {
                    if (g.winner == 0) {
                        result = 3;
                    } else if (g.winner == side) {
                        result = g.forfeit ? 4 : 1;
                    } else {
                        result = 2;
                    }
                }

                out.add(
                    new GamePacket.View(
                        g.id,
                        g.kind,
                        data.numberOf(g.other(me)),
                        g.host.equals(me),
                        side == 1,
                        (int[])g.board.clone(),
                        g.state == 1 && g.mover == side,
                        g.state,
                        result,
                        g.last,
                        g.touched
                    )
                );
            }
        }

        out.sort((a, b) -> Long.compare(b.time(), a.time()));
        return out;
    }

    public static void tick(MinecraftServer server) {
        if (!GAMES.isEmpty() && ++clock % 200 == 0) {
            long now = System.currentTimeMillis();

            for (Games.Game g : new ArrayList<>(GAMES.values())) {
                long idle = now - g.touched;
                boolean stale = g.state == 0 ? idle > 300000L : (g.state == 2 ? idle > 600000L : idle > 1800000L);
                if (stale) {
                    GAMES.remove(g.id);

                    for (UUID id : new UUID[]{g.host, g.guest}) {
                        ServerPlayer p = server.getPlayerList().getPlayer(id);
                        if (p != null) {
                            send(p, 0, 0);
                        }
                    }
                }
            }
        }
    }

    @Nullable
    static Games.Game game(int id) {
        return GAMES.get(id);
    }

    public static void reset() {
        GAMES.clear();
        seq = 0;
        clock = 0;
    }

    private Games() {
    }

    static final class Game {
        final int id;
        final int kind;
        final UUID host;
        final UUID guest;
        final int[] board;
        int state = 0;
        int mover = 1;
        int winner;
        boolean forfeit;
        int last = -1;
        long touched = System.currentTimeMillis();

        Game(int id, int kind, UUID host, UUID guest) {
            this.id = id;
            this.kind = kind;
            this.host = host;
            this.guest = guest;
            this.board = new int[kind == 0 ? 9 : 42];
        }

        boolean has(UUID id) {
            return this.host.equals(id) || this.guest.equals(id);
        }

        int side(UUID id) {
            return this.host.equals(id) ? 1 : 2;
        }

        UUID other(UUID id) {
            return this.host.equals(id) ? this.guest : this.host;
        }
    }
}
