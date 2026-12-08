package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record RecentPacket(SyncPacket.Recent recent) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RecentPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("recent"));
    public static final StreamCodec<FriendlyByteBuf, RecentPacket> CODEC = StreamCodec.ofMember(RecentPacket::encode, RecentPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public RecentPacket(FriendlyByteBuf buf) {
        this(SyncPacket.Recent.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        this.recent.write(buf);
    }

    public static void handle(RecentPacket msg) {
        PhoneClient.recent(msg.recent());
    }
}
