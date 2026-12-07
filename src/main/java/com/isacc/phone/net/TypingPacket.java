package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record TypingPacket(String thread, String number, @Nullable String label) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TypingPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("typing"));
    public static final StreamCodec<FriendlyByteBuf, TypingPacket> CODEC = StreamCodec.ofMember(TypingPacket::encode, TypingPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public TypingPacket(FriendlyByteBuf buf) {
        this(buf.readUtf(32), buf.readUtf(32), buf.readBoolean() ? buf.readUtf(64) : null);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
        buf.writeUtf(this.number, 32);
        buf.writeBoolean(this.label != null);
        if (this.label != null) {
            buf.writeUtf(this.label, 64);
        }
    }

    public static void handle(TypingPacket msg) {
        PhoneClient.typing(msg);
    }
}
