package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.ServerApps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record AppSavePacket(AppsPacket.Entry entry) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AppSavePacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("app_save"));
    public static final StreamCodec<FriendlyByteBuf, AppSavePacket> CODEC = StreamCodec.ofMember(AppSavePacket::encode, AppSavePacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public AppSavePacket(FriendlyByteBuf buf) {
        this(AppsPacket.Entry.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        this.entry.write(buf);
    }

    public static void handle(AppSavePacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            ServerApps.save(player, msg.entry());
        }
    }
}
