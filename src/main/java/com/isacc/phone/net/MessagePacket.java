package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record MessagePacket(String thread, @Nullable String label, @Nullable UUID id, @Nullable ChatPacket.Person from, boolean mine, ChatPacket.Line line) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<MessagePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("message"));
    public static final StreamCodec<FriendlyByteBuf, MessagePacket> CODEC = StreamCodec.ofMember(MessagePacket::encode, MessagePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public MessagePacket(FriendlyByteBuf buf) {
        this(
            buf.readUtf(32),
            buf.readBoolean() ? buf.readUtf(64) : null,
            Net.readUuid(buf),
            buf.readBoolean() ? ChatPacket.Person.read(buf) : null,
            buf.readBoolean(),
            ChatPacket.Line.read(buf)
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
        buf.writeBoolean(this.label != null);
        if (this.label != null) {
            buf.writeUtf(this.label, 64);
        }

        Net.writeUuid(buf, this.id);
        buf.writeBoolean(this.from != null);
        if (this.from != null) {
            this.from.write(buf);
        }

        buf.writeBoolean(this.mine);
        this.line.write(buf);
    }

    public static void handle(MessagePacket msg) {
        PhoneClient.message(msg);
    }
}
