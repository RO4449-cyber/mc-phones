package com.isacc.phone.client.ui;

import com.isacc.phone.client.MapTiles;
import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.client.SavedPins;
import com.isacc.phone.client.Waypoint;
import com.isacc.phone.client.skin.PhoneSkin;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.PinsPacket;
import com.isacc.phone.server.Live;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class MapPage extends Page {
    private static final float[] ZOOMS = new float[]{4.0F, 2.0F, 1.0F, 0.5F};
    private static final int HOME = 0;
    private static final int SPAWN = 1;
    private static final int DEATH = 2;
    private static final int PLACE = 3;
    private static final int LIVE = 4;
    private static final int SAVED = 5;
    private static final int SPOT = 6;
    private static final int[] COLORS = new int[]{-1006788, -9470818, -11908521, -12743681, -13318311, -7896616, -2068390};
    private static int zoom = 1;
    private double cx;
    private double cz;
    private boolean follow = true;
    private boolean pressing;
    private double moved;
    @Nullable
    private Runnable tap;
    private int clock;
    @Nullable
    private MapPage.Spot picked;

    public MapPage(PhoneScreen phone) {
        super(phone);
    }

    @Override
    protected void shown() {
        PhoneClient.act(ActionPacket.Op.PINS);
        Minecraft mc = Minecraft.getInstance();
        if (this.picked != null && this.picked.kind == 6 && mc.level != null) {
            for (MapPage.Spot s : this.spots(mc.level.dimension().identifier().toString())) {
                if (s.kind == 5 && s.x == this.picked.x && s.z == this.picked.z) {
                    this.picked = s;
                }
            }
        }
    }

    @Override
    protected void tick() {
        if (++this.clock % 100 == 0) {
            PhoneClient.act(ActionPacket.Op.PINS);
        }
    }

    private List<MapPage.Spot> spots(String dim) {
        List<MapPage.Spot> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();

        for (PinsPacket.Pin p : PhoneClient.pins) {
            if (p.dimension().equals(dim)) {
                if (p.kind() == 2) {
                    out.add(new MapPage.Spot(0, p.x(), p.y(), p.z(), dim, this.tr("isaacphone.map.home", new Object[0]).getString(), null, "", 0, -1, 0L));
                } else {
                    int kind = p.kind() == 1 ? 4 : 3;
                    out.add(
                        new MapPage.Spot(
                            kind, p.x(), p.y(), p.z(), dim, PhoneClient.display(p.number()), PhoneClient.idFor(p.number()), p.thread(), p.msg(), -1, p.time()
                        )
                    );
                }
            }
        }

        if (mc.level != null && mc.level.dimension() == Level.OVERWORLD) {
            BlockPos s = mc.level.getRespawnData().pos();
            boolean near = false;

            for (MapPage.Spot o : out) {
                if (o.kind == 0 && Math.abs(o.x - s.getX()) < 4 && Math.abs(o.z - s.getZ()) < 4) {
                    near = true;
                }
            }

            if (!near) {
                out.add(
                    new MapPage.Spot(
                        1, s.getX(), s.getY(), s.getZ(), dim, this.tr("isaacphone.map.spawn", new Object[0]).getString(), null, "", 0, -1, 0L
                    )
                );
            }
        }

        if (mc.player != null) {
            mc.player
                .getLastDeathLocation()
                .ifPresent(
                    d -> {
                        if (d.dimension().identifier().toString().equals(dim)) {
                            BlockPos px = d.pos();
                            out.add(
                                new MapPage.Spot(
                                    2,
                                    px.getX(),
                                    px.getY(),
                                    px.getZ(),
                                    dim,
                                    this.tr("isaacphone.map.death", new Object[0]).getString(),
                                    null,
                                    "",
                                    0,
                                    -1,
                                    0L
                                )
                            );
                        }
                    }
                );
        }

        List<SavedPins.Pin> saved = SavedPins.list();

        for (int i = 0; i < saved.size(); i++) {
            SavedPins.Pin px = saved.get(i);
            if (px.dimension().equals(dim)) {
                out.add(new MapPage.Spot(5, px.x(), px.y(), px.z(), dim, px.name(), null, "", 0, i, 0L));
            }
        }

        return out;
    }

    @Override
    protected void render(GuiGraphics g, int mx, int my, float partialTick) {
        PhoneSkin skin = this.skin();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        int top = this.header(g, this.tr("isaacphone.app.maps", new Object[0]).getString(), true);
        this.action(g, Glyphs.NAV, 9.0F, this::locate);
        if (mc.level != null && me != null) {
            int x0 = this.x;
            int x1 = this.x + this.w;
            int y0 = top;
            int y1 = this.y + this.h + 10;
            float scale = ZOOMS[zoom];
            double px = Mth.lerp(partialTick, me.xo, me.getX());
            double pz = Mth.lerp(partialTick, me.zo, me.getZ());
            if (this.follow) {
                this.cx = px;
                this.cz = pz;
            }

            double halfW = (x1 - x0) / 2.0 / scale;
            double halfH = (y1 - top) / 2.0 / scale;
            double vx0 = this.cx - halfW;
            double vz0 = this.cz - halfH;
            double vx1 = this.cx + halfW;
            double vz1 = this.cz + halfH;
            MapTiles.prepare(mc.level, vx0, vz0, vx1, vz1, scale >= 1.0F ? 1 : 2, 10, Mth.floor(me.getY()));
            this.phone.clip(g, x0, top, x1, y1);
            g.fill(x0, top, x1, y1, -14407894);
            Ui.region(g, MapTiles.ID, x0, top, x1, y1, MapTiles.u(vx0), MapTiles.v(vz0), MapTiles.u(vx1), MapTiles.v(vz1));
            this.phone.hit(x0, top, x1, y1, () -> {
                double wx = this.cx + (this.phone.clickX() - (x0 + x1) / 2.0) / ZOOMS[zoom];
                double wz = this.cz + (this.phone.clickY() - (top + y1) / 2.0) / ZOOMS[zoom];
                this.press(() -> this.drop(Mth.floor(wx), Mth.floor(wz)));
            });
            String dim = mc.level.dimension().identifier().toString();
            List<MapPage.Spot> spots = this.spots(dim);
            if (this.picked != null && this.picked.kind != 6) {
                boolean still = false;

                for (MapPage.Spot s : spots) {
                    if (s.same(this.picked)) {
                        this.picked = s;
                        still = true;
                    }
                }

                if (!still) {
                    this.picked = null;
                }
            }

            int card = this.picked == null ? 30 : 60;
            int cardTop = this.y + this.h - 4 - card;
            long now = Util.getMillis();

            for (MapPage.Spot sx : spots) {
                if (!sx.same(this.picked)) {
                    this.pin(g, sx, false, now, x0, y0, x1, cardTop, vx0, vz0, scale);
                }
            }

            float meX = (float)(x0 + (px - vx0) * scale);
            float meY = (float)(y0 + (pz - vz0) * scale);
            if (meX > x0 - 12 && meX < x1 + 12 && meY > y0 - 12 && meY < y1 + 12) {
                skin.mapMe(g, meX, meY, me.getYRot() + 180.0F);
            }

            if (this.picked != null) {
                this.pin(g, this.picked, true, now, x0, y0, x1, cardTop, vx0, vz0, scale);
            }

            int bx = x1 - 15;
            int by = cardTop - 14;
            boolean out = zoom < ZOOMS.length - 1;
            boolean in = zoom > 0;
            boolean outHot = out && this.phone.hit(bx - 10, by - 10, bx + 10, by + 10, () -> zoom++);
            skin.mapButton(g, bx, by, 9.0F, outHot);
            Ui.round(g, bx - 3.5F, by - 0.6F, bx + 3.5F, by + 0.6F, 0.6F, out ? -1 : 1442840575);
            boolean inHot = in && this.phone.hit(bx - 10, by - 32, bx + 10, by - 12, () -> zoom--);
            skin.mapButton(g, bx, by - 22, 9.0F, inHot);
            Glyphs.PLUS.center(g, bx, by - 22, 7.0F, in ? -1 : 1442840575);
            if (!this.follow) {
                boolean home = this.phone.hit(bx - 10, by - 54, bx + 10, by - 34, this::locate);
                skin.mapButton(g, bx, by - 44, 9.0F, home);
                Glyphs.NAV.center(g, bx, by - 44, 7.0F, skin.accent());
            }

            if (this.picked == null) {
                this.info(g, me, mc, x0 + 6, cardTop, x1 - 6, cardTop + card);
            } else {
                this.details(g, me, this.picked, x0 + 6, cardTop, x1 - 6, cardTop + card);
            }

            this.phone.unclip(g);
        }
    }

    private void pin(GuiGraphics g, MapPage.Spot s, boolean chosen, long now, int x0, int y0, int x1, int y1, double vx0, double vz0, float scale) {
        PhoneSkin skin = this.skin();
        float sx = (float)(x0 + (s.x + 0.5 - vx0) * scale);
        float sy = (float)(y0 + (s.z + 0.5 - vz0) * scale);
        boolean inside = sx >= x0 + 7 && sx <= x1 - 7 && sy >= y0 + 7 && sy <= y1 - 3;
        if (!inside) {
            sx = Mth.clamp(sx, x0 + 6, x1 - 6);
            sy = Mth.clamp(sy, y0 + 6, y1 - 4);
            Ui.circle(g, sx, sy, 3.6F, -855638017);
            Ui.circle(g, sx, sy, 2.7F, COLORS[s.kind]);
            int hx = Math.round(sx);
            int hy = Math.round(sy);
            this.phone.hit(hx - 6, hy - 6, hx + 6, hy + 6, () -> this.press(() -> {
                this.picked = s;
                this.follow = false;
                this.cx = s.x + 0.5;
                this.cz = s.z + 0.5;
            }));
        } else {
            float r = chosen ? 7.5F : 6.2F;
            if (s.kind == 4) {
                float ping = (float)(now % 1600L) / 1600.0F;
                Ui.circle(g, sx, sy, r + 2.0F + 6.0F * ping, Ui.alpha(skin.positive(), 0.45F * (1.0F - ping)));
            }

            if (s.kind != 3 && s.kind != 4) {
                skin.mapPin(g, sx, sy, r, COLORS[s.kind], glyph(s.kind), chosen);
            } else {
                skin.mapPin(g, sx, sy, r, COLORS[s.kind], null, chosen);
                if (s.face != null) {
                    Ui.face(g, Ui.skin(s.face), sx, sy, r - 0.6F);
                } else {
                    Ui.center(g, Component.literal(initial(s.label)), Math.round(sx), Math.round(sy - 3.5F), -1);
                }
            }

            int hx = Math.round(sx);
            int hy = Math.round(sy);
            this.phone.hit(hx - 8, hy - 8, hx + 8, hy + 8, () -> this.press(() -> this.picked = s));
        }
    }

    private static String initial(String name) {
        String t = name.trim();
        return t.isEmpty() ? "?" : t.substring(0, t.offsetByCodePoints(0, 1)).toUpperCase();
    }

    private static Glyph glyph(int kind) {
        return switch (kind) {
            case 0 -> Glyphs.HOME;
            case 1 -> Glyphs.FLAG;
            case 2 -> Glyphs.SKULL;
            default -> Glyphs.PIN;
            case 5 -> Glyphs.STAR;
        };
    }

    private void info(GuiGraphics g, LocalPlayer me, Minecraft mc, int x0, int y0, int x1, int y1) {
        PhoneSkin skin = this.skin();
        skin.mapCard(g, x0, y0, x1, y1);
        this.phone.hit(x0, y0, x1, y1, () -> {});
        float yaw = Mth.wrapDegrees(me.getYRot() + 180.0F);
        int dir = Math.floorMod(Math.round(yaw / 45.0F), 8);
        g.pose().pushMatrix();
        g.pose().translate((float)(x0 + 14), (float)(y0 + 15));
        g.pose().rotate((float)Math.toRadians(yaw));
        Glyphs.NAV.center(g, 0.0F, 0.0F, 9.0F, skin.accent());
        g.pose().popMatrix();
        BlockPos pos = me.blockPosition();
        String biome = WeatherPage.biomeName(mc.level.getBiome(pos));
        String head = this.tr("isaacphone.map.dir." + dir, new Object[0]).getString() + (biome.isEmpty() ? "" : " · " + biome);
        Ui.text(g, Ui.bold(Ui.clip(head, x1 - x0 - 34)), x0 + 27, y0 + 5, skin.text());
        Ui.text(g, Ui.clip(pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), x1 - x0 - 34), x0 + 27, y0 + 16, skin.dim());
    }

    private void details(GuiGraphics g, LocalPlayer me, MapPage.Spot s, int x0, int y0, int x1, int y1) {
        PhoneSkin skin = this.skin();
        skin.mapCard(g, x0, y0, x1, y1);
        this.phone.hit(x0, y0, x1, y1, () -> {});
        if (s.kind != 3 && s.kind != 4) {
            skin.appIcon(g, x0 + 15, y0 + 14, 16.0F, COLORS[s.kind], glyph(s.kind));
        } else {
            skin.avatar(g, s.face, s.label, x0 + 7, y0 + 6, 16, skin.page());
        }

        boolean close = this.phone.hit(x1 - 20, y0, x1, y0 + 20, () -> this.picked = null);
        Glyphs.CROSS.center(g, x1 - 11, y0 + 10, 6.0F, close ? skin.text() : skin.faint());
        Ui.text(g, Ui.bold(Ui.clip(s.label, x1 - x0 - 50)), x0 + 28, y0 + 5, skin.text());
        Ui.text(g, Ui.clip(this.sub(me, s), x1 - x0 - 34), x0 + 28, y0 + 16, skin.dim());
        int by = y0 + 32;
        boolean going = this.going(s);
        String main = s.kind == 4
            ? (going ? "isaacphone.chat.live_following" : "isaacphone.chat.live_follow")
            : (going ? "isaacphone.map.stop" : "isaacphone.map.go");

        String extra = switch (s.kind) {
            case 3, 4 -> "isaacphone.map.chat";
            case 5 -> "isaacphone.map.remove";
            case 6 -> SavedPins.list().size() < 32 ? "isaacphone.map.save" : null;
            default -> null;
        };
        int mid = extra == null ? x1 - 7 : x0 + (x1 - x0) * 3 / 5;
        boolean goHot = this.phone.hit(x0 + 7, by, mid, by + 20, () -> this.go(s));
        skin.wideButton(g, x0 + 7, by, mid, by + 20, this.tr(main, new Object[0]), !going, goHot);
        if (extra != null) {
            boolean moreHot = this.phone.hit(mid + 5, by, x1 - 7, by + 20, () -> this.more(s));
            skin.wideButton(g, mid + 5, by, x1 - 7, by + 20, this.tr(extra, new Object[0]), false, moreHot);
        }
    }

    private String sub(LocalPlayer me, MapPage.Spot s) {
        double dx = s.x + 0.5 - me.getX();
        double dy = s.y - me.getY();
        double dz = s.z + 0.5 - me.getZ();
        String away = this.tr("isaacphone.waypoint.meters", new Object[]{Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz))}).getString();
        if (s.kind == 4) {
            return this.tr("isaacphone.chat.live", new Object[0]).getString() + " · " + away;
        } else {
            return s.kind == 3 && s.time > 0L ? away + " · " + Ui.ago(s.time) : away + " · " + s.x + ", " + s.y + ", " + s.z;
        }
    }

    private Waypoint.Target target(MapPage.Spot s) {
        return new Waypoint.Target(s.x, s.y, s.z, s.dimension, s.label);
    }

    private boolean going(MapPage.Spot s) {
        return s.kind == 4 ? Waypoint.following(Live.key(s.thread, s.msg)) : Waypoint.active(this.target(s));
    }

    private void go(MapPage.Spot s) {
        if (s.kind == 4) {
            PhoneClient.follow(s.thread, s.msg, s.label);
        } else {
            boolean on = Waypoint.toggle(this.target(s));
            this.phone.notice(this.tr(on ? "isaacphone.waypoint.started" : "isaacphone.waypoint.stopped", new Object[0]));
        }
    }

    private void more(MapPage.Spot s) {
        switch (s.kind) {
            case 3:
            case 4:
                this.phone.push(new ChatPage(this.phone, s.thread));
                break;
            case 5:
                SavedPins.remove(s.index);
                this.picked = null;
                this.phone.notice(this.tr("isaacphone.map.removed", new Object[0]));
                break;
            case 6:
                this.phone.push(new MapPinPage(this.phone, s.x, s.y, s.z, s.dimension, s.label));
        }
    }

    private void drop(int wx, int wz) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            if (this.picked != null) {
                this.picked = null;
            } else {
                int h = MapTiles.heightAt(wx, wz);
                int wy = h == Integer.MIN_VALUE ? Mth.floor(mc.player.getY()) : h + 1;
                String label = this.tr("isaacphone.map.spot", new Object[0]).getString();
                BlockPos pos = new BlockPos(wx, wy, wz);
                if (mc.level.hasChunk(wx >> 4, wz >> 4)) {
                    String biome = WeatherPage.biomeName(mc.level.getBiome(pos));
                    if (!biome.isEmpty()) {
                        label = biome;
                    }
                }

                this.picked = new MapPage.Spot(6, wx, wy, wz, mc.level.dimension().identifier().toString(), label, null, "", 0, -1, 0L);
            }
        }
    }

    private void locate() {
        this.follow = true;
    }

    private void press(Runnable action) {
        this.pressing = true;
        this.moved = 0.0;
        this.tap = action;
    }

    @Override
    protected boolean dragged(double mx, double my, double dx, double dy) {
        if (!this.pressing) {
            return false;
        } else {
            this.moved = this.moved + (Math.abs(dx) + Math.abs(dy));
            if (this.moved > 3.0) {
                this.follow = false;
                this.cx = this.cx - dx / ZOOMS[zoom];
                this.cz = this.cz - dy / ZOOMS[zoom];
            }

            return true;
        }
    }

    @Override
    protected void released() {
        if (this.pressing && this.moved <= 3.0 && this.tap != null) {
            this.tap.run();
        }

        this.pressing = false;
        this.tap = null;
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        zoom = Mth.clamp(zoom + (delta > 0.0 ? -1 : 1), 0, ZOOMS.length - 1);
        return true;
    }

    record Spot(int kind, int x, int y, int z, String dimension, String label, @Nullable UUID face, String thread, int msg, int index, long time) {
        boolean same(@Nullable MapPage.Spot o) {
            return o != null
                && o.kind == this.kind
                && o.x == this.x
                && o.z == this.z
                && o.msg == this.msg
                && o.index == this.index
                && o.thread.equals(this.thread);
        }
    }
}
