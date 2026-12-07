package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.AdminClient;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record AdminPacket(
    List<AdminPacket.Setting> settings, List<AdminPacket.Report> reports, List<AdminPacket.Player> players, List<AdminPacket.Service> services
) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AdminPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("admin"));
    public static final StreamCodec<FriendlyByteBuf, AdminPacket> CODEC = StreamCodec.ofMember(AdminPacket::encode, AdminPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int TOGGLE = 0;
    public static final int NUMBER = 1;
    public static final int LIST = 2;

    public AdminPacket(FriendlyByteBuf buf) {
        this(
            buf.readList(AdminPacket.Setting::read),
            buf.readList(AdminPacket.Report::read),
            buf.readList(AdminPacket.Player::read),
            buf.readList(AdminPacket.Service::read)
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.settings, (b, s) -> s.write(b));
        buf.writeCollection(this.reports, (b, r) -> r.write(b));
        buf.writeCollection(this.players, (b, p) -> p.write(b));
        buf.writeCollection(this.services, (b, s) -> s.write(b));
    }

    public static void handle(AdminPacket msg) {
        AdminClient.received(msg);
    }

    public record Player(UUID id, String name, String number, long muted, String bird, boolean photo, long seen) {
        static AdminPacket.Player read(FriendlyByteBuf buf) {
            return new AdminPacket.Player(
                buf.readUUID(), buf.readUtf(32), buf.readUtf(32), buf.readLong(), buf.readUtf(32), buf.readBoolean(), buf.readLong()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUUID(this.id);
            buf.writeUtf(this.name, 32);
            buf.writeUtf(this.number, 32);
            buf.writeLong(this.muted);
            buf.writeUtf(this.bird, 32);
            buf.writeBoolean(this.photo);
            buf.writeLong(this.seen);
        }
    }

    public record Report(int id, long time, String reporter, String sender, UUID senderId, boolean post, int msg, String text) {
        static AdminPacket.Report read(FriendlyByteBuf buf) {
            return new AdminPacket.Report(
                buf.readVarInt(), buf.readLong(), buf.readUtf(32), buf.readUtf(32), buf.readUUID(), buf.readBoolean(), buf.readVarInt(), buf.readUtf(512)
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeLong(this.time);
            buf.writeUtf(this.reporter, 32);
            buf.writeUtf(this.sender, 32);
            buf.writeUUID(this.senderId);
            buf.writeBoolean(this.post);
            buf.writeVarInt(this.msg);
            buf.writeUtf(this.text, 512);
        }
    }

    public record Service(String number, String duty, String name, String bird, List<UUID> staff, String clash) {
        static AdminPacket.Service read(FriendlyByteBuf buf) {
            return new AdminPacket.Service(
                buf.readUtf(32), buf.readUtf(64), buf.readUtf(64), buf.readUtf(32), buf.readList(b -> b.readUUID()), buf.readUtf(32)
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.number, 32);
            buf.writeUtf(this.duty, 64);
            buf.writeUtf(this.name, 64);
            buf.writeUtf(this.bird, 32);
            buf.writeCollection(this.staff, (b, u) -> b.writeUUID(u));
            buf.writeUtf(this.clash, 32);
        }
    }

    public record Setting(String key, int group, int kind, int value, int min, int max, List<String> list) {
        static AdminPacket.Setting read(FriendlyByteBuf buf) {
            return new AdminPacket.Setting(
                buf.readUtf(64), buf.readByte(), buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readList(b -> b.readUtf(128))
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.key, 64);
            buf.writeByte(this.group);
            buf.writeByte(this.kind);
            buf.writeVarInt(this.value);
            buf.writeVarInt(this.min);
            buf.writeVarInt(this.max);
            buf.writeCollection(this.list, (b, s) -> b.writeUtf(s, 128));
        }
    }
}
