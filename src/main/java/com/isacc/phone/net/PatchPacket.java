package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record PatchPacket(String thread, int id, String text, int[] reactions, int reacted, int react, String byNumber, @Nullable String byLabel, boolean toMine) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PatchPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("patch"));
    public static final StreamCodec<FriendlyByteBuf, PatchPacket> CODEC = StreamCodec.ofMember(PatchPacket::encode, PatchPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public PatchPacket(FriendlyByteBuf buf) {
        this(
            buf.readUtf(32),
            buf.readVarInt(),
            buf.readUtf(512),
            buf.readVarIntArray(16),
            buf.readByte(),
            buf.readByte(),
            buf.readUtf(32),
            buf.readBoolean() ? buf.readUtf(64) : null,
            buf.readBoolean()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
        buf.writeVarInt(this.id);
        buf.writeUtf(this.text, 512);
        buf.writeVarIntArray(this.reactions);
        buf.writeByte(this.reacted);
        buf.writeByte(this.react);
        buf.writeUtf(this.byNumber, 32);
        buf.writeBoolean(this.byLabel != null);
        if (this.byLabel != null) {
            buf.writeUtf(this.byLabel, 64);
        }

        buf.writeBoolean(this.toMine);
    }

    public static void handle(PatchPacket msg) {
        PhoneClient.patch(msg);
    }
}
