package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record SyncPacket(
    List<SyncPacket.Contact> contacts,
    List<String> blocked,
    List<SyncPacket.Convo> convos,
    List<SyncPacket.Recent> recents,
    List<SyncPacket.Person> people,
    int missed,
    boolean hidden,
    List<SyncPacket.Voicemail> voicemails,
    List<String> favorites,
    int photo,
    @Nullable BirdPacket.Account bird,
    int birdNew
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("sync"));
    public static final StreamCodec<FriendlyByteBuf, SyncPacket> CODEC = StreamCodec.ofMember(SyncPacket::encode, SyncPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public SyncPacket(FriendlyByteBuf buf) {
        this(
            buf.readList(b -> new SyncPacket.Contact(b.readUtf(32), b.readUtf(64), Net.readUuid(b))),
            buf.readList(b -> b.readUtf(32)),
            buf.readList(SyncPacket.Convo::read),
            buf.readList(SyncPacket.Recent::read),
            buf.readList(b -> new SyncPacket.Person(b.readUtf(64), b.readUtf(32), b.readUUID())),
            buf.readVarInt(),
            buf.readBoolean(),
            buf.readList(SyncPacket.Voicemail::read),
            buf.readList(b -> b.readUtf(32)),
            buf.readVarInt(),
            BirdPacket.Account.maybe(buf),
            buf.readVarInt()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.contacts, (b, c) -> {
            b.writeUtf(c.number(), 32);
            b.writeUtf(c.name(), 64);
            Net.writeUuid(b, c.id());
        });
        buf.writeCollection(this.blocked, (b, s) -> b.writeUtf(s, 32));
        buf.writeCollection(this.convos, (b, c) -> c.write(b));
        buf.writeCollection(this.recents, (b, r) -> r.write(b));
        buf.writeCollection(this.people, (b, p) -> {
            b.writeUtf(p.name(), 64);
            b.writeUtf(p.number(), 32);
            b.writeUUID(p.id());
        });
        buf.writeVarInt(this.missed);
        buf.writeBoolean(this.hidden);
        buf.writeCollection(this.voicemails, (b, v) -> v.write(b));
        buf.writeCollection(this.favorites, (b, s) -> b.writeUtf(s, 32));
        buf.writeVarInt(this.photo);
        BirdPacket.Account.write(buf, this.bird);
        buf.writeVarInt(this.birdNew);
    }

    public static void handle(SyncPacket msg) {
        PhoneClient.sync(msg);
    }

    public record Contact(String number, String name, @Nullable UUID id) {
    }

    public record Convo(
        String thread,
        @Nullable String label,
        @Nullable UUID id,
        String last,
        int kind,
        String fromNumber,
        @Nullable String fromLabel,
        long time,
        boolean mine,
        int unread
    ) {
        static SyncPacket.Convo read(FriendlyByteBuf buf) {
            return new SyncPacket.Convo(
                buf.readUtf(32),
                buf.readBoolean() ? buf.readUtf(64) : null,
                Net.readUuid(buf),
                buf.readUtf(512),
                buf.readByte(),
                buf.readUtf(32),
                buf.readBoolean() ? buf.readUtf(64) : null,
                buf.readLong(),
                buf.readBoolean(),
                buf.readVarInt()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.thread, 32);
            buf.writeBoolean(this.label != null);
            if (this.label != null) {
                buf.writeUtf(this.label, 64);
            }

            Net.writeUuid(buf, this.id);
            buf.writeUtf(this.last, 512);
            buf.writeByte(this.kind);
            buf.writeUtf(this.fromNumber, 32);
            buf.writeBoolean(this.fromLabel != null);
            if (this.fromLabel != null) {
                buf.writeUtf(this.fromLabel, 64);
            }

            buf.writeLong(this.time);
            buf.writeBoolean(this.mine);
            buf.writeVarInt(this.unread);
        }
    }

    public record Person(String name, String number, UUID id) {
    }

    public record Recent(String number, @Nullable String label, @Nullable UUID id, int kind, long time, int seconds) {
        static SyncPacket.Recent read(FriendlyByteBuf buf) {
            return new SyncPacket.Recent(
                buf.readUtf(32), buf.readBoolean() ? buf.readUtf(64) : null, Net.readUuid(buf), buf.readByte(), buf.readLong(), buf.readVarInt()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.number, 32);
            buf.writeBoolean(this.label != null);
            if (this.label != null) {
                buf.writeUtf(this.label, 64);
            }

            Net.writeUuid(buf, this.id);
            buf.writeByte(this.kind);
            buf.writeLong(this.time);
            buf.writeVarInt(this.seconds);
        }
    }

    public record Voicemail(int id, String number, @Nullable String label, @Nullable UUID uuid, long time, int millis, boolean heard) {
        static SyncPacket.Voicemail read(FriendlyByteBuf buf) {
            return new SyncPacket.Voicemail(
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readBoolean() ? buf.readUtf(64) : null,
                Net.readUuid(buf),
                buf.readLong(),
                buf.readVarInt(),
                buf.readBoolean()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeUtf(this.number, 32);
            buf.writeBoolean(this.label != null);
            if (this.label != null) {
                buf.writeUtf(this.label, 64);
            }

            Net.writeUuid(buf, this.uuid);
            buf.writeLong(this.time);
            buf.writeVarInt(this.millis);
            buf.writeBoolean(this.heard);
        }
    }
}
