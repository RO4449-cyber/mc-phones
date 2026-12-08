package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.Poses;
import net.minecraft.network.FriendlyByteBuf;

public record CuePacket(int entity, int kind) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CuePacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("cue"));
    public static final StreamCodec<FriendlyByteBuf, CuePacket> CODEC = StreamCodec.ofMember(CuePacket::encode, CuePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public CuePacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readByte());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entity);
        buf.writeByte(this.kind);
    }

    public static void handle(CuePacket msg) {
        Poses.cue(msg.entity(), msg.kind());
    }
}
