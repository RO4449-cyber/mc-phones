package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.Images;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record ImageAskPacket(int image) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ImageAskPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("image_ask"));
    public static final StreamCodec<FriendlyByteBuf, ImageAskPacket> CODEC = StreamCodec.ofMember(ImageAskPacket::encode, ImageAskPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public ImageAskPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.image);
    }

    public static void handle(ImageAskPacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            Images.send(player, msg.image());
        }
    }
}
