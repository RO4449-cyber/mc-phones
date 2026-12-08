package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record VoicemailPacket(SyncPacket.Voicemail voicemail) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoicemailPacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("voicemail"));
    public static final StreamCodec<FriendlyByteBuf, VoicemailPacket> CODEC = StreamCodec.ofMember(VoicemailPacket::encode, VoicemailPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public VoicemailPacket(FriendlyByteBuf buf) {
        this(SyncPacket.Voicemail.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        this.voicemail.write(buf);
    }

    public static void handle(VoicemailPacket msg) {
        PhoneClient.voicemail(msg.voicemail());
    }
}
