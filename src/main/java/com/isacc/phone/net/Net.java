package com.isacc.phone.net;

import java.util.UUID;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class Net {
    private static final int LARGE = 1024 * 1024;

    public static void register() {
        c2s(ActionPacket.TYPE, ActionPacket.CODEC, ActionPacket::handle, false);
        c2s(UploadPacket.TYPE, UploadPacket.CODEC, UploadPacket::handle, true);
        c2s(ImageAskPacket.TYPE, ImageAskPacket.CODEC, ImageAskPacket::handle, false);
        c2s(AvatarAskPacket.TYPE, AvatarAskPacket.CODEC, AvatarAskPacket::handle, false);
        c2s(FacePacket.TYPE, FacePacket.CODEC, FacePacket::handle, true);
        c2s(FramePacket.TYPE, FramePacket.CODEC, FramePacket::handle, true);
        c2s(AppSavePacket.TYPE, AppSavePacket.CODEC, AppSavePacket::handle, false);

        s2c(HelloPacket.TYPE, HelloPacket.CODEC, false);
        s2c(SyncPacket.TYPE, SyncPacket.CODEC, true);
        s2c(ChatPacket.TYPE, ChatPacket.CODEC, true);
        s2c(MessagePacket.TYPE, MessagePacket.CODEC, false);
        s2c(CallPacket.TYPE, CallPacket.CODEC, false);
        s2c(RecentPacket.TYPE, RecentPacket.CODEC, false);
        s2c(NoticePacket.TYPE, NoticePacket.CODEC, false);
        s2c(VoicemailPacket.TYPE, VoicemailPacket.CODEC, false);
        s2c(TypingPacket.TYPE, TypingPacket.CODEC, false);
        s2c(NotePacket.TYPE, NotePacket.CODEC, false);
        s2c(ThreadPacket.TYPE, ThreadPacket.CODEC, false);
        s2c(UploadedPacket.TYPE, UploadedPacket.CODEC, false);
        s2c(ImagePacket.TYPE, ImagePacket.CODEC, true);
        s2c(AvatarPacket.TYPE, AvatarPacket.CODEC, true);
        s2c(BirdPacket.TYPE, BirdPacket.CODEC, true);
        s2c(TalkPacket.TYPE, TalkPacket.CODEC, false);
        s2c(CallEventPacket.TYPE, CallEventPacket.CODEC, false);
        s2c(NewsPacket.TYPE, NewsPacket.CODEC, true);
        s2c(AdminPacket.TYPE, AdminPacket.CODEC, true);
        s2c(LinePacket.TYPE, LinePacket.CODEC, false);
        s2c(RingPacket.TYPE, RingPacket.CODEC, false);
        s2c(CuePacket.TYPE, CuePacket.CODEC, false);
        s2c(FeedPacket.TYPE, FeedPacket.CODEC, true);
        s2c(PeerPacket.TYPE, PeerPacket.CODEC, false);
        s2c(PatchPacket.TYPE, PatchPacket.CODEC, false);
        s2c(LivePacket.TYPE, LivePacket.CODEC, false);
        s2c(WeatherPacket.TYPE, WeatherPacket.CODEC, false);
        s2c(AppsPacket.TYPE, AppsPacket.CODEC, true);
        s2c(PinsPacket.TYPE, PinsPacket.CODEC, false);
        s2c(GamePacket.TYPE, GamePacket.CODEC, false);
    }

    private static <T extends CustomPacketPayload> void c2s(
        CustomPacketPayload.Type<T> type,
        StreamCodec<FriendlyByteBuf, T> codec,
        BiConsumer<T, ServerPlayer> handler,
        boolean large
    ) {
        if (large) {
            PayloadTypeRegistry.playC2S().registerLarge(type, codec, LARGE);
        } else {
            PayloadTypeRegistry.playC2S().register(type, codec);
        }
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handler.accept(payload, player));
        });
    }

    private static <T extends CustomPacketPayload> void s2c(
        CustomPacketPayload.Type<T> type,
        StreamCodec<FriendlyByteBuf, T> codec,
        boolean large
    ) {
        if (large) {
            PayloadTypeRegistry.playS2C().registerLarge(type, codec, LARGE);
        } else {
            PayloadTypeRegistry.playS2C().register(type, codec);
        }
    }

    public static void toServer(CustomPacketPayload message) {
        ClientNet.send(message);
    }

    public static void toPlayer(ServerPlayer player, CustomPacketPayload message) {
        ServerPlayNetworking.send(player, message);
    }

    public static void toTrackers(ServerPlayer player, CustomPacketPayload message) {
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(watcher, message);
        }
    }

    static void writeUuid(FriendlyByteBuf buf, @Nullable UUID id) {
        buf.writeBoolean(id != null);
        if (id != null) {
            buf.writeUUID(id);
        }
    }

    @Nullable
    static UUID readUuid(FriendlyByteBuf buf) {
        return buf.readBoolean() ? buf.readUUID() : null;
    }

    private Net() {
    }
}
