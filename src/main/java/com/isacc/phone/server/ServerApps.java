package com.isacc.phone.server;

import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.AppsPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ServerApps {
    public static final int MAX = 8;
    private static final long GAP_MS = 1000L;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    public static void save(ServerPlayer player, AppsPacket.Entry e) {
        if (Admin.allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            String name = clean(e.name(), 20);
            if (name.isEmpty()) {
                PhoneService.notice(player, "isaacphone.notice.app_name");
            } else if (e.id() < 0 && data.apps().size() >= 8) {
                PhoneService.notice(player, "isaacphone.notice.app_full");
            } else if (e.id() < 0 || data.app(e.id()) != null) {
                List<PhoneData.AppButton> buttons = new ArrayList<>();

                for (AppsPacket.Button b : e.buttons()) {
                    if (buttons.size() >= 6) {
                        break;
                    }

                    String label = clean(b.label(), 24);
                    String value = b.value().strip();
                    if (value.length() > 256) {
                        value = value.substring(0, 256);
                    }

                    int kind = Math.max(0, Math.min(2, b.kind()));
                    if (kind == 2 && !value.startsWith("https://") && !value.startsWith("http://")) {
                        value = "https://" + value;
                    }

                    if (!label.isEmpty() && !value.isEmpty()) {
                        buttons.add(new PhoneData.AppButton(label, kind, value));
                    }
                }

                String body = e.body().length() > 1000 ? e.body().substring(0, 1000) : e.body();
                data.saveApp(
                    new PhoneData.ServerApp(e.id(), name, AppsPacket.icon(e.icon()), AppsPacket.color(e.color()), clean(e.title(), 48), body.strip(), buttons)
                );
                PhoneService.notice(player, "isaacphone.notice.app_saved");
                broadcast(player.level().getServer());
            }
        }
    }

    public static void delete(ServerPlayer player, int id) {
        if (Admin.allowed(player)) {
            if (PhoneData.get(player.level().getServer()).removeApp(id)) {
                broadcast(player.level().getServer());
            }
        }
    }

    public static void run(ServerPlayer player, int id, int index) {
        PhoneData.ServerApp app = PhoneData.get(player.level().getServer()).app(id);
        if (app != null && index >= 0 && index < app.buttons().size()) {
            PhoneData.AppButton button = app.buttons().get(index);
            if (button.kind() != 2) {
                long now = System.currentTimeMillis();
                Long last = LAST.get(player.getUUID());
                if (last == null || now - last >= 1000L) {
                    LAST.put(player.getUUID(), now);
                    String command = fill(button.value(), player);
                    if (command.startsWith("/")) {
                        command = command.substring(1);
                    }

                    CommandSourceStack source = player.createCommandSourceStack();
                    if (button.kind() == 1) {
                        source = source.withPermission(LevelBasedPermissionSet.GAMEMASTER);
                    }

                    player.level().getServer().getCommands().performPrefixedCommand(source, command);
                }
            }
        }
    }

    static String fill(String command, ServerPlayer player) {
        return command.replace("{player}", player.getGameProfile().name()).replace("{uuid}", player.getStringUUID());
    }

    public static void send(ServerPlayer player) {
        Net.toPlayer(player, packet(player.level().getServer(), Admin.allowed(player)));
    }

    public static void broadcast(MinecraftServer server) {
        AppsPacket open = packet(server, false);
        AppsPacket full = packet(server, true);

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Net.toPlayer(p, Admin.allowed(p) ? full : open);
        }
    }

    public static AppsPacket packet(MinecraftServer server, boolean admin) {
        List<AppsPacket.Entry> out = new ArrayList<>();

        for (PhoneData.ServerApp app : PhoneData.get(server).apps()) {
            List<AppsPacket.Button> buttons = new ArrayList<>();

            for (PhoneData.AppButton b : app.buttons()) {
                boolean shown = admin || b.kind() == 2;
                buttons.add(new AppsPacket.Button(b.label(), b.kind(), shown ? b.value() : ""));
            }

            out.add(new AppsPacket.Entry(app.id(), app.name(), app.icon(), app.color(), app.title(), app.body(), buttons));
        }

        return new AppsPacket(out);
    }

    private static String clean(String text, int max) {
        String out = text.replaceAll("[\\p{Cntrl}]", " ").strip();
        return out.length() > max ? out.substring(0, max).strip() : out;
    }

    public static void forget(UUID id) {
        LAST.remove(id);
    }

    private ServerApps() {
    }
}
