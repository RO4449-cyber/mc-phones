package com.isacc.phone.net;

import com.isacc.phone.IsaacPhone;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.isacc.phone.client.PhoneClient;
import net.minecraft.network.FriendlyByteBuf;

public record WeatherPacket(boolean sky, boolean cycle, int clear, int rain, int thunder, boolean raining, boolean thundering) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WeatherPacket> TYPE = new CustomPacketPayload.Type<>(IsaacPhone.id("weather"));
    public static final StreamCodec<FriendlyByteBuf, WeatherPacket> CODEC = StreamCodec.ofMember(WeatherPacket::encode, WeatherPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public WeatherPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.sky);
        buf.writeBoolean(this.cycle);
        buf.writeVarInt(this.clear);
        buf.writeVarInt(this.rain);
        buf.writeVarInt(this.thunder);
        buf.writeBoolean(this.raining);
        buf.writeBoolean(this.thundering);
    }

    public static void handle(WeatherPacket msg) {
        PhoneClient.weather(msg);
    }
}
