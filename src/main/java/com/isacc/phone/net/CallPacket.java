package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.server.Calls;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record CallPacket(
    Calls.State state,
    String number,
    @Nullable String label,
    @Nullable UUID id,
    long elapsed,
    int mic,
    int out,
    boolean myVoice,
    boolean peerVoice,
    Calls.End end,
    @Nullable String service,
    List<CallPacket.Member> members,
    @Nullable String title,
    int slot,
    int talking,
    @Nullable String via,
    int video
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CallPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("call"));
    public static final StreamCodec<FriendlyByteBuf, CallPacket> CODEC = StreamCodec.ofMember(CallPacket::encode, CallPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public CallPacket(FriendlyByteBuf buf) {
        this(
            (Calls.State)buf.readEnum(Calls.State.class),
            buf.readUtf(32),
            buf.readBoolean() ? buf.readUtf(64) : null,
            Net.readUuid(buf),
            buf.readVarLong(),
            buf.readByte(),
            buf.readByte(),
            buf.readBoolean(),
            buf.readBoolean(),
            (Calls.End)buf.readEnum(Calls.End.class),
            buf.readBoolean() ? buf.readUtf(64) : null,
            buf.readList(CallPacket.Member::read),
            buf.readBoolean() ? buf.readUtf(64) : null,
            buf.readByte(),
            buf.readInt(),
            buf.readBoolean() ? buf.readUtf(64) : null,
            buf.readByte()
        );
    }

    public static CallPacket ended(String number, Calls.End end) {
        return new CallPacket(Calls.State.ENDED, number, null, null, 0L, 0, 0, false, false, end, null, List.of(), null, -1, 0, null, 0);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(this.state);
        buf.writeUtf(this.number, 32);
        buf.writeBoolean(this.label != null);
        if (this.label != null) {
            buf.writeUtf(this.label, 64);
        }

        Net.writeUuid(buf, this.id);
        buf.writeVarLong(this.elapsed);
        buf.writeByte(this.mic);
        buf.writeByte(this.out);
        buf.writeBoolean(this.myVoice);
        buf.writeBoolean(this.peerVoice);
        buf.writeEnum(this.end);
        buf.writeBoolean(this.service != null);
        if (this.service != null) {
            buf.writeUtf(this.service, 64);
        }

        buf.writeCollection(this.members, (b, m) -> m.write(b));
        buf.writeBoolean(this.title != null);
        if (this.title != null) {
            buf.writeUtf(this.title, 64);
        }

        buf.writeByte(this.slot);
        buf.writeInt(this.talking);
        buf.writeBoolean(this.via != null);
        if (this.via != null) {
            buf.writeUtf(this.via, 64);
        }

        buf.writeByte(this.video);
    }

    public static void handle(CallPacket msg) {
        PhoneClient.call(msg);
    }

    public record Member(String number, @Nullable String label, @Nullable UUID id, boolean ringing, boolean voice, int slot, int video) {
        static CallPacket.Member read(FriendlyByteBuf buf) {
            return new CallPacket.Member(
                buf.readUtf(32),
                buf.readBoolean() ? buf.readUtf(64) : null,
                Net.readUuid(buf),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readByte(),
                buf.readByte()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.number, 32);
            buf.writeBoolean(this.label != null);
            if (this.label != null) {
                buf.writeUtf(this.label, 64);
            }

            Net.writeUuid(buf, this.id);
            buf.writeBoolean(this.ringing);
            buf.writeBoolean(this.voice);
            buf.writeByte(this.slot);
            buf.writeByte(this.video);
        }
    }
}
