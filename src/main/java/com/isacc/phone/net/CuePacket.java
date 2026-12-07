package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.Poses;
import net.minecraft.network.FriendlyByteBuf;

public record CuePacket(int entity, int kind) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CuePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("cue"));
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
