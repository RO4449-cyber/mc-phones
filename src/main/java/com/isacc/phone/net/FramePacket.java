package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.Videos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record FramePacket(int kind, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FramePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("frame"));
    public static final StreamCodec<FriendlyByteBuf, FramePacket> CODEC = StreamCodec.ofMember(FramePacket::encode, FramePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int LIMIT = 65536;

    public FramePacket(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readByteArray(65536));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.kind);
        buf.writeByteArray(this.data);
    }

    public static void handle(FramePacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            Videos.frame(player, msg);
        }
    }
}
