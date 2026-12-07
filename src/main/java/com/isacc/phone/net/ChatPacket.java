package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import com.isacc.phone.data.PhoneData;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record ChatPacket(String thread, @Nullable String title, boolean admin, List<ChatPacket.Person> people, List<ChatPacket.Line> lines) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChatPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("chat"));
    public static final StreamCodec<FriendlyByteBuf, ChatPacket> CODEC = StreamCodec.ofMember(ChatPacket::encode, ChatPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public ChatPacket(FriendlyByteBuf buf) {
        this(
            buf.readUtf(32),
            buf.readBoolean() ? buf.readUtf(64) : null,
            buf.readBoolean(),
            buf.readList(ChatPacket.Person::read),
            buf.readList(ChatPacket.Line::read)
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.thread, 32);
        buf.writeBoolean(this.title != null);
        if (this.title != null) {
            buf.writeUtf(this.title, 64);
        }

        buf.writeBoolean(this.admin);
        buf.writeCollection(this.people, (b, p) -> p.write(b));
        buf.writeCollection(this.lines, (b, l) -> l.write(b));
    }

    public static void handle(ChatPacket msg) {
        PhoneClient.chat(msg);
    }

    public record Line(int id, int sender, long time, int kind, String text, int[] reactions, int reacted) {
        public Line(int id, int sender, long time, int kind, String text) {
            this(id, sender, time, kind, text, PhoneData.NO_REACTIONS, -1);
        }

        public boolean mine() {
            return this.sender < 0;
        }

        public boolean hasReactions() {
            for (int n : this.reactions) {
                if (n > 0) {
                    return true;
                }
            }

            return false;
        }

        public ChatPacket.Line with(String newText, int[] counts, int mineNow) {
            return new ChatPacket.Line(this.id, this.sender, this.time, this.kind, newText, counts, mineNow);
        }

        static ChatPacket.Line read(FriendlyByteBuf buf) {
            return new ChatPacket.Line(buf.readVarInt(), buf.readVarInt(), buf.readLong(), buf.readByte(), buf.readUtf(512), buf.readVarIntArray(16), buf.readByte());
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeVarInt(this.sender);
            buf.writeLong(this.time);
            buf.writeByte(this.kind);
            buf.writeUtf(this.text, 512);
            buf.writeVarIntArray(this.reactions);
            buf.writeByte(this.reacted);
        }
    }

    public record Person(String number, @Nullable String label, @Nullable UUID id, boolean member, boolean admin) {
        static ChatPacket.Person read(FriendlyByteBuf buf) {
            return new ChatPacket.Person(
                buf.readUtf(32), buf.readBoolean() ? buf.readUtf(64) : null, Net.readUuid(buf), buf.readBoolean(), buf.readBoolean()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.number, 32);
            buf.writeBoolean(this.label != null);
            if (this.label != null) {
                buf.writeUtf(this.label, 64);
            }

            Net.writeUuid(buf, this.id);
            buf.writeBoolean(this.member);
            buf.writeBoolean(this.admin);
        }
    }
}
