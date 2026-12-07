package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record HelloPacket(
    String number,
    boolean needPhone,
    boolean directory,
    boolean voice,
    boolean voicemail,
    List<HelloPacket.Service> services,
    int noteSeconds,
    int groupSize,
    boolean places,
    boolean bird,
    boolean images,
    int imageKB,
    boolean admin,
    boolean video,
    int videoFps,
    int videoKB,
    boolean games
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HelloPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("hello"));
    public static final StreamCodec<FriendlyByteBuf, HelloPacket> CODEC = StreamCodec.ofMember(HelloPacket::encode, HelloPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public HelloPacket(FriendlyByteBuf buf) {
        this(
            buf.readUtf(32),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readList(b -> new HelloPacket.Service(b.readUtf(32), b.readUtf(64), b.readBoolean())),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readVarInt(),
            buf.readBoolean(),
            buf.readBoolean(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readBoolean()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.number, 32);
        buf.writeBoolean(this.needPhone);
        buf.writeBoolean(this.directory);
        buf.writeBoolean(this.voice);
        buf.writeBoolean(this.voicemail);
        buf.writeCollection(this.services, (b, s) -> {
            b.writeUtf(s.number(), 32);
            b.writeUtf(s.name(), 64);
            b.writeBoolean(s.staff());
        });
        buf.writeVarInt(this.noteSeconds);
        buf.writeVarInt(this.groupSize);
        buf.writeBoolean(this.places);
        buf.writeBoolean(this.bird);
        buf.writeBoolean(this.images);
        buf.writeVarInt(this.imageKB);
        buf.writeBoolean(this.admin);
        buf.writeBoolean(this.video);
        buf.writeVarInt(this.videoFps);
        buf.writeVarInt(this.videoKB);
        buf.writeBoolean(this.games);
    }

    public static void handle(HelloPacket msg) {
        PhoneClient.hello(msg);
    }

    public record Service(String number, String name, boolean staff) {
    }
}
