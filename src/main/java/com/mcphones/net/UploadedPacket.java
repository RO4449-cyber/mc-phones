package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.Uploads;
import net.minecraft.network.FriendlyByteBuf;

public record UploadedPacket(int token, int image) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UploadedPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("uploaded"));
    public static final StreamCodec<FriendlyByteBuf, UploadedPacket> CODEC = StreamCodec.ofMember(UploadedPacket::encode, UploadedPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public UploadedPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.token);
        buf.writeVarInt(this.image);
    }

    public static void handle(UploadedPacket msg) {
        Uploads.done(msg);
    }
}
