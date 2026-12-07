package com.isacc.phone.server;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.Nullable;

public final class Services {
    public static final int MOST = 20;
    public static final int NAME = 32;

    @Nullable
    public static Services.Service parse(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 3) {
            return null;
        } else {
            String number = Numbers.clean(parts[0]);
            String duty = parts[1].trim();
            String name = parts[2].trim();
            return Numbers.valid(number) && number.equals(parts[0].trim()) && !duty.isEmpty() && !name.isEmpty()
                ? new Services.Service(number, duty, name.length() > 32 ? name.substring(0, 32) : name)
                : null;
        }
    }

    public static List<Services.Service> all() {
        List<Services.Service> out = new ArrayList<>();

        for (String line : PhoneConfig.SERVICES.get()) {
            Services.Service service = parse(line);
            if (service != null) {
                out.add(service);
            }
        }

        return out;
    }

    @Nullable
    public static Services.Service find(String number) {
        for (Services.Service service : all()) {
            if (service.number().equals(number)) {
                return service;
            }
        }

        return null;
    }

    @Nullable
    public static Services.Service byDuty(String duty) {
        for (Services.Service service : all()) {
            if (service.duty().equals(duty)) {
                return service;
            }
        }

        return null;
    }

    public static boolean onDuty(ServerPlayer player, Services.Service service) {
        if (PhoneData.get(player.level().getServer()).staff(service.duty()).contains(player.getUUID())) {
            return true;
        } else if (player.getTags().contains(service.duty())) {
            return true;
        } else {
            Team team = player.getTeam();
            return team != null && team.getName().equals(service.duty());
        }
    }

    public static List<Services.Service> of(ServerPlayer player) {
        List<Services.Service> out = new ArrayList<>();

        for (Services.Service service : all()) {
            if (onDuty(player, service)) {
                out.add(service);
            }
        }

        return out;
    }

    @Nullable
    public static Services.Service as(ServerPlayer player, String number) {
        if (number.isEmpty()) {
            return null;
        } else {
            Services.Service service = find(Numbers.clean(number));
            return service != null && onDuty(player, service) ? service : null;
        }
    }

    static String duty(String name, String number) {
        String key = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        if (key.length() > 16) {
            key = key.substring(0, 16);
        }

        if (key.length() < 3 || byDuty(key) != null) {
            key = "service" + number;
        }

        return key;
    }

    static void store(List<Services.Service> list) {
        List<String> lines = new ArrayList<>();

        for (Services.Service service : list) {
            lines.add(service.line());
        }

        PhoneConfig.SERVICES.set(lines);
        Admin.touch();
    }

    private Services() {
    }

    public record Service(String number, String duty, String name) {
        String line() {
            return this.number + "|" + this.duty + "|" + this.name;
        }
    }
}
