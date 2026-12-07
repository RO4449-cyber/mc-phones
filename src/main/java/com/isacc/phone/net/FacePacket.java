package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.Images;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record FacePacket(byte[] png) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FacePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("face"));
    public static final StreamCodec<FriendlyByteBuf, FacePacket> CODEC = StreamCodec.ofMember(FacePacket::encode, FacePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int LIMIT = 16384;

    public FacePacket(FriendlyByteBuf buf) {
        this(buf.readByteArray(16384));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByteArray(this.png);
    }

    public static void handle(FacePacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            Images.face(player, msg.png());
        }
    }
}
