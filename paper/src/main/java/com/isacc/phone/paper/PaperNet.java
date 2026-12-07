package com.isacc.phone.paper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Handles all 37 isaacphone:* plugin messaging channels with exact wire compatibility
 * to the Fabric 1.21.11+ client mod.
 */
public final class PaperNet implements PluginMessageListener {
    // C2S channels
    public static final String C2S_ACTION = "isaacphone:action";
    public static final String C2S_UPLOAD = "isaacphone:upload";
    public static final String C2S_IMAGE_ASK = "isaacphone:image_ask";
    public static final String C2S_AVATAR_ASK = "isaacphone:avatar_ask";
    public static final String C2S_FACE = "isaacphone:face";
    public static final String C2S_FRAME = "isaacphone:frame";
    public static final String C2S_APP_SAVE = "isaacphone:app_save";

    // S2C channels
    public static final String S2C_HELLO = "isaacphone:hello";
    public static final String S2C_SYNC = "isaacphone:sync";
    public static final String S2C_CHAT = "isaacphone:chat";
    public static final String S2C_MESSAGE = "isaacphone:message";
    public static final String S2C_CALL = "isaacphone:call";
    public static final String S2C_RECENT = "isaacphone:recent";
    public static final String S2C_NOTICE = "isaacphone:notice";
    public static final String S2C_VOICEMAIL = "isaacphone:voicemail";
    public static final String S2C_TYPING = "isaacphone:typing";
    public static final String S2C_NOTE = "isaacphone:note";
    public static final String S2C_THREAD = "isaacphone:thread";
    public static final String S2C_UPLOADED = "isaacphone:uploaded";
    public static final String S2C_IMAGE = "isaacphone:image";
    public static final String S2C_AVATAR = "isaacphone:avatar";
    public static final String S2C_BIRD = "isaacphone:bird";
    public static final String S2C_TALK = "isaacphone:talk";
    public static final String S2C_CALL_EVENT = "isaacphone:call_event";
    public static final String S2C_NEWS = "isaacphone:news";
    public static final String S2C_ADMIN = "isaacphone:admin";
    public static final String S2C_LINE = "isaacphone:line";
    public static final String S2C_RING = "isaacphone:ring";
    public static final String S2C_CUE = "isaacphone:cue";
    public static final String S2C_FEED = "isaacphone:feed";
    public static final String S2C_PEER = "isaacphone:peer";
    public static final String S2C_PATCH = "isaacphone:patch";
    public static final String S2C_LIVE = "isaacphone:live";
    public static final String S2C_WEATHER = "isaacphone:weather";
    public static final String S2C_APPS = "isaacphone:apps";
    public static final String S2C_PINS = "isaacphone:pins";
    public static final String S2C_GAME = "isaacphone:game";

    private static final String[] ALL_C2S = {
        C2S_ACTION, C2S_UPLOAD, C2S_IMAGE_ASK, C2S_AVATAR_ASK, C2S_FACE, C2S_FRAME, C2S_APP_SAVE
    };

    private static final String[] ALL_S2C = {
        S2C_HELLO, S2C_SYNC, S2C_CHAT, S2C_MESSAGE, S2C_CALL, S2C_RECENT, S2C_NOTICE, S2C_VOICEMAIL,
        S2C_TYPING, S2C_NOTE, S2C_THREAD, S2C_UPLOADED, S2C_IMAGE, S2C_AVATAR, S2C_BIRD, S2C_TALK,
        S2C_CALL_EVENT, S2C_NEWS, S2C_ADMIN, S2C_LINE, S2C_RING, S2C_CUE, S2C_FEED, S2C_PEER,
        S2C_PATCH, S2C_LIVE, S2C_WEATHER, S2C_APPS, S2C_PINS, S2C_GAME
    };

    private final IsaacPhonePlugin plugin;
    private final PaperPhoneService service;

    public PaperNet(IsaacPhonePlugin plugin, PaperPhoneService service) {
        this.plugin = plugin;
        this.service = service;
    }

    public void register() {
        Messenger m = Bukkit.getMessenger();
        for (String ch : ALL_C2S) {
            m.registerIncomingPluginChannel(this.plugin, ch, this);
        }
        for (String ch : ALL_S2C) {
            m.registerOutgoingPluginChannel(this.plugin, ch);
        }
    }

    public void unregister() {
        Messenger m = Bukkit.getMessenger();
        m.unregisterIncomingPluginChannel(this.plugin);
        m.unregisterOutgoingPluginChannel(this.plugin);
    }

    public void send(Player player, String channel, PacketBuf buf) {
        if (player != null && player.isOnline()) {
            player.sendPluginMessage(this.plugin, channel, buf.toByteArray());
        }
    }

    public void sendToNearby(Player source, String channel, PacketBuf buf) {
        byte[] bytes = buf.toByteArray();
        for (Player other : source.getWorld().getPlayers()) {
            if (!other.equals(source) && other.getLocation().distanceSquared(source.getLocation()) <= 64.0 * 64.0) {
                other.sendPluginMessage(this.plugin, channel, bytes);
            }
        }
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
        try {
            PacketBuf buf = new PacketBuf(message);
            switch (channel) {
                case C2S_ACTION -> {
                    Op op = buf.readEnum(Op.class);
                    String a = buf.readUtf(64);
                    String b = buf.readUtf(512);
                    this.service.handleAction(player, op, a, b);
                }
                case C2S_UPLOAD -> {
                    int token = buf.readVarInt();
                    int part = buf.readVarInt();
                    int parts = buf.readVarInt();
                    int purpose = buf.readByte();
                    byte[] data = buf.readByteArray(30000);
                    this.service.handleUpload(player, token, part, parts, purpose, data);
                }
                case C2S_IMAGE_ASK -> {
                    int imageId = buf.readVarInt();
                    this.service.handleImageAsk(player, imageId);
                }
                case C2S_AVATAR_ASK -> {
                    List<UUID> ids = buf.readList(PacketBuf::readUUID, 64);
                    this.service.handleAvatarAsk(player, ids);
                }
                case C2S_FACE -> {
                    byte[] png = buf.readByteArray(16384);
                    this.service.handleFace(player, png);
                }
                case C2S_FRAME -> {
                    int kind = buf.readByte();
                    byte[] data = buf.readByteArray(65536);
                    this.service.handleFrame(player, kind, data);
                }
                case C2S_APP_SAVE -> {
                    int id = buf.readVarInt();
                    String name = buf.readUtf(20);
                    int icon = buf.readVarInt();
                    int color = buf.readInt();
                    String title = buf.readUtf(48);
                    String body = buf.readUtf(1000);
                    List<PhoneStore.AppButton> buttons = buf.readList(b -> {
                        PhoneStore.AppButton btn = new PhoneStore.AppButton();
                        btn.label = b.readUtf(24);
                        btn.kind = b.readByte();
                        btn.value = b.readUtf(256);
                        return btn;
                    }, 12);
                    this.service.handleAppSave(player, id, name, icon, color, title, body, buttons);
                }
                default -> {
                }
            }
        } catch (Exception e) {
            this.plugin.getLogger().warning("Error handling packet " + channel + " from " + player.getName() + ": " + e.getMessage());
        }
    }

    public void sendNotice(Player player, String key, String arg) {
        PacketBuf buf = new PacketBuf();
        buf.writeUtf(key, 128);
        buf.writeUtf(arg == null ? "" : arg, 64);
        send(player, S2C_NOTICE, buf);
    }

    public void sendNotice(Player player, String key) {
        sendNotice(player, key, "");
    }

    public void sendThreadClosed(Player player, String thread) {
        PacketBuf buf = new PacketBuf();
        buf.writeUtf(thread, 32);
        send(player, S2C_THREAD, buf);
    }

    public void sendUploaded(Player player, int token, int imageId) {
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(token);
        buf.writeVarInt(imageId);
        send(player, S2C_UPLOADED, buf);
    }

    public void sendImage(Player player, int imageId, byte[] data) {
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(imageId);
        buf.writeByteArray(data);
        send(player, S2C_IMAGE, buf);
    }

    public void sendTyping(Player player, String thread, String number, @Nullable String label) {
        PacketBuf buf = new PacketBuf();
        buf.writeUtf(thread, 32);
        buf.writeUtf(number, 32);
        buf.writeOptUtf(label, 64);
        send(player, S2C_TYPING, buf);
    }

    public void sendTalk(Player player, int mask) {
        PacketBuf buf = new PacketBuf();
        buf.writeInt(mask);
        send(player, S2C_TALK, buf);
    }

    public void sendCue(Player player, int entityId, int kind) {
        PacketBuf buf = new PacketBuf();
        buf.writeVarInt(entityId);
        buf.writeByte(kind);
        send(player, S2C_CUE, buf);
    }

    public void sendFeed(Player player, int slot, int kind, byte[] data) {
        PacketBuf buf = new PacketBuf();
        buf.writeByte(slot);
        buf.writeByte(kind);
        buf.writeByteArray(data);
        send(player, S2C_FEED, buf);
    }

    public void sendPeer(Player player, int slot, int kind, int value) {
        PacketBuf buf = new PacketBuf();
        buf.writeByte(slot);
        buf.writeByte(kind);
        buf.writeVarInt(value);
        send(player, S2C_PEER, buf);
    }

    public void sendLive(Player player, String key, int x, int y, int z, String dim, boolean ended) {
        PacketBuf buf = new PacketBuf();
        buf.writeUtf(key, 48);
        buf.writeVarInt(x);
        buf.writeVarInt(y);
        buf.writeVarInt(z);
        buf.writeUtf(dim, 128);
        buf.writeBoolean(ended);
        send(player, S2C_LIVE, buf);
    }

    public void sendWeather(Player player, boolean sky, boolean cycle, int clear, int rain, int thunder, boolean raining, boolean thundering) {
        PacketBuf buf = new PacketBuf();
        buf.writeBoolean(sky);
        buf.writeBoolean(cycle);
        buf.writeVarInt(clear);
        buf.writeVarInt(rain);
        buf.writeVarInt(thunder);
        buf.writeBoolean(raining);
        buf.writeBoolean(thundering);
        send(player, S2C_WEATHER, buf);
    }

    public static void writeAccount(PacketBuf buf, @Nullable PhoneStore.Account acc, PhoneStore store) {
        buf.writeBoolean(acc != null);
        if (acc != null) {
            int postCount = 0;
            for (PhoneStore.Post p : store.state.posts.values()) {
                if (p.account == acc.id && p.parent == 0) {
                    postCount++;
                }
            }
            buf.writeVarInt(acc.id);
            buf.writeUtf(acc.user, 32);
            buf.writeUtf(acc.name, 64);
            buf.writeVarInt(acc.photo);
            buf.writeLong(acc.joined);
            buf.writeVarInt(postCount);
            buf.writeBoolean(acc.official);
        }
    }

    public enum CallState {
        IDLE, OUTGOING, INCOMING, LIVE, ENDED, RECORDING
    }

    public enum CallEnd {
        NONE, HUNG_UP, DECLINED, NO_ANSWER, MISSED, BUSY, UNREACHABLE, NO_NUMBER, SELF, NO_PHONE, LOST, NO_SERVICE, TAKEN, SENT, LEFT_BEHIND
    }

    /** Exact ordinal match to Fabric's ActionPacket.Op */
    public enum Op {
        SYNC, CHAT, SEND, READ, SAVE, DELETE, BLOCK, UNBLOCK, CLEAR, SEEN,
        DIAL, ANSWER, DECLINE, HANG_UP, MIC, OUTPUT, ADD, HIDE_ON, HIDE_OFF,
        VM_START, VM_SEND, VM_CANCEL, VM_PLAY, VM_STOP, VM_DELETE,
        TYPING, SHARE_PLACE, SHARE_CARD, REPORT,
        NOTE_START, NOTE_SEND, NOTE_CANCEL, NOTE_PLAY, NOTE_STOP,
        GROUP_NEW, GROUP_ADD, GROUP_KICK, GROUP_LEAVE, GROUP_RENAME,
        FAVORITE, UNFAVORITE,
        BIRD_FEED, BIRD_AUTHOR, BIRD_POST, BIRD_LIKE, BIRD_UNLIKE, BIRD_DELETE,
        BIRD_THREAD, BIRD_SEEN, BIRD_REPORT, BIRD_SIGNUP, BIRD_PROFILE,
        BIRD_PHOTO_CLEAR, BIRD_PIN, BIRD_UNPIN,
        PHOTO_CLEAR, NEWS_SEEN,
        ADMIN_OPEN, ADMIN_SET, ADMIN_ADD, ADMIN_REMOVE, ADMIN_ANNOUNCE,
        ADMIN_NEWS_DELETE, ADMIN_MUTE, ADMIN_DISMISS, ADMIN_CLEAR_REPORTS,
        ADMIN_POST_DELETE, ADMIN_PHOTO_RESET, ADMIN_NUMBER, ADMIN_SERVICE,
        ADMIN_SERVICE_DELETE, ADMIN_STAFF_ADD, ADMIN_STAFF_REMOVE,
        RINGING, SEND_PHOTO, CAMERA, SHUTTER, VIDEO, REACT, REACT_MSG,
        LIVE_START, LIVE_STOP, LIVE_WATCH, LIVE_UNWATCH,
        WEATHER, PINS, APP_RUN, APP_DELETE,
        GAMES, GAME_INVITE, GAME_ACCEPT, GAME_DECLINE, GAME_MOVE
    }
}
