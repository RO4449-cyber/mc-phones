package com.isacc.phone.server;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.NewsPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class News {
    public static final int KEEP = 30;
    public static final int MAX_FROM = 24;

    public static boolean post(MinecraftServer server, String rawFrom, String rawText) {
        String text = PhoneService.tidy(rawText, 200);
        if (text.isEmpty()) {
            return false;
        } else {
            String from = PhoneService.tidy(rawFrom, 24);
            PhoneData data = PhoneData.get(server);
            PhoneData.News item = data.addNews(from, text, 30, new ArrayList<>());
            IsaacPhone.LOG.info("[phone] announcement{}: {}", from.isEmpty() ? "" : " from " + from, text);
            List<NewsPacket.Item> one = List.of(view(item));

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                Net.toPlayer(p, new NewsPacket(1, item.id(), data.unseenNews(p.getUUID()), one));
            }

            return true;
        }
    }

    public static void welcome(ServerPlayer player) {
        PhoneData data = PhoneData.get(player.level().getServer());
        List<NewsPacket.Item> items = new ArrayList<>();
        List<PhoneData.News> all = data.news();

        for (int i = all.size() - 1; i >= 0; i--) {
            items.add(view(all.get(i)));
        }

        Net.toPlayer(player, new NewsPacket(0, 0, data.unseenNews(player.getUUID()), items));
    }

    public static void seen(ServerPlayer player, String raw) {
        PhoneData.get(player.level().getServer()).seenNews(player.getUUID(), PhoneService.id(raw));
    }

    public static boolean delete(MinecraftServer server, int id) {
        PhoneData data = PhoneData.get(server);
        if (!data.removeNews(id)) {
            return false;
        } else {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                Net.toPlayer(p, new NewsPacket(2, id, data.unseenNews(p.getUUID()), List.of()));
            }

            return true;
        }
    }

    private static NewsPacket.Item view(PhoneData.News item) {
        return new NewsPacket.Item(item.id(), item.time(), item.from(), item.text());
    }

    private News() {
    }
}
