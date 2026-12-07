package com.isacc.phone.paper;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.ServerLevel;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Optional Simple Voice Chat integration on Paper.
 */
public final class PaperVoice {
    private static final long LINE_MSB = 1561281498866958558L;
    private static final long TALK_MS = 350L;

    private final IsaacPhonePlugin plugin;
    private final Map<UUID, Set<UUID>> groups = new ConcurrentHashMap<>();
    private final Set<UUID> muted = ConcurrentHashMap.newKeySet();
    private final Set<UUID> loud = ConcurrentHashMap.newKeySet();
    private final Set<UUID> deaf = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> spoke = new ConcurrentHashMap<>();
    private volatile VoicechatServerApi api;

    public PaperVoice(IsaacPhonePlugin plugin) {
        this.plugin = plugin;
    }

    public void tryHook() {
        try {
            BukkitVoicechatService service = Bukkit.getServicesManager().load(BukkitVoicechatService.class);
            if (service != null) {
                service.registerPlugin(new SvcBridge());
                this.plugin.getLogger().info("Hooked into Simple Voice Chat for real phone call audio.");
            }
        } catch (Throwable ignored) {
            // Simple Voice Chat not installed
        }
    }

    public boolean installed() {
        return this.api != null || Bukkit.getPluginManager().isPluginEnabled("voicechat");
    }

    public boolean hasVoice(UUID id) {
        VoicechatServerApi v = this.api;
        if (v == null) {
            return false;
        }
        VoicechatConnection c = v.getConnectionOf(id);
        return c != null && c.isInstalled() && c.isConnected() && !c.isDisabled();
    }

    public void link(Collection<UUID> members, Set<UUID> mutedSet, Set<UUID> loudSet, Set<UUID> deafSet) {
        Set<UUID> frozen = Set.copyOf(members);
        for (UUID id : frozen) {
            this.groups.put(id, frozen);
            flag(this.muted, id, mutedSet.contains(id));
            flag(this.loud, id, loudSet.contains(id));
            flag(this.deaf, id, deafSet.contains(id));
        }
    }

    public void unlink(UUID id) {
        this.groups.remove(id);
        this.muted.remove(id);
        this.loud.remove(id);
        this.deaf.remove(id);
        this.spoke.remove(id);
    }

    public void clear() {
        this.groups.clear();
        this.muted.clear();
        this.loud.clear();
        this.deaf.clear();
        this.spoke.clear();
    }

    public boolean talking(UUID id, long now) {
        Long at = this.spoke.get(id);
        return at != null && now - at < TALK_MS;
    }

    private static void flag(Set<UUID> set, UUID id, boolean on) {
        if (on) set.add(id);
        else set.remove(id);
    }

    private static UUID lineUuid(UUID from, UUID via, int kind) {
        long mix = from.getMostSignificantBits() * 31L + from.getLeastSignificantBits();
        if (via != null) {
            mix = mix * 1000003L + via.getMostSignificantBits() * 31L + via.getLeastSignificantBits();
        }
        return new UUID(LINE_MSB, (mix << 2) | kind);
    }

    private final class SvcBridge implements VoicechatPlugin {
        @Override
        public String getPluginId() {
            return "isaacphone";
        }

        @Override
        public void registerEvents(EventRegistration registration) {
            registration.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
            registration.registerEvent(VoicechatServerStoppedEvent.class, e -> api = null);
            registration.registerEvent(MicrophonePacketEvent.class, this::onMic);
        }

        private void onMic(MicrophonePacketEvent event) {
            VoicechatServerApi voice = api;
            VoicechatConnection sender = event.getSenderConnection();
            if (voice == null || sender == null) {
                return;
            }
            UUID id = sender.getPlayer().getUuid();
            Set<UUID> group = groups.get(id);
            if (group == null || muted.contains(id)) {
                return;
            }
            spoke.put(id, System.currentTimeMillis());
            MicrophonePacket packet = event.getPacket();
            UUID callChannel = lineUuid(id, null, 1);

            for (UUID listener : group) {
                if (listener.equals(id) || deaf.contains(listener)) {
                    continue;
                }
                VoicechatConnection target = voice.getConnectionOf(listener);
                if (target != null && target.isConnected() && !target.isDisabled()) {
                    voice.sendStaticSoundPacketTo(
                        target,
                        packet.staticSoundPacketBuilder().channelId(callChannel).build()
                    );
                }
                if (loud.contains(listener)) {
                    Player holder = Bukkit.getPlayer(listener);
                    if (holder != null) {
                        ServerLevel level = voice.fromServerLevel(holder.getWorld());
                        Position pos = voice.createPosition(holder.getLocation().getX(), holder.getLocation().getY(), holder.getLocation().getZ());
                        double dist = voice.getVoiceChatDistance();
                        UUID speakerChan = lineUuid(id, listener, 2);
                        for (de.maxhenkel.voicechat.api.ServerPlayer nearby : voice.getPlayersInRange(level, pos, dist)) {
                            UUID nid = nearby.getUuid();
                            if (!nid.equals(id) && !group.contains(nid)) {
                                VoicechatConnection nc = voice.getConnectionOf(nid);
                                if (nc != null && nc.isConnected() && !nc.isDisabled()) {
                                    voice.sendEntitySoundPacketTo(
                                        nc,
                                        packet.entitySoundPacketBuilder()
                                            .channelId(speakerChan)
                                            .entityUuid(listener)
                                            .distance((float)dist)
                                            .build()
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
