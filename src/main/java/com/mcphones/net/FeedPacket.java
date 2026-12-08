package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.Video;
import net.minecraft.network.FriendlyByteBuf;

public record FeedPacket(int slot, int kind, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FeedPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("feed"));
    public static final StreamCodec<FriendlyByteBuf, FeedPacket> CODEC = StreamCodec.ofMember(FeedPacket::encode, FeedPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public FeedPacket(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readByte(), buf.readByteArray(65536));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.slot);
        buf.writeByte(this.kind);
        buf.writeByteArray(this.data);
    }

    public static void handle(FeedPacket msg) {
        Video.feed(msg.slot(), msg.kind(), msg.data());
    }
}
