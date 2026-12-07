package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record LivePacket(String key, int x, int y, int z, String dimension, boolean ended) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LivePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("live"));
    public static final StreamCodec<FriendlyByteBuf, LivePacket> CODEC = StreamCodec.ofMember(LivePacket::encode, LivePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public LivePacket(FriendlyByteBuf buf) {
        this(buf.readUtf(48), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(128), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.key, 48);
        buf.writeVarInt(this.x);
        buf.writeVarInt(this.y);
        buf.writeVarInt(this.z);
        buf.writeUtf(this.dimension, 128);
        buf.writeBoolean(this.ended);
    }

    public static void handle(LivePacket msg) {
        PhoneClient.live(msg);
    }
}
