package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.Pictures;
import net.minecraft.network.FriendlyByteBuf;

public record ImagePacket(int image, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ImagePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("image"));
    public static final StreamCodec<FriendlyByteBuf, ImagePacket> CODEC = StreamCodec.ofMember(ImagePacket::encode, ImagePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int LIMIT = 614400;

    public ImagePacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readByteArray(614400));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.image);
        buf.writeByteArray(this.data);
    }

    public static void handle(ImagePacket msg) {
        Pictures.received(msg.image(), msg.data());
    }
}
