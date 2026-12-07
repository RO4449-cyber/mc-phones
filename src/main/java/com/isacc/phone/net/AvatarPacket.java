package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.Pictures;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record AvatarPacket(List<AvatarPacket.Entry> entries) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AvatarPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("avatar"));
    public static final StreamCodec<FriendlyByteBuf, AvatarPacket> CODEC = StreamCodec.ofMember(AvatarPacket::encode, AvatarPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public AvatarPacket(FriendlyByteBuf buf) {
        this(buf.readList(b -> new AvatarPacket.Entry(b.readUUID(), b.readVarInt(), b.readVarInt())));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.entries, (b, e) -> {
            b.writeUUID(e.id());
            b.writeVarInt(e.photo());
            b.writeVarInt(e.face());
        });
    }

    public static void handle(AvatarPacket msg) {
        Pictures.photos(msg);
    }

    public record Entry(UUID id, int photo, int face) {
    }
}
