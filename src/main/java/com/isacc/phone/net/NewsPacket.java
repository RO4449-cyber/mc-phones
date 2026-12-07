package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record NewsPacket(int mode, int context, int unseen, List<NewsPacket.Item> items) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NewsPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("news"));
    public static final StreamCodec<FriendlyByteBuf, NewsPacket> CODEC = StreamCodec.ofMember(NewsPacket::encode, NewsPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int LIST = 0;
    public static final int ADD = 1;
    public static final int REMOVED = 2;

    public NewsPacket(FriendlyByteBuf buf) {
        this(buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readList(NewsPacket.Item::read));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(this.mode);
        buf.writeVarInt(this.context);
        buf.writeVarInt(this.unseen);
        buf.writeCollection(this.items, (b, i) -> i.write(b));
    }

    public static void handle(NewsPacket msg) {
        PhoneClient.news(msg);
    }

    public record Item(int id, long time, String from, String text) {
        static NewsPacket.Item read(FriendlyByteBuf buf) {
            return new NewsPacket.Item(buf.readVarInt(), buf.readLong(), buf.readUtf(64), buf.readUtf(512));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeLong(this.time);
            buf.writeUtf(this.from, 64);
            buf.writeUtf(this.text, 512);
        }
    }
}
