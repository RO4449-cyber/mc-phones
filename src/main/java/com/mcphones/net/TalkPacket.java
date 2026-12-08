package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record TalkPacket(int talking) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TalkPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("talk"));
    public static final StreamCodec<FriendlyByteBuf, TalkPacket> CODEC = StreamCodec.ofMember(TalkPacket::encode, TalkPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public TalkPacket(FriendlyByteBuf buf) {
        this(buf.readInt());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.talking);
    }

    public static void handle(TalkPacket msg) {
        PhoneClient.talk(msg.talking());
    }
}
