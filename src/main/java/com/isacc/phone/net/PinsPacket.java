package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record PinsPacket(List<PinsPacket.Pin> pins) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PinsPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("pins"));
    public static final StreamCodec<FriendlyByteBuf, PinsPacket> CODEC = StreamCodec.ofMember(PinsPacket::encode, PinsPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int PLACE = 0;
    public static final int LIVE = 1;
    public static final int HOME = 2;

    public PinsPacket(FriendlyByteBuf buf) {
        this(
            buf.readList(
                b -> new PinsPacket.Pin(
                    b.readByte(), b.readUtf(32), b.readUtf(48), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(128), b.readLong()
                )
            )
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.pins, (b, p) -> {
            b.writeByte(p.kind());
            b.writeUtf(p.number(), 32);
            b.writeUtf(p.thread(), 48);
            b.writeVarInt(p.msg());
            b.writeVarInt(p.x());
            b.writeVarInt(p.y());
            b.writeVarInt(p.z());
            b.writeUtf(p.dimension(), 128);
            b.writeLong(p.time());
        });
    }

    public static void handle(PinsPacket msg) {
        PhoneClient.pins(msg);
    }

    public record Pin(int kind, String number, String thread, int msg, int x, int y, int z, String dimension, long time) {
    }
}
