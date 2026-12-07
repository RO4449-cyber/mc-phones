package com.isacc.phone.voice;

import com.isacc.phone.IsaacPhone;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.AddonLoaderScope;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.api.server.PlasmoVoiceServer;
import su.plo.voice.api.server.audio.capture.PlayerActivationInfo;
import su.plo.voice.api.server.audio.line.ServerSourceLine;
import su.plo.voice.api.server.audio.line.BaseServerSourceLine.Builder;
import su.plo.voice.api.server.audio.source.ServerDirectSource;
import su.plo.voice.api.server.audio.source.ServerEntitySource;
import su.plo.voice.api.server.event.audio.capture.PlayerServerActivationEndEvent;
import su.plo.voice.api.server.event.audio.capture.PlayerServerActivationEvent;
import su.plo.voice.api.server.player.VoicePlayer;
import su.plo.voice.api.server.player.VoiceServerPlayer;
import su.plo.voice.proto.packets.udp.serverbound.PlayerAudioPacket;

@Addon(
    id = "pv-addon-isaacphone",
    name = "Isaac Phone",
    version = "1.12.0",
    authors = {"RowletDev"},
    scope = AddonLoaderScope.SERVER
)
public final class PhoneAddon implements AddonInitializer, Voice.Backend {
    @InjectPlasmoVoice
    private PlasmoVoiceServer voice;
    private ServerSourceLine line;
    private final Map<String, PhoneAddon.Direct> direct = new ConcurrentHashMap<>();
    private final Map<String, PhoneAddon.Around> around = new ConcurrentHashMap<>();
    private final Map<UUID, ServerDirectSource> playback = new ConcurrentHashMap<>();

    public void onAddonInitialize() {
        InputStream icon = PhoneAddon.class.getResourceAsStream("/assets/isaacphone/textures/gui/voice_line.png");
        Builder<ServerSourceLine> builder = icon != null
            ? this.voice.getSourceLineManager().createBuilder(this, "isaacphone", "isaacphone.voice.line", icon, 100)
            : this.voice.getSourceLineManager().createBuilder(this, "isaacphone", "isaacphone.voice.line", "plasmovoice:textures/icons/speaker_radio.png", 100);
        this.line = (ServerSourceLine)builder.setDefaultVolume(1.0).build();
        Voice.backend(this);
        IsaacPhone.LOG.info("Phone calls will go through Plasmo Voice");
    }

    public void onAddonShutdown() {
        for (PhoneAddon.Direct d : this.direct.values()) {
            d.source.remove();
        }

        for (PhoneAddon.Around a : this.around.values()) {
            a.source.remove();
        }

        for (ServerDirectSource s : this.playback.values()) {
            s.remove();
        }

        this.direct.clear();
        this.around.clear();
        this.playback.clear();
        Voice.remove(this);
        this.voice.getEventBus().unregister(this);
        if (this.line != null) {
            this.voice.getSourceLineManager().unregister(this.line);
        }

        this.line = null;
    }

    @Override
    public boolean ready(UUID id) {
        return this.voice.getPlayerManager().getPlayerById(id).<Boolean>map(VoicePlayer::hasVoiceChat).orElse(false);
    }

    @Override
    public double reach() {
        return this.voice.getConfig().voice().proximity().defaultDistance();
    }

    @Override
    public void drop(UUID speaker) {
        this.direct.entrySet().removeIf(e -> {
            if (!e.getValue().speaker.equals(speaker)) {
                return false;
            } else {
                e.getValue().source.remove();
                return true;
            }
        });
        this.around.entrySet().removeIf(e -> {
            if (!e.getValue().speaker.equals(speaker)) {
                return false;
            } else {
                e.getValue().source.remove();
                return true;
            }
        });
    }

    @Override
    public boolean play(UUID listener, byte[] opus, long sequence) {
        if (this.line == null) {
            return false;
        } else {
            ServerDirectSource source = this.playback.computeIfAbsent(listener, id -> {
                Optional<VoiceServerPlayer> target = this.voice.getPlayerManager().getPlayerById(id);
                return target.filter(VoicePlayer::hasVoiceChat).map(p -> this.line.createDirectSource(p, false)).orElse(null);
            });
            if (source == null) {
                return false;
            } else {
                try {
                    return source.sendAudioFrame(this.voice.getDefaultEncryption().encrypt(opus), sequence);
                } catch (Exception var7) {
                    return false;
                }
            }
        }
    }

    @Override
    public void stop(UUID listener, long sequence) {
        ServerDirectSource source = this.playback.remove(listener);
        if (source != null) {
            source.sendAudioEnd(sequence);
            source.remove();
        }
    }

    @EventSubscribe
    public void onSpeak(PlayerServerActivationEvent event) {
        if (this.line != null && event.getActivation().isProximity()) {
            VoicePlayer player = event.getPlayer();
            UUID id = player.getInstance().getUuid();
            PlayerAudioPacket packet = event.getPacket();
            this.tap(id, packet.getData());
            Voice.Route route = Voice.route(id, packet.getDistance());
            if (!route.isEmpty()) {
                boolean stereo = packet.isStereo() && event.getActivation().isStereoSupported();
                PlayerActivationInfo info = new PlayerActivationInfo(player, packet);

                for (UUID listener : route.direct()) {
                    PhoneAddon.Direct d = this.direct(id, listener, player);
                    if (d != null) {
                        if (d.stereo[0] != stereo) {
                            d.stereo[0] = stereo;
                            d.source.setStereo(stereo);
                        }

                        d.source.sendAudioFrame(packet.getData(), packet.getSequenceNumber(), info);
                    }
                }

                for (UUID anchor : route.around()) {
                    PhoneAddon.Around a = this.around(id, anchor);
                    if (a != null) {
                        if (a.stereo[0] != stereo) {
                            a.stereo[0] = stereo;
                            a.source.setStereo(stereo);
                        }

                        a.source.sendAudioFrame(packet.getData(), packet.getSequenceNumber(), packet.getDistance(), info);
                    }
                }
            }
        }
    }

    @EventSubscribe
    public void onSpeakEnd(PlayerServerActivationEndEvent event) {
        if (event.getActivation().isProximity()) {
            UUID id = event.getPlayer().getInstance().getUuid();
            long sequence = event.getPacket().getSequenceNumber();

            for (PhoneAddon.Direct d : this.direct.values()) {
                if (d.speaker.equals(id)) {
                    d.source.sendAudioEnd(sequence);
                }
            }

            for (PhoneAddon.Around a : this.around.values()) {
                if (a.speaker.equals(id)) {
                    a.source.sendAudioEnd(sequence, (short)16);
                }
            }
        }
    }

    private void tap(UUID id, byte[] data) {
        try {
            Voice.heard(id, this.voice.getDefaultEncryption().decrypt(data));
        } catch (Exception var4) {
        }
    }

    private PhoneAddon.Direct direct(UUID speaker, UUID listener, VoicePlayer sender) {
        String key = speaker + ">" + listener;
        PhoneAddon.Direct existing = this.direct.get(key);
        if (existing != null) {
            return existing;
        } else {
            Optional<VoiceServerPlayer> target = this.voice.getPlayerManager().getPlayerById(listener);
            if (!target.isEmpty() && target.get().hasVoiceChat()) {
                ServerDirectSource source = this.line.createDirectSource((VoicePlayer)target.get(), false);
                source.setSender(sender);
                PhoneAddon.Direct made = new PhoneAddon.Direct(speaker, source, new boolean[1]);
                this.direct.put(key, made);
                return made;
            } else {
                return null;
            }
        }
    }

    private PhoneAddon.Around around(UUID speaker, UUID anchor) {
        String key = speaker + "@" + anchor;
        PhoneAddon.Around existing = this.around.get(key);
        if (existing != null) {
            return existing;
        } else {
            Optional<VoiceServerPlayer> holder = this.voice.getPlayerManager().getPlayerById(anchor);
            if (holder.isEmpty()) {
                return null;
            } else {
                ServerEntitySource source = this.line.createEntitySource(holder.get().getInstance(), false);
                Predicate<VoicePlayer> outsiders = p -> {
                    UUID uuid = p.getInstance().getUuid();
                    return !uuid.equals(speaker) && !Voice.callOf(anchor).contains(uuid) && !Voice.hears(speaker, uuid);
                };
                source.addFilter(outsiders);
                PhoneAddon.Around made = new PhoneAddon.Around(speaker, source, new boolean[1]);
                this.around.put(key, made);
                return made;
            }
        }
    }

    private record Around(UUID speaker, ServerEntitySource source, boolean[] stereo) {
    }

    private record Direct(UUID speaker, ServerDirectSource source, boolean[] stereo) {
    }
}
