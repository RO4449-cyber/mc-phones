package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.Images;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record UploadPacket(int token, int part, int parts, int purpose, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UploadPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("upload"));
    public static final StreamCodec<FriendlyByteBuf, UploadPacket> CODEC = StreamCodec.ofMember(UploadPacket::encode, UploadPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int CHUNK = 30000;

    public UploadPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readByte(), buf.readByteArray(30000));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.token);
        buf.writeVarInt(this.part);
        buf.writeVarInt(this.parts);
        buf.writeByte(this.purpose);
        buf.writeByteArray(this.data);
    }

    public static void handle(UploadPacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            Images.part(player, msg);
        }
    }
}
