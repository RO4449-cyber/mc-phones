package com.isacc.phone.server;

import com.isacc.phone.Numbers;
import com.isacc.phone.PhoneConfig;
import com.isacc.phone.data.PhoneData;
import com.isacc.phone.net.Net;
import com.isacc.phone.net.ThreadPacket;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Groups {
    public static void create(ServerPlayer player, String rawName, String rawNumbers) {
        if (Messaging.allowed(player)) {
            String name = Messaging.label(rawName);
            if (name.isEmpty()) {
                PhoneService.notice(player, "isaacphone.notice.group_name");
            } else {
                PhoneData data = PhoneData.get(player.level().getServer());
                PhoneData.Profile me = data.join(player);
                Set<UUID> members = new LinkedHashSet<>();

                for (String part : rawNumbers.split(",")) {
                    UUID id = data.owner(Numbers.clean(part));
                    if (id != null && !id.equals(me.id) && !data.profile(id).blocked.contains(me.number)) {
                        members.add(id);
                    }
                }

                if (members.isEmpty()) {
                    PhoneService.notice(player, "isaacphone.notice.group_empty");
                } else if (members.size() + 1 > (Integer)PhoneConfig.GROUP_SIZE.get()) {
                    PhoneService.notice(player, "isaacphone.notice.group_full");
                } else if (Messaging.flooding(me.id)) {
                    PhoneService.notice(player, "isaacphone.notice.slow");
                } else {
                    PhoneData.Chat chat = data.createGroup(me.id, name, members);
                    Messaging.event(player.level().getServer(), chat, me.id, "created", null, name);
                    Net.toPlayer(player, new ThreadPacket(chat.key));
                }
            }
        }
    }

    public static void add(ServerPlayer player, String thread, String raw) {
        if (Messaging.allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Chat chat = group(player, data, thread);
            if (chat != null) {
                UUID target = data.owner(Numbers.clean(raw));
                if (target == null) {
                    PhoneService.notice(player, "isaacphone.notice.no_number");
                } else if (chat.members.contains(target)) {
                    PhoneService.notice(player, "isaacphone.notice.already_member");
                } else if (chat.members.size() >= (Integer)PhoneConfig.GROUP_SIZE.get()) {
                    PhoneService.notice(player, "isaacphone.notice.group_full");
                } else if (data.profile(target).blocked.contains(data.numberOf(player.getUUID()))) {
                    PhoneService.notice(player, "isaacphone.notice.unreachable");
                } else {
                    data.addMember(chat, target);
                    Messaging.event(player.level().getServer(), chat, player.getUUID(), "added", target, "");
                }
            }
        }
    }

    public static void kick(ServerPlayer player, String thread, String raw) {
        MinecraftServer server = player.level().getServer();
        PhoneData data = PhoneData.get(server);
        PhoneData.Chat chat = group(player, data, thread);
        if (chat != null) {
            if (!player.getUUID().equals(chat.owner)) {
                PhoneService.notice(player, "isaacphone.notice.not_admin");
            } else {
                UUID target = data.owner(Numbers.clean(raw));
                if (target != null && !target.equals(player.getUUID()) && chat.members.contains(target)) {
                    Messaging.event(server, chat, player.getUUID(), "removed", target, "");
                    data.removeMember(chat, target);
                    ServerPlayer gone = server.getPlayerList().getPlayer(target);
                    if (gone != null) {
                        PhoneService.sync(gone);
                    }
                }
            }
        }
    }

    public static void leave(ServerPlayer player, String thread) {
        MinecraftServer server = player.level().getServer();
        PhoneData data = PhoneData.get(server);
        PhoneData.Chat chat = group(player, data, thread);
        if (chat != null) {
            Messaging.event(server, chat, player.getUUID(), "left", null, "");
            data.removeMember(chat, player.getUUID());
            if (chat.members.isEmpty()) {
                Notes.deleteAll(server, chat);
            }

            PhoneService.sync(player);
        }
    }

    public static void rename(ServerPlayer player, String thread, String raw) {
        if (Messaging.allowed(player)) {
            PhoneData data = PhoneData.get(player.level().getServer());
            PhoneData.Chat chat = group(player, data, thread);
            if (chat != null) {
                String name = Messaging.label(raw);
                if (name.isEmpty()) {
                    PhoneService.notice(player, "isaacphone.notice.group_name");
                } else if (!name.equals(chat.name)) {
                    data.rename(chat, name);
                    Messaging.event(player.level().getServer(), chat, player.getUUID(), "renamed", null, name);
                }
            }
        }
    }

    @Nullable
    private static PhoneData.Chat group(ServerPlayer player, PhoneData data, String thread) {
        PhoneData.Chat chat = thread.startsWith("g") ? data.resolve(player.getUUID(), thread) : null;
        if (chat == null) {
            PhoneService.notice(player, "isaacphone.notice.no_group");
        }

        return chat;
    }

    private Groups() {
    }
}
