package com.mcphones.net;

import com.mcphones.MCPhones;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.mcphones.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record NotePacket(String thread, boolean recording) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NotePacket> TYPE = new CustomPacketPayload.Type<>(MCPhones.id("note"));
    public static final StreamCodec<FriendlyByteBuf, NotePacket> CODEC = StreamCodec.ofMember(NotePacket::encode, NotePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public NotePacket(FriendlyByteBuf buf) {
        this(buf.readUtf(32), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
        buf.writeBoolean(this.recording);
    }

    public static void handle(NotePacket msg) {
        PhoneClient.note(msg);
    }
}
