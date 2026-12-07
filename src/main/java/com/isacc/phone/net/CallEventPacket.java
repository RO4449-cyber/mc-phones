package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record CallEventPacket(int kind, CallPacket.Member who) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CallEventPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("call_event"));
    public static final StreamCodec<FriendlyByteBuf, CallEventPacket> CODEC = StreamCodec.ofMember(CallEventPacket::encode, CallEventPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int JOINED = 0;
    public static final int LEFT = 1;

    public CallEventPacket(FriendlyByteBuf buf) {
        this(buf.readByte(), CallPacket.Member.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.kind);
        this.who.write(buf);
    }

    public static void handle(CallEventPacket msg) {
        PhoneClient.callEvent(msg);
    }
}
