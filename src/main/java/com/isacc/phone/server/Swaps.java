package com.isacc.phone.server;

import com.isacc.phone.data.PhoneData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundSource;

public final class Swaps {
    public static final long WINDOW = 30000L;
    private static final long REPEAT = 3000L;
    private static final Map<UUID, Map<UUID, Long>> ASKED = new HashMap<>();

    public static void bump(ServerPlayer from, ServerPlayer to) {
        if (from != to && !PhoneService.lacksPhone(from)) {
            PhoneData data = PhoneData.get(from.level().getServer());
            PhoneData.Profile a = data.join(from);
            PhoneData.Profile b = data.join(to);
            String fromName = from.getGameProfile().name();
            String toName = to.getGameProfile().name();
            if (PhoneService.lacksPhone(to)) {
                PhoneService.notice(from, "isaacphone.notice.swap_no_phone", toName);
            } else if (a.blocked.contains(b.number) || b.blocked.contains(a.number)) {
                PhoneService.notice(from, "isaacphone.notice.swap_failed", toName);
            } else if (a.contacts.containsKey(b.number) && b.contacts.containsKey(a.number)) {
                PhoneService.notice(from, "isaacphone.notice.swap_already", toName);
            } else {
                long now = System.currentTimeMillis();
                Map<UUID, Long> theirs = ASKED.get(to.getUUID());
                Long asked = theirs == null ? null : theirs.get(from.getUUID());
                if (asked != null && now - asked <= 30000L) {
                    theirs.remove(from.getUUID());
                    PhoneService.addContact(from, b.number, toName);
                    PhoneService.addContact(to, a.number, fromName);
                    PhoneService.notice(from, "isaacphone.notice.swapped", toName);
                    PhoneService.notice(to, "isaacphone.notice.swapped", fromName);
                    cheer(from);
                    cheer(to);
                } else {
                    Map<UUID, Long> mine = ASKED.computeIfAbsent(from.getUUID(), k -> new HashMap<>());
                    Long last = mine.get(to.getUUID());
                    if (last == null || now - last >= 3000L) {
                        mine.put(to.getUUID(), now);
                        PhoneService.notice(from, "isaacphone.notice.swap_asked", toName);
                        PhoneService.notice(to, "isaacphone.notice.swap_request", fromName);
                        to.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_PLING, SoundSource.PLAYERS, to.getX(), to.getY(), to.getZ(), 0.6F, 1.5F, to.getRandom().nextLong()));
                    }
                }
            }
        }
    }

    public static boolean asked(UUID from, UUID to) {
        Map<UUID, Long> mine = ASKED.get(from);
        Long at = mine == null ? null : mine.get(to);
        return at != null && System.currentTimeMillis() - at <= 30000L;
    }

    private static void cheer(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.3F);

        for (ServerPlayer viewer : player.level().players()) {
            if (viewer != player) {
                player.level()
                    .sendParticles(viewer, ParticleTypes.HAPPY_VILLAGER, false, false, player.getX(), player.getY() + 2.1, player.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
            }
        }
    }

    public static void forget(UUID id) {
        ASKED.remove(id);
    }

    public static void reset() {
        ASKED.clear();
    }

    private Swaps() {
    }
}
