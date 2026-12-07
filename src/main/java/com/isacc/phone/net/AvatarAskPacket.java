package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.Images;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record AvatarAskPacket(List<UUID> ids) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AvatarAskPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("avatar_ask"));
    public static final StreamCodec<FriendlyByteBuf, AvatarAskPacket> CODEC = StreamCodec.ofMember(AvatarAskPacket::encode, AvatarAskPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int MOST = 64;

    public AvatarAskPacket(FriendlyByteBuf buf) {
        this(read(buf));
    }

    private static List<UUID> read(FriendlyByteBuf buf) {
        return (List<UUID>)buf.readCollection(n -> new ArrayList(Math.min(n, 64)), b -> b.readUUID());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.ids.subList(0, Math.min(this.ids.size(), 64)), (b, u) -> b.writeUUID(u));
    }

    public static void handle(AvatarAskPacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            Images.photos(player, msg.ids());
        }
    }
}
