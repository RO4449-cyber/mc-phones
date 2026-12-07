package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.BirdClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

public record BirdPacket(int mode, int context, boolean more, @Nullable BirdPacket.Account account, List<BirdPacket.Post> posts) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BirdPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("bird"));
    public static final StreamCodec<FriendlyByteBuf, BirdPacket> CODEC = StreamCodec.ofMember(BirdPacket::encode, BirdPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int FEED = 0;
    public static final int AUTHOR = 1;
    public static final int THREAD = 2;
    public static final int NEW = 3;
    public static final int UPDATE = 4;
    public static final int REMOVED = 5;
    public static final int REPLY = 6;
    public static final int PROFILE = 7;

    public BirdPacket(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readVarInt(), buf.readBoolean(), BirdPacket.Account.maybe(buf), buf.readList(BirdPacket.Post::read));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.mode);
        buf.writeVarInt(this.context);
        buf.writeBoolean(this.more);
        BirdPacket.Account.write(buf, this.account);
        buf.writeCollection(this.posts, (b, p) -> p.write(b));
    }

    public static void handle(BirdPacket msg) {
        BirdClient.received(msg);
    }

    public record Account(int id, String user, String name, int photo, long joined, int posts, boolean official) {
        static BirdPacket.Account read(FriendlyByteBuf buf) {
            return new BirdPacket.Account(
                buf.readVarInt(), buf.readUtf(32), buf.readUtf(64), buf.readVarInt(), buf.readLong(), buf.readVarInt(), buf.readBoolean()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeUtf(this.user, 32);
            buf.writeUtf(this.name, 64);
            buf.writeVarInt(this.photo);
            buf.writeLong(this.joined);
            buf.writeVarInt(this.posts);
            buf.writeBoolean(this.official);
        }

        static void write(FriendlyByteBuf buf, @Nullable BirdPacket.Account account) {
            buf.writeBoolean(account != null);
            if (account != null) {
                account.write(buf);
            }
        }

        @Nullable
        static BirdPacket.Account maybe(FriendlyByteBuf buf) {
            return buf.readBoolean() ? read(buf) : null;
        }
    }

    public record Post(
        int id,
        int parent,
        int account,
        String user,
        String name,
        int photo,
        long time,
        String text,
        int image,
        int likes,
        boolean liked,
        int replies,
        boolean mine,
        boolean official,
        boolean pinned
    ) {
        static BirdPacket.Post read(FriendlyByteBuf buf) {
            return new BirdPacket.Post(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readLong(),
                buf.readUtf(512),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeVarInt(this.parent);
            buf.writeVarInt(this.account);
            buf.writeUtf(this.user, 32);
            buf.writeUtf(this.name, 64);
            buf.writeVarInt(this.photo);
            buf.writeLong(this.time);
            buf.writeUtf(this.text, 512);
            buf.writeVarInt(this.image);
            buf.writeVarInt(this.likes);
            buf.writeBoolean(this.liked);
            buf.writeVarInt(this.replies);
            buf.writeBoolean(this.mine);
            buf.writeBoolean(this.official);
            buf.writeBoolean(this.pinned);
        }

        public BirdPacket.Post as(BirdPacket.Account who) {
            return new BirdPacket.Post(
                this.id,
                this.parent,
                this.account,
                who.user(),
                who.name(),
                who.photo(),
                this.time,
                this.text,
                this.image,
                this.likes,
                this.liked,
                this.replies,
                this.mine,
                who.official(),
                this.pinned
            );
        }

        public BirdPacket.Post liking(boolean on) {
            return new BirdPacket.Post(
                this.id,
                this.parent,
                this.account,
                this.user,
                this.name,
                this.photo,
                this.time,
                this.text,
                this.image,
                Math.max(0, this.likes + (on ? 1 : -1)),
                on,
                this.replies,
                this.mine,
                this.official,
                this.pinned
            );
        }
    }
}
