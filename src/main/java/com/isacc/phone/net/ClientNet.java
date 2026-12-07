package com.isacc.phone.net;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ClientNet {
    public static void register() {
        reg(HelloPacket.TYPE, HelloPacket::handle);
        reg(SyncPacket.TYPE, SyncPacket::handle);
        reg(ChatPacket.TYPE, ChatPacket::handle);
        reg(MessagePacket.TYPE, MessagePacket::handle);
        reg(CallPacket.TYPE, CallPacket::handle);
        reg(RecentPacket.TYPE, RecentPacket::handle);
        reg(NoticePacket.TYPE, NoticePacket::handle);
        reg(VoicemailPacket.TYPE, VoicemailPacket::handle);
        reg(TypingPacket.TYPE, TypingPacket::handle);
        reg(NotePacket.TYPE, NotePacket::handle);
        reg(ThreadPacket.TYPE, ThreadPacket::handle);
        reg(UploadedPacket.TYPE, UploadedPacket::handle);
        reg(ImagePacket.TYPE, ImagePacket::handle);
        reg(AvatarPacket.TYPE, AvatarPacket::handle);
        reg(BirdPacket.TYPE, BirdPacket::handle);
        reg(TalkPacket.TYPE, TalkPacket::handle);
        reg(CallEventPacket.TYPE, CallEventPacket::handle);
        reg(NewsPacket.TYPE, NewsPacket::handle);
        reg(AdminPacket.TYPE, AdminPacket::handle);
        reg(LinePacket.TYPE, LinePacket::handle);
        reg(RingPacket.TYPE, RingPacket::handle);
        reg(CuePacket.TYPE, CuePacket::handle);
        reg(FeedPacket.TYPE, FeedPacket::handle);
        reg(PeerPacket.TYPE, PeerPacket::handle);
        reg(PatchPacket.TYPE, PatchPacket::handle);
        reg(LivePacket.TYPE, LivePacket::handle);
        reg(WeatherPacket.TYPE, WeatherPacket::handle);
        reg(AppsPacket.TYPE, AppsPacket::handle);
        reg(PinsPacket.TYPE, PinsPacket::handle);
        reg(GamePacket.TYPE, GamePacket::handle);
    }

    private static <T extends CustomPacketPayload> void reg(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
            context.client().execute(() -> handler.accept(payload))
        );
    }

    public static void send(CustomPacketPayload message) {
        ClientPlayNetworking.send(message);
    }

    private ClientNet() {
    }
}
