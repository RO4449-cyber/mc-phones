package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.Tones;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record RingPacket(int entity, int tone, BlockPos at) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RingPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("ring"));
    public static final StreamCodec<FriendlyByteBuf, RingPacket> CODEC = StreamCodec.ofMember(RingPacket::encode, RingPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public RingPacket(int entity, int tone) {
        this(entity, tone, BlockPos.ZERO);
    }

    public RingPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readBlockPos());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entity);
        buf.writeVarInt(this.tone);
        buf.writeBlockPos(this.at);
    }

    public static void handle(RingPacket msg) {
        
            if (msg.entity() >= 0) {
                Tones.ringFrom(msg.entity(), msg.tone());
            } else {
                Tones.ringAt(msg.at(), msg.tone());
            }
        
    }
}
