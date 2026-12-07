package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record NoticePacket(String key, String arg) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NoticePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("notice"));
    public static final StreamCodec<FriendlyByteBuf, NoticePacket> CODEC = StreamCodec.ofMember(NoticePacket::encode, NoticePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public NoticePacket(String key) {
        this(key, "");
    }

    public NoticePacket(FriendlyByteBuf buf) {
        this(buf.readUtf(128), buf.readUtf(64));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.key, 128);
        buf.writeUtf(this.arg, 64);
    }

    public static void handle(NoticePacket msg) {
        PhoneClient.notice(msg.key(), msg.arg());
    }
}
