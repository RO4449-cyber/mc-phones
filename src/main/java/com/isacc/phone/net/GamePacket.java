package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record GamePacket(List<GamePacket.View> games, int event, int about) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GamePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("game"));
    public static final StreamCodec<FriendlyByteBuf, GamePacket> CODEC = StreamCodec.ofMember(GamePacket::encode, GamePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int NONE = 0;
    public static final int INVITED = 1;
    public static final int STARTED = 2;
    public static final int MOVED = 3;
    public static final int OVER = 4;
    public static final int DECLINED = 5;
    public static final int WAITING = 0;
    public static final int PLAYING = 1;
    public static final int DONE = 2;
    public static final int OPEN = 0;
    public static final int WON = 1;
    public static final int LOST = 2;
    public static final int DRAW = 3;
    public static final int FORFEIT = 4;

    public GamePacket(FriendlyByteBuf buf) {
        this(
            buf.readList(
                b -> new GamePacket.View(
                    b.readVarInt(),
                    b.readByte(),
                    b.readUtf(32),
                    b.readBoolean(),
                    b.readBoolean(),
                    b.readVarIntArray(64),
                    b.readBoolean(),
                    b.readByte(),
                    b.readByte(),
                    b.readVarInt(),
                    b.readLong()
                )
            ),
            buf.readByte(),
            buf.readVarInt()
        );
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.games, (b, v) -> {
            b.writeVarInt(v.id());
            b.writeByte(v.kind());
            b.writeUtf(v.opponent(), 32);
            b.writeBoolean(v.host());
            b.writeBoolean(v.first());
            b.writeVarIntArray(v.board());
            b.writeBoolean(v.myTurn());
            b.writeByte(v.state());
            b.writeByte(v.result());
            b.writeVarInt(v.last());
            b.writeLong(v.time());
        });
        buf.writeByte(this.event);
        buf.writeVarInt(this.about);
    }

    public static void handle(GamePacket msg) {
        PhoneClient.games(msg);
    }

    public record View(int id, int kind, String opponent, boolean host, boolean first, int[] board, boolean myTurn, int state, int result, int last, long time) {
    }
}
