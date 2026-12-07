package com.isacc.phone.client;

import com.isacc.phone.client.skin.Skins;
import com.isacc.phone.client.ui.PhoneScreen;
import com.isacc.phone.client.ui.Ui;
import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class Waypoint {
    private static final double ARRIVED = 3.5;
    @Nullable
    private static Waypoint.Target target;
    @Nullable
    private static String live;

    public static boolean active(Waypoint.Target t) {
        return t.same(target);
    }

    public static boolean toggle(Waypoint.Target t) {
        if (live != null) {
            Net.toServer(ActionPacket.of(ActionPacket.Op.LIVE_UNWATCH));
        }

        target = t.same(target) && live == null ? null : t;
        live = null;
        return target != null;
    }

    public static void clear() {
        target = null;
        live = null;
    }

    public static boolean following(String key) {
        return key.equals(live) && target != null;
    }

    public static void follow(String key, Waypoint.Target t) {
        target = t;
        live = key;
    }

    public static void move(int x, int y, int z, String dimension) {
        if (target != null) {
            target = new Waypoint.Target(x, y, z, dimension, target.label());
        }
    }

    public static void render(GuiGraphics g, float partialTick, int width, int height) {
        Waypoint.Target t = target;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (t != null && player != null && mc.level != null && !mc.options.hideGui && !(mc.screen instanceof PhoneScreen)) {
            if (mc.level.dimension().identifier().toString().equals(t.dimension())) {
                double dx = t.x() + 0.5 - player.getX();
                double dy = t.y() - player.getY();
                double dz = t.z() + 0.5 - player.getZ();
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance < 3.5) {
                    if (live != null) {
                        Net.toServer(ActionPacket.of(ActionPacket.Op.LIVE_UNWATCH));
                    }

                    target = null;
                    live = null;
                    Tones.connected();
                    PhoneClient.notice("isaacphone.waypoint.arrived");
                } else {
                    float yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
                    float angle = Mth.wrapDegrees(yaw - player.getYRot());
                    String meters = Skins.current().tr("isaacphone.waypoint.meters", Math.round(distance)).getString();
                    Skins.current().waypoint(g, width / 2, 6, angle, Ui.clip(t.label(), 90), meters);
                }
            }
        }
    }

    private Waypoint() {
    }

    public record Target(int x, int y, int z, String dimension, String label) {
        boolean same(@Nullable Waypoint.Target other) {
            return other != null && this.x == other.x && this.y == other.y && this.z == other.z && this.dimension.equals(other.dimension);
        }
    }
}
