package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record AppsPacket(List<AppsPacket.Entry> apps) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AppsPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("apps"));
    public static final StreamCodec<FriendlyByteBuf, AppsPacket> CODEC = StreamCodec.ofMember(AppsPacket::encode, AppsPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final int NAME = 20;
    public static final int TITLE = 48;
    public static final int BODY = 1000;
    public static final int LABEL = 24;
    public static final int VALUE = 256;
    public static final int BUTTONS = 6;
    public static final int ICONS = 24;
    public static final int[] COLORS = new int[]{-11759655, -11558036, -2068390, -2250156, -7896616, -3902040, -10245988, -2535588, -11183247, -13684414};

    public AppsPacket(FriendlyByteBuf buf) {
        this(buf.readList(AppsPacket.Entry::read));
    }

    public static int icon(int index) {
        return Math.max(0, Math.min(23, index));
    }

    public static int color(int index) {
        return Math.max(0, Math.min(COLORS.length - 1, index));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(this.apps, (b, e) -> e.write(b));
    }

    public static void handle(AppsPacket msg) {
        PhoneClient.apps(msg);
    }

    public record Button(String label, int kind, String value) {
    }

    public record Entry(int id, String name, int icon, int color, String title, String body, List<AppsPacket.Button> buttons) {
        static AppsPacket.Entry read(FriendlyByteBuf buf) {
            return new AppsPacket.Entry(
                buf.readVarInt(),
                buf.readUtf(20),
                buf.readVarInt(),
                buf.readInt(),
                buf.readUtf(48),
                buf.readUtf(1000),
                buf.readList(b -> new AppsPacket.Button(b.readUtf(24), b.readByte(), b.readUtf(256)))
            );
        }

        void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.id);
            buf.writeUtf(this.name, 20);
            buf.writeVarInt(this.icon);
            buf.writeInt(this.color);
            buf.writeUtf(this.title, 48);
            buf.writeUtf(this.body, 1000);
            buf.writeCollection(this.buttons, (b, button) -> {
                b.writeUtf(button.label(), 24);
                b.writeByte(button.kind());
                b.writeUtf(button.value(), 256);
            });
        }
    }
}
