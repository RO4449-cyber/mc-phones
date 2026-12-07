package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.server.PhoneService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record ActionPacket(ActionPacket.Op op, String a, String b) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActionPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("action"));
    public static final StreamCodec<FriendlyByteBuf, ActionPacket> CODEC = StreamCodec.ofMember(ActionPacket::encode, ActionPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public ActionPacket(FriendlyByteBuf buf) {
        this((ActionPacket.Op)buf.readEnum(ActionPacket.Op.class), buf.readUtf(64), buf.readUtf(512));
    }

    public static ActionPacket of(ActionPacket.Op op) {
        return new ActionPacket(op, "", "");
    }

    public static ActionPacket of(ActionPacket.Op op, String a) {
        return new ActionPacket(op, a, "");
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(this.op);
        buf.writeUtf(this.a, 64);
        buf.writeUtf(this.b, 512);
    }

    public static void handle(ActionPacket msg, ServerPlayer sender) {
        ServerPlayer player = sender;
        if (player != null) {
            PhoneService.handle(player, msg);
        }
    }

    public static enum Op {
        SYNC,
        CHAT,
        SEND,
        READ,
        SAVE,
        DELETE,
        BLOCK,
        UNBLOCK,
        CLEAR,
        SEEN,
        DIAL,
        ANSWER,
        DECLINE,
        HANG_UP,
        MIC,
        OUTPUT,
        ADD,
        HIDE_ON,
        HIDE_OFF,
        VM_START,
        VM_SEND,
        VM_CANCEL,
        VM_PLAY,
        VM_STOP,
        VM_DELETE,
        TYPING,
        SHARE_PLACE,
        SHARE_CARD,
        REPORT,
        NOTE_START,
        NOTE_SEND,
        NOTE_CANCEL,
        NOTE_PLAY,
        NOTE_STOP,
        GROUP_NEW,
        GROUP_ADD,
        GROUP_KICK,
        GROUP_LEAVE,
        GROUP_RENAME,
        FAVORITE,
        UNFAVORITE,
        BIRD_FEED,
        BIRD_AUTHOR,
        BIRD_POST,
        BIRD_LIKE,
        BIRD_UNLIKE,
        BIRD_DELETE,
        BIRD_THREAD,
        BIRD_SEEN,
        BIRD_REPORT,
        BIRD_SIGNUP,
        BIRD_PROFILE,
        BIRD_PHOTO_CLEAR,
        BIRD_PIN,
        BIRD_UNPIN,
        PHOTO_CLEAR,
        NEWS_SEEN,
        ADMIN_OPEN,
        ADMIN_SET,
        ADMIN_ADD,
        ADMIN_REMOVE,
        ADMIN_ANNOUNCE,
        ADMIN_NEWS_DELETE,
        ADMIN_MUTE,
        ADMIN_DISMISS,
        ADMIN_CLEAR_REPORTS,
        ADMIN_POST_DELETE,
        ADMIN_PHOTO_RESET,
        ADMIN_NUMBER,
        ADMIN_SERVICE,
        ADMIN_SERVICE_DELETE,
        ADMIN_STAFF_ADD,
        ADMIN_STAFF_REMOVE,
        RINGING,
        SEND_PHOTO,
        CAMERA,
        SHUTTER,
        VIDEO,
        REACT,
        REACT_MSG,
        LIVE_START,
        LIVE_STOP,
        LIVE_WATCH,
        LIVE_UNWATCH,
        WEATHER,
        PINS,
        APP_RUN,
        APP_DELETE,
        GAMES,
        GAME_INVITE,
        GAME_ACCEPT,
        GAME_DECLINE,
        GAME_MOVE;
    }
}
