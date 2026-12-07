package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.Video;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;

public record PeerPacket(int slot, int kind, int value) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PeerPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("peer"));
    public static final StreamCodec<FriendlyByteBuf, PeerPacket> CODEC = StreamCodec.ofMember(PeerPacket::encode, PeerPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int POSE = 0;
    public static final int REACT = 1;
    public static final int CROUCH = 1;
    public static final int SWING = 2;
    public static final int HURT = 4;

    public PeerPacket(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readByte(), buf.readVarInt());
    }

    public static int pose(float turn, float pitch, int flags) {
        int yaw = Mth.clamp(Math.round(turn / 90.0F * 127.0F), -127, 127) & 0xFF;
        int tilt = Mth.clamp(Math.round(pitch / 90.0F * 127.0F), -127, 127) & 0xFF;
        return yaw | tilt << 8 | (flags & 0xFF) << 16;
    }

    public static float turn(int value) {
        return (byte)(value & 0xFF) / 127.0F * 90.0F;
    }

    public static float pitch(int value) {
        return (byte)(value >> 8 & 0xFF) / 127.0F * 90.0F;
    }

    public static int flags(int value) {
        return value >> 16 & 0xFF;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.slot);
        buf.writeByte(this.kind);
        buf.writeVarInt(this.value);
    }

    public static void handle(PeerPacket msg) {
        Video.peer(msg.slot(), msg.kind(), msg.value());
    }
}
