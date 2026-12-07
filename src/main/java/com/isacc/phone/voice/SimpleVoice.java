package com.isacc.phone.voice;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.client.SvcSound;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.ServerLevel;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.Group.Type;
import de.maxhenkel.voicechat.api.VolumeCategory.Builder;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.OpenALSoundEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent.EntitySound;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent.StaticSound;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

public final class SimpleVoice implements VoicechatPlugin, Voice.Backend {
    static final String CATEGORY = "isaacphone";
    private static final long LINE = 1561281498866958558L;
    private volatile VoicechatServerApi api;
    private volatile double whisper = 24.0;
    private volatile boolean spectators;
    private final Map<UUID, StaticAudioChannel> playback = new ConcurrentHashMap<>();

    public String getPluginId() {
        return "isaacphone";
    }

    public void registerEvents(EventRegistration events) {
        events.registerEvent(VoicechatServerStartedEvent.class, this::started);
        events.registerEvent(VoicechatServerStoppedEvent.class, event -> this.stopped());
        events.registerEvent(MicrophonePacketEvent.class, this::speak);
        events.registerEvent(StaticSound.class, event -> SvcSound.heard(event));
        events.registerEvent(EntitySound.class, event -> SvcSound.heard(event));
        events.registerEvent(OpenALSoundEvent.class, event -> SvcSound.placed(event));
    }

    public static UUID line(UUID from, @Nullable UUID via, int kind) {
        long mix = from.getMostSignificantBits() * 31L + from.getLeastSignificantBits();
        if (via != null) {
            mix = mix * 1000003L + via.getMostSignificantBits() * 31L + via.getLeastSignificantBits();
        }

        return new UUID(1561281498866958558L, mix << 2 | kind);
    }

    public static int kind(UUID channel) {
        return channel.getMostSignificantBits() == 1561281498866958558L ? (int)(channel.getLeastSignificantBits() & 3L) : 0;
    }

    private void started(VoicechatServerStartedEvent event) {
        this.api = event.getVoicechat();
        Builder category = this.api
            .volumeCategoryBuilder()
            .setId("isaacphone")
            .setName("Phone calls")
            .setNameTranslationKey("isaacphone.voice.line")
            .setDescription("Voices coming through Isaac Phone");
        int[][] icon = icon();
        if (icon != null) {
            category.setIcon(icon);
        }

        this.api.registerVolumeCategory(category.build());
        this.settings();
        Voice.backend(this);
        IsaacPhone.LOG.info("Phone calls will go through Simple Voice Chat");
    }

    private void settings() {
        Properties props = new Properties();

        try (InputStream in = Files.newInputStream(FabricLoader.getInstance().getConfigDir().resolve("voicechat").resolve("voicechat-server.properties"))) {
            props.load(in);
        } catch (RuntimeException | IOException var8) {
            return;
        }

        try {
            this.whisper = Double.parseDouble(props.getProperty("whisper_distance", "24").trim());
        } catch (NumberFormatException var6) {
        }

        this.spectators = Boolean.parseBoolean(props.getProperty("spectator_interaction", "false").trim());
    }

    private void stopped() {
        Voice.remove(this);
        this.playback.clear();
        this.api = null;
    }

    @Override
    public boolean ready(UUID id) {
        VoicechatServerApi voice = this.api;
        if (voice == null) {
            return false;
        } else {
            VoicechatConnection connection = voice.getConnectionOf(id);
            return connection != null && connection.isInstalled() && connection.isConnected() && !connection.isDisabled();
        }
    }

    @Override
    public void drop(UUID speaker) {
    }

    @Override
    public double reach() {
        VoicechatServerApi voice = this.api;
        return voice == null ? 48.0 : voice.getVoiceChatDistance();
    }

    @Nullable
    private Group group(UUID id) {
        VoicechatServerApi voice = this.api;
        VoicechatConnection connection = voice == null ? null : voice.getConnectionOf(id);
        return connection == null ? null : connection.getGroup();
    }

    @Override
    public boolean grouped(ServerPlayer speaker, ServerPlayer listener) {
        Group mine = this.group(speaker.getUUID());
        Group theirs = this.group(listener.getUUID());
        return mine != null && theirs != null && mine.getId().equals(theirs.getId());
    }

    @Override
    public double heard(ServerPlayer speaker, ServerPlayer listener, double reach) {
        if (this.grouped(speaker, listener)) {
            return 1.0;
        } else {
            Group mine = this.group(speaker.getUUID());
            Group theirs = this.group(listener.getUUID());
            if (mine != null && mine.getType() != Type.OPEN) {
                return 0.0;
            } else if (theirs != null && theirs.getType() == Type.ISOLATED) {
                return 0.0;
            } else {
                return speaker.isSpectator() && !this.spectators ? 0.0 : Voice.fade(speaker, listener, reach, 0.5);
            }
        }
    }

    @Override
    public UUID key(UUID speaker) {
        return line(speaker, null, 1);
    }

    @Override
    public boolean play(UUID listener, byte[] opus, long sequence) {
        VoicechatServerApi voice = this.api;
        ServerPlayer player = Voice.player(listener);
        if (voice != null && player != null) {
            StaticAudioChannel channel = this.playback
                .computeIfAbsent(
                    listener,
                    id -> {
                        VoicechatConnection connection = voice.getConnectionOf(id);
                        if (connection == null) {
                            return null;
                        } else {
                            StaticAudioChannel made = voice.createStaticAudioChannel(
                                line(UUID.randomUUID(), null, 3), voice.fromServerLevel(player.level()), connection
                            );
                            if (made != null) {
                                made.setCategory("isaacphone");
                            }

                            return made;
                        }
                    }
                );
            if (channel == null) {
                return false;
            } else {
                channel.send(opus);
                return true;
            }
        } else {
            return false;
        }
    }

    @Override
    public void stop(UUID listener, long sequence) {
        StaticAudioChannel channel = this.playback.remove(listener);
        if (channel != null) {
            channel.flush();
        }
    }

    void speak(MicrophonePacketEvent event) {
        VoicechatServerApi voice = this.api;
        VoicechatConnection sender = event.getSenderConnection();
        if (voice != null && sender != null) {
            UUID id = sender.getPlayer().getUuid();
            MicrophonePacket packet = (MicrophonePacket)event.getPacket();
            Voice.heard(id, packet.getOpusEncodedData());
            double distance = packet.isWhispering() ? this.whisper : voice.getVoiceChatDistance();
            Voice.Route route = Voice.route(id, distance);
            if (!route.isEmpty()) {
                UUID call = line(id, null, 1);

                for (UUID listener : route.direct()) {
                    VoicechatConnection target = voice.getConnectionOf(listener);
                    if (target != null && target.isConnected() && !target.isDisabled()) {
                        voice.sendStaticSoundPacketTo(
                            target,
                            (StaticSoundPacket)((de.maxhenkel.voicechat.api.packets.StaticSoundPacket.Builder)((de.maxhenkel.voicechat.api.packets.StaticSoundPacket.Builder)packet.staticSoundPacketBuilder()
                                        .channelId(call))
                                    .category("isaacphone"))
                                .build()
                        );
                    }
                }

                for (UUID anchor : route.around()) {
                    ServerPlayer holder = Voice.player(anchor);
                    if (holder != null) {
                        ServerLevel level = voice.fromServerLevel(holder.level());
                        Position at = voice.createPosition(holder.getX(), holder.getY(), holder.getZ());
                        UUID speaker = line(id, anchor, 2);

                        for (de.maxhenkel.voicechat.api.ServerPlayer nearby : voice.getPlayersInRange(level, at, distance)) {
                            UUID uuid = nearby.getUuid();
                            if (!uuid.equals(id) && !Voice.callOf(anchor).contains(uuid) && !Voice.hears(id, uuid)) {
                                VoicechatConnection target = voice.getConnectionOf(uuid);
                                if (target != null && target.isConnected() && !target.isDisabled()) {
                                    voice.sendEntitySoundPacketTo(
                                        target,
                                        (EntitySoundPacket)((de.maxhenkel.voicechat.api.packets.EntitySoundPacket.Builder)((de.maxhenkel.voicechat.api.packets.EntitySoundPacket.Builder)packet.entitySoundPacketBuilder()
                                                    .channelId(speaker))
                                                .entityUuid(anchor)
                                                .distance((float)distance)
                                                .category("isaacphone"))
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

    private static int[][] icon() {
        try {
            int[][] icon;
            try (InputStream in = SimpleVoice.class.getResourceAsStream("/assets/isaacphone/textures/gui/voice_line.png")) {
                if (in == null) {
                    return null;
                }

                BufferedImage image = ImageIO.read(in);
                if (image != null && image.getWidth() == 16 && image.getHeight() == 16) {
                    icon = new int[16][16];

                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            icon[x][y] = image.getRGB(x, y);
                        }
                    }

                    return icon;
                }

                icon = null;
            }

            return icon;
        } catch (Exception var7) {
            return null;
        }
    }
}
