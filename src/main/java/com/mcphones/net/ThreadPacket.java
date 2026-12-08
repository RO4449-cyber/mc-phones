package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record ThreadPacket(String thread) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ThreadPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("thread"));
    public static final StreamCodec<FriendlyByteBuf, ThreadPacket> CODEC = StreamCodec.ofMember(ThreadPacket::encode, ThreadPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public ThreadPacket(FriendlyByteBuf buf) {
        this(buf.readUtf(32));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
    }

    public static void handle(ThreadPacket msg) {
        PhoneClient.opened(msg.thread());
    }
}
