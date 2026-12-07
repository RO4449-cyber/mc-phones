package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record LinePacket(int near, List<LinePacket.Level> levels) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LinePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("line"));
    public static final StreamCodec<FriendlyByteBuf, LinePacket> CODEC = StreamCodec.ofMember(LinePacket::encode, LinePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public LinePacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readList(b -> new LinePacket.Level(b.readUUID(), Math.min(20, b.readUnsignedByte()) / 20.0F)));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.near);
        buf.writeCollection(this.levels, (b, l) -> {
            b.writeUUID(l.key());
            b.writeByte(Math.round(l.level() * 20.0F));
        });
    }

    public static void handle(LinePacket msg) {
        PhoneClient.lines(msg);
    }

    public record Level(UUID key, float level) {
    }
}
