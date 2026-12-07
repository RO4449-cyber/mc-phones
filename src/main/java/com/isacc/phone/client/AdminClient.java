package com.isacc.phone.client;

import com.isacc.phone.net.ActionPacket;
import com.isacc.phone.net.AdminPacket;
import com.isacc.phone.net.Net;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

public final class AdminClient {
    public static final List<AdminPacket.Setting> settings = new ArrayList<>();
    public static final List<AdminPacket.Report> reports = new ArrayList<>();
    public static final List<AdminPacket.Player> players = new ArrayList<>();
    public static final List<AdminPacket.Service> services = new ArrayList<>();
    public static boolean loaded;

    public static void received(AdminPacket msg) {
        settings.clear();
        settings.addAll(msg.settings());
        reports.clear();
        reports.addAll(msg.reports());
        players.clear();
        players.addAll(msg.players());
        services.clear();
        services.addAll(msg.services());
        loaded = true;
    }

    @Nullable
    public static AdminPacket.Service service(String number) {
        for (AdminPacket.Service s : services) {
            if (s.number().equals(number)) {
                return s;
            }
        }

        return null;
    }

    public static void open() {
        Net.toServer(ActionPacket.of(ActionPacket.Op.ADMIN_OPEN));
    }

    @Nullable
    public static AdminPacket.Setting setting(String key) {
        for (AdminPacket.Setting s : settings) {
            if (s.key().equals(key)) {
                return s;
            }
        }

        return null;
    }

    @Nullable
    public static AdminPacket.Player player(UUID id) {
        for (AdminPacket.Player p : players) {
            if (p.id().equals(id)) {
                return p;
            }
        }

        return null;
    }

    public static void reset() {
        settings.clear();
        reports.clear();
        players.clear();
        services.clear();
        loaded = false;
    }

    private AdminClient() {
    }
}
